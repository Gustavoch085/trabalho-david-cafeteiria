package br.com.cafeteria.ui.carrinho

import androidx.test.core.app.ApplicationProvider
import br.com.cafeteria.data.local.CafeteriaDbHelper
import br.com.cafeteria.data.local.PedidoDao
import br.com.cafeteria.data.local.ProdutoDao
import br.com.cafeteria.data.remote.ViaCepApi
import br.com.cafeteria.data.repository.CarrinhoRepository
import br.com.cafeteria.data.repository.EnderecoRepository
import br.com.cafeteria.data.repository.PedidoRepository
import br.com.cafeteria.domain.model.Produto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CarrinhoViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val servidor = MockWebServer()

    private lateinit var helper: CafeteriaDbHelper
    private lateinit var pedidoDao: PedidoDao
    private lateinit var carrinho: CarrinhoRepository
    private lateinit var viewModel: CarrinhoViewModel
    private lateinit var espresso: Produto
    private lateinit var brownie: Produto

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
        servidor.start()

        helper = CafeteriaDbHelper(ApplicationProvider.getApplicationContext(), nomeBanco = null)
        pedidoDao = PedidoDao(helper)
        val cardapio = ProdutoDao(helper).listar()
        espresso = cardapio.first { it.nome == "Espresso" }
        brownie = cardapio.first { it.nome == "Brownie" }

        carrinho = CarrinhoRepository()
        viewModel = CarrinhoViewModel(
            carrinho = carrinho,
            pedidos = PedidoRepository(pedidoDao, io = dispatcher, agora = { 5_000 }),
            enderecos = EnderecoRepository(ViaCepApi(servidor.url("/ws").toString(), io = dispatcher)),
        )
    }

    @After
    fun limpar() {
        runCatching { servidor.shutdown() }
        helper.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `carrinho vazio nao gera pedido`() = runTest(dispatcher) {
        viewModel.alterarCliente("Ana")

        viewModel.finalizar()

        assertTrue(viewModel.eventos.first() is EventoCarrinho.Aviso)
        assertTrue(pedidoDao.listar().isEmpty())
    }

    @Test
    fun `nome vazio mostra erro e nao gera pedido`() = runTest(dispatcher) {
        carrinho.adicionar(espresso)
        viewModel.alterarCliente("   ")

        viewModel.finalizar()

        assertNotNull(viewModel.form.erroCliente)
        assertFalse(viewModel.form.enviando)
        assertTrue(pedidoDao.listar().isEmpty())
        assertEquals(1, carrinho.itens.value.size)
    }

    @Test
    fun `erro some quando o usuario corrige o campo`() = runTest(dispatcher) {
        carrinho.adicionar(espresso)
        viewModel.finalizar()
        assertNotNull(viewModel.form.erroCliente)

        viewModel.alterarCliente("Ana")

        assertNull(viewModel.form.erroCliente)
    }

    @Test
    fun `entrega exige cep rua e numero`() = runTest(dispatcher) {
        carrinho.adicionar(espresso)
        viewModel.alterarCliente("Ana")
        viewModel.alterarEntrega(true)
        viewModel.alterarCep("123")

        viewModel.finalizar()

        assertNull(viewModel.form.erroCliente)
        assertNotNull(viewModel.form.erroCep)
        assertNotNull(viewModel.form.erroLogradouro)
        assertNotNull(viewModel.form.erroNumero)
        assertTrue(pedidoDao.listar().isEmpty())
    }

    @Test
    fun `retirada no balcao nao exige endereco`() = runTest(dispatcher) {
        carrinho.adicionar(espresso)
        carrinho.adicionar(espresso)
        carrinho.adicionar(brownie)
        viewModel.alterarCliente("  Ana  ")

        viewModel.finalizar()

        val evento = viewModel.eventos.first() as EventoCarrinho.PedidoRegistrado
        val pedido = pedidoDao.listar().single()
        assertEquals(pedido.id, evento.pedidoId)
        assertEquals("Ana", pedido.cliente)
        assertNull(pedido.endereco)
        assertEquals(5_000L, pedido.criadoEm)
        assertEquals(2 * 650L + 950L, pedido.totalCentavos)
        assertTrue(carrinho.itens.value.isEmpty())
        assertEquals(FormPedido(), viewModel.form)
    }

    @Test
    fun `cep aceita so numeros e no maximo 8 digitos`() = runTest(dispatcher) {
        viewModel.alterarCep("01a00-1")
        assertEquals("01001", viewModel.form.cep)
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun `cep completo preenche o endereco pela api`() = runTest(dispatcher) {
        servidor.enqueue(MockResponse().setBody(JSON_PRACA_DA_SE))

        viewModel.alterarCep("01001-000999")

        assertEquals("01001000", viewModel.form.cep)
        assertEquals("Praça da Sé", viewModel.form.logradouro)
        assertEquals("Sé", viewModel.form.bairro)
        assertEquals("São Paulo/SP", viewModel.form.cidade)
        assertFalse(viewModel.form.buscandoCep)
        assertEquals("/ws/01001000/json/", servidor.takeRequest().path)
    }

    @Test
    fun `cep nao encontrado ou sem rede so avisa e deixa preencher manualmente`() = runTest(dispatcher) {
        servidor.enqueue(MockResponse().setBody("""{"erro": true}"""))
        viewModel.alterarCep("99999999")
        assertNotNull(viewModel.form.avisoCep)
        assertNull(viewModel.form.erroCep)
        assertFalse(viewModel.form.buscandoCep)

        servidor.shutdown()
        viewModel.alterarCep("01001000")
        assertNotNull(viewModel.form.avisoCep)
        assertFalse(viewModel.form.buscandoCep)
        assertEquals("", viewModel.form.logradouro)
    }

    @Test
    fun `pedido com entrega grava o endereco completo`() = runTest(dispatcher) {
        servidor.enqueue(MockResponse().setBody(JSON_PRACA_DA_SE))
        carrinho.adicionar(brownie)
        viewModel.alterarCliente("Bruno")
        viewModel.alterarEntrega(true)
        viewModel.alterarCep("01001000")
        viewModel.alterarNumero("100")

        viewModel.finalizar()

        assertTrue(viewModel.eventos.first() is EventoCarrinho.PedidoRegistrado)
        assertEquals(
            "Praça da Sé, 100 - Sé, São Paulo/SP - CEP 01001-000",
            pedidoDao.listar().single().endereco,
        )
    }

    private companion object {
        const val JSON_PRACA_DA_SE = """
            {"cep": "01001-000", "logradouro": "Praça da Sé", "bairro": "Sé",
             "localidade": "São Paulo", "uf": "SP"}"""
    }
}
