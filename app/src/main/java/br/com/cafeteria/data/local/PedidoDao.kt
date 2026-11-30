package br.com.cafeteria.data.local

import android.content.ContentValues
import br.com.cafeteria.data.local.CafeteriaDbHelper.Companion.TABELA_ITEM_PEDIDO
import br.com.cafeteria.data.local.CafeteriaDbHelper.Companion.TABELA_PEDIDO
import br.com.cafeteria.domain.model.ItemCarrinho
import br.com.cafeteria.domain.model.ItemPedido
import br.com.cafeteria.domain.model.Pedido
import br.com.cafeteria.domain.model.ResumoVendas

class PedidoDao(private val helper: CafeteriaDbHelper) {

    /**
     * Grava o pedido e todos os itens em UMA transação: ou salva tudo ou não
     * salva nada, e o SQLite faz um único commit em disco (bem mais rápido do
     * que um commit por insert). O INSERT dos itens é compilado uma vez só.
     */
    fun inserir(
        cliente: String,
        endereco: String?,
        itens: List<ItemCarrinho>,
        criadoEm: Long,
    ): Long {
        require(itens.isNotEmpty()) { "Pedido sem itens" }

        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val valores = ContentValues(4).apply {
                put("cliente", cliente)
                put("endereco", endereco)
                put("total_centavos", itens.sumOf { it.subtotalCentavos })
                put("criado_em", criadoEm)
            }
            val pedidoId = db.insertOrThrow(TABELA_PEDIDO, null, valores)

            db.compileStatement(SQL_INSERIR_ITEM).use { insert ->
                for (item in itens) {
                    insert.bindLong(1, pedidoId)
                    insert.bindLong(2, item.produto.id)
                    insert.bindString(3, item.produto.nome)
                    insert.bindLong(4, item.quantidade.toLong())
                    insert.bindLong(5, item.produto.precoCentavos)
                    insert.executeInsert()
                    insert.clearBindings()
                }
            }

            db.setTransactionSuccessful()
            return pedidoId
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Traz os pedidos mais recentes com seus itens em uma única consulta com
     * JOIN. A alternativa ingênua (1 consulta de pedidos + 1 consulta de itens
     * para cada pedido) faria N+1 idas ao banco.
     */
    fun listar(limite: Int = LIMITE_PADRAO): List<Pedido> {
        helper.readableDatabase.rawQuery(SQL_LISTAR, arrayOf(limite.toString())).use { cursor ->
            val pedidos = ArrayList<Pedido>()
            var idAtual = -1L
            var itensAtuais = ArrayList<ItemPedido>()

            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                // As linhas chegam agrupadas por pedido; quando o id muda, começa outro pedido.
                if (id != idAtual) {
                    idAtual = id
                    itensAtuais = ArrayList()
                    pedidos += Pedido(
                        id = id,
                        cliente = cursor.getString(1),
                        endereco = if (cursor.isNull(2)) null else cursor.getString(2),
                        totalCentavos = cursor.getLong(3),
                        criadoEm = cursor.getLong(4),
                        itens = itensAtuais,
                    )
                }
                itensAtuais += ItemPedido(
                    nomeProduto = cursor.getString(5),
                    quantidade = cursor.getInt(6),
                    precoUnitarioCentavos = cursor.getLong(7),
                )
            }
            return pedidos
        }
    }

    /** Total e quantidade calculados pelo próprio SQLite (COUNT/SUM), sem carregar os pedidos. */
    fun resumo(): ResumoVendas {
        helper.readableDatabase.rawQuery(SQL_RESUMO, null).use { cursor ->
            cursor.moveToFirst()
            return ResumoVendas(
                quantidadePedidos = cursor.getInt(0),
                totalCentavos = cursor.getLong(1),
            )
        }
    }

    /** Os itens são apagados junto pelo ON DELETE CASCADE. */
    fun excluir(id: Long): Int =
        helper.writableDatabase.delete(TABELA_PEDIDO, "id = ?", arrayOf(id.toString()))

    companion object {
        const val LIMITE_PADRAO = 100

        private const val SQL_INSERIR_ITEM = """
            INSERT INTO $TABELA_ITEM_PEDIDO
                (pedido_id, produto_id, nome_produto, quantidade, preco_unitario_centavos)
            VALUES (?, ?, ?, ?, ?)"""

        private const val SQL_LISTAR = """
            SELECT p.id, p.cliente, p.endereco, p.total_centavos, p.criado_em,
                   i.nome_produto, i.quantidade, i.preco_unitario_centavos
            FROM (
                SELECT id, cliente, endereco, total_centavos, criado_em
                FROM $TABELA_PEDIDO
                ORDER BY criado_em DESC, id DESC
                LIMIT ?
            ) p
            JOIN $TABELA_ITEM_PEDIDO i ON i.pedido_id = p.id
            ORDER BY p.criado_em DESC, p.id DESC, i.id"""

        private const val SQL_RESUMO =
            "SELECT COUNT(*), COALESCE(SUM(total_centavos), 0) FROM $TABELA_PEDIDO"
    }
}
