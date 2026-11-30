package br.com.cafeteria.data.remote

import br.com.cafeteria.data.repository.EnderecoRepository
import br.com.cafeteria.data.repository.ResultadoCep
import br.com.cafeteria.domain.model.Endereco
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

/** Testa o cliente HTTP contra um servidor falso local, sem depender da internet. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ViaCepApiTest {

    private val servidor = MockWebServer()
    private lateinit var api: ViaCepApi

    private val pracaDaSe = Endereco(
        cep = "01001000",
        logradouro = "Praça da Sé",
        bairro = "Sé",
        cidade = "São Paulo",
        uf = "SP",
    )

    @Before
    fun iniciarServidor() {
        servidor.start()
        api = ViaCepApi(baseUrl = servidor.url("/ws").toString())
    }

    @After
    fun pararServidor() {
        runCatching { servidor.shutdown() }
    }

    @Test
    fun `busca o cep e converte o json em endereco`() = runBlocking {
        servidor.enqueue(MockResponse().setBody(JSON_PRACA_DA_SE))

        val endereco = api.buscar("01001000")

        assertEquals(pracaDaSe, endereco)
        val requisicao = servidor.takeRequest()
        assertEquals("GET", requisicao.method)
        assertEquals("/ws/01001000/json/", requisicao.path)
    }

    @Test
    fun `cep inexistente retorna null`() = runBlocking {
        servidor.enqueue(MockResponse().setBody("""{"erro": true}"""))
        servidor.enqueue(MockResponse().setBody("""{"erro": "true"}"""))
        servidor.enqueue(MockResponse().setResponseCode(400).setBody("<h1>Bad Request</h1>"))

        assertNull(api.buscar("99999999"))
        assertNull(api.buscar("99999999"))
        assertNull(api.buscar("99999999"))
    }

    @Test
    fun `erro do servidor vira IOException`() {
        servidor.enqueue(MockResponse().setResponseCode(500))

        assertThrows(IOException::class.java) { runBlocking { api.buscar("01001000") } }
    }

    @Test
    fun `resposta que nao e json vira IOException`() {
        servidor.enqueue(MockResponse().setBody("<html>manutenção</html>"))

        assertThrows(IOException::class.java) { runBlocking { api.buscar("01001000") } }
    }

    @Test
    fun `repositorio usa o cache e nao repete a requisicao`() = runBlocking {
        servidor.enqueue(MockResponse().setBody(JSON_PRACA_DA_SE))
        val repositorio = EnderecoRepository(api)

        val primeira = repositorio.buscarPorCep("01001000")
        val segunda = repositorio.buscarPorCep("01001000")

        assertEquals(ResultadoCep.Encontrado(pracaDaSe), primeira)
        assertEquals(primeira, segunda)
        assertEquals(1, servidor.requestCount)
    }

    @Test
    fun `repositorio diferencia cep nao encontrado de falha de rede`() = runBlocking {
        val repositorio = EnderecoRepository(api)

        servidor.enqueue(MockResponse().setBody("""{"erro": true}"""))
        assertEquals(ResultadoCep.NaoEncontrado, repositorio.buscarPorCep("99999999"))

        servidor.shutdown()
        assertEquals(ResultadoCep.FalhaDeRede, repositorio.buscarPorCep("01001000"))
    }

    private companion object {
        const val JSON_PRACA_DA_SE = """
            {
              "cep": "01001-000",
              "logradouro": "Praça da Sé",
              "complemento": "lado ímpar",
              "bairro": "Sé",
              "localidade": "São Paulo",
              "uf": "SP",
              "ddd": "11"
            }"""
    }
}
