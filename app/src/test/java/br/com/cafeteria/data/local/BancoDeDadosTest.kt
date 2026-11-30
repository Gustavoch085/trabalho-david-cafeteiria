package br.com.cafeteria.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.test.core.app.ApplicationProvider
import br.com.cafeteria.domain.model.Categoria
import br.com.cafeteria.domain.model.ItemCarrinho
import br.com.cafeteria.domain.model.Produto
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Roda o SQLite de verdade (banco em memória) pelo Robolectric, sem emulador. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BancoDeDadosTest {

    private lateinit var helper: CafeteriaDbHelper
    private lateinit var produtos: ProdutoDao
    private lateinit var pedidos: PedidoDao

    @Before
    fun abrirBanco() {
        helper = CafeteriaDbHelper(ApplicationProvider.getApplicationContext(), nomeBanco = null)
        produtos = ProdutoDao(helper)
        pedidos = PedidoDao(helper)
    }

    @After
    fun fecharBanco() = helper.close()

    @Test
    fun `banco novo ja vem com o cardapio inicial ordenado por categoria e nome`() {
        val cardapio = produtos.listar()

        assertEquals(14, cardapio.size)
        assertEquals(Categoria.entries.toList(), cardapio.map { it.categoria }.distinct())
        assertEquals(
            listOf("Café com leite", "Cappuccino", "Espresso", "Latte", "Mocha"),
            cardapio.filter { it.categoria == Categoria.CAFE }.map { it.nome },
        )
    }

    @Test
    fun `listar filtra por categoria`() {
        val doces = produtos.listar(categoria = Categoria.DOCE)

        assertEquals(listOf("Bolo de cenoura", "Brownie", "Cookie"), doces.map { it.nome })
    }

    @Test
    fun `busca ignora acento e maiuscula`() {
        assertEquals(listOf("Pão de queijo"), produtos.listar(busca = "PAO").map { it.nome })
        assertEquals(
            listOf("Café com leite", "Café gelado"),
            produtos.listar(busca = "cafe").map { it.nome },
        )
        assertEquals(listOf("Café gelado"), produtos.listar(Categoria.GELADO, "café").map { it.nome })
    }

    @Test
    fun `busca trata curinga do LIKE como texto comum`() {
        assertTrue(produtos.listar(busca = "%").isEmpty())
        assertTrue(produtos.listar(busca = "_").isEmpty())
        assertTrue(produtos.listar(busca = "' OR 1=1 --").isEmpty())
    }

    @Test
    fun `inserir e excluir produto`() {
        val id = produtos.inserir(
            Produto(nome = "Chá mate", descricao = "Gelado", categoria = Categoria.GELADO, precoCentavos = 750),
        )

        val salvo = produtos.listar(busca = "cha mate").single()
        assertEquals(Produto(id, "Chá mate", "Gelado", Categoria.GELADO, 750), salvo)

        assertEquals(1, produtos.excluir(id))
        assertTrue(produtos.listar(busca = "cha mate").isEmpty())
    }

    @Test
    fun `banco recusa produto com preco zero`() {
        assertThrows(SQLiteConstraintException::class.java) {
            produtos.inserir(Produto(nome = "Grátis", descricao = "", categoria = Categoria.CAFE, precoCentavos = 0))
        }
    }

    @Test
    fun `inserir pedido grava itens e total`() {
        val (espresso, brownie) = espressoEBrownie()

        val id = pedidos.inserir(
            cliente = "Ana",
            endereco = null,
            itens = listOf(ItemCarrinho(espresso, 2), ItemCarrinho(brownie, 1)),
            criadoEm = 1_000,
        )

        val pedido = pedidos.listar().single()
        assertEquals(id, pedido.id)
        assertEquals("Ana", pedido.cliente)
        assertNull(pedido.endereco)
        assertEquals(1_000L, pedido.criadoEm)
        assertEquals(2 * 650L + 950L, pedido.totalCentavos)
        assertEquals(listOf("Espresso" to 2, "Brownie" to 1), pedido.itens.map { it.nomeProduto to it.quantidade })
        assertEquals(listOf(650L, 950L), pedido.itens.map { it.precoUnitarioCentavos })
    }

    @Test
    fun `listar traz os pedidos mais recentes primeiro com os itens de cada um`() {
        val (espresso, brownie) = espressoEBrownie()
        pedidos.inserir("Ana", null, listOf(ItemCarrinho(espresso, 1)), criadoEm = 1_000)
        pedidos.inserir("Bruno", "Rua A, 10", listOf(ItemCarrinho(brownie, 3), ItemCarrinho(espresso, 1)), criadoEm = 2_000)
        pedidos.inserir("Carla", null, listOf(ItemCarrinho(brownie, 1)), criadoEm = 3_000)

        val lista = pedidos.listar()

        assertEquals(listOf("Carla", "Bruno", "Ana"), lista.map { it.cliente })
        assertEquals(listOf(1, 2, 1), lista.map { it.itens.size })
        assertEquals("Rua A, 10", lista[1].endereco)
        assertEquals(listOf("Carla", "Bruno"), pedidos.listar(limite = 2).map { it.cliente })
    }

    @Test
    fun `resumo soma todos os pedidos`() {
        assertEquals(0, pedidos.resumo().quantidadePedidos)
        assertEquals(0L, pedidos.resumo().totalCentavos)

        val (espresso, brownie) = espressoEBrownie()
        pedidos.inserir("Ana", null, listOf(ItemCarrinho(espresso, 2)), criadoEm = 1_000)
        pedidos.inserir("Bruno", null, listOf(ItemCarrinho(brownie, 1)), criadoEm = 2_000)

        val resumo = pedidos.resumo()
        assertEquals(2, resumo.quantidadePedidos)
        assertEquals(2 * 650L + 950L, resumo.totalCentavos)
    }

    @Test
    fun `excluir pedido apaga os itens em cascata`() {
        val (espresso, _) = espressoEBrownie()
        val id = pedidos.inserir("Ana", null, listOf(ItemCarrinho(espresso, 2)), criadoEm = 1_000)

        assertEquals(1, pedidos.excluir(id))

        assertTrue(pedidos.listar().isEmpty())
        assertEquals(0L, contarLinhas(CafeteriaDbHelper.TABELA_ITEM_PEDIDO))
    }

    @Test
    fun `excluir produto nao altera pedidos antigos`() {
        val (espresso, _) = espressoEBrownie()
        pedidos.inserir("Ana", null, listOf(ItemCarrinho(espresso, 2)), criadoEm = 1_000)

        produtos.excluir(espresso.id)

        val pedido = pedidos.listar().single()
        assertEquals("Espresso", pedido.itens.single().nomeProduto)
        assertEquals(1_300L, pedido.totalCentavos)
    }

    @Test
    fun `falha no meio da transacao nao deixa pedido pela metade`() {
        val (espresso, _) = espressoEBrownie()
        val itemInvalido = ItemCarrinho(espresso, quantidade = 0)

        assertThrows(SQLiteConstraintException::class.java) {
            pedidos.inserir("Ana", null, listOf(ItemCarrinho(espresso, 1), itemInvalido), criadoEm = 1_000)
        }

        assertEquals(0L, contarLinhas(CafeteriaDbHelper.TABELA_PEDIDO))
        assertEquals(0L, contarLinhas(CafeteriaDbHelper.TABELA_ITEM_PEDIDO))
    }

    @Test
    fun `pedido sem itens nao e aceito`() {
        assertThrows(IllegalArgumentException::class.java) {
            pedidos.inserir("Ana", null, emptyList(), criadoEm = 1_000)
        }
    }

    private fun espressoEBrownie(): Pair<Produto, Produto> {
        val cardapio = produtos.listar()
        return cardapio.first { it.nome == "Espresso" } to cardapio.first { it.nome == "Brownie" }
    }

    private fun contarLinhas(tabela: String): Long =
        helper.readableDatabase.compileStatement("SELECT COUNT(*) FROM $tabela").use {
            it.simpleQueryForLong()
        }
}
