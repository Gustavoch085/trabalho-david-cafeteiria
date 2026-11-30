package br.com.cafeteria.data.local

import br.com.cafeteria.data.local.CafeteriaDbHelper.Companion.SQL_INSERIR_PRODUTO
import br.com.cafeteria.data.local.CafeteriaDbHelper.Companion.TABELA_PRODUTO
import br.com.cafeteria.domain.model.Categoria
import br.com.cafeteria.domain.model.Produto
import br.com.cafeteria.util.semAcento

/**
 * Acesso à tabela de produtos. As funções são bloqueantes de propósito:
 * quem decide a thread é o repositório (Dispatchers.IO).
 */
class ProdutoDao(private val helper: CafeteriaDbHelper) {

    fun inserir(produto: Produto): Long =
        helper.writableDatabase.compileStatement(SQL_INSERIR_PRODUTO).use { insert ->
            insert.bindString(1, produto.nome)
            insert.bindString(2, produto.nome.semAcento())
            insert.bindString(3, produto.descricao)
            insert.bindString(4, produto.categoria.name)
            insert.bindLong(5, produto.precoCentavos)
            insert.executeInsert()
        }

    /**
     * Lista o cardápio já filtrado e ordenado pelo SQLite, em vez de trazer
     * tudo para a memória e filtrar em Kotlin. Os valores vão como parâmetros
     * (?) para o SQLite reaproveitar o plano da consulta e evitar SQL injection.
     */
    fun listar(categoria: Categoria? = null, busca: String = ""): List<Produto> {
        val filtros = ArrayList<String>(2)
        val argumentos = ArrayList<String>(2)

        if (categoria != null) {
            filtros += "categoria = ?"
            argumentos += categoria.name
        }
        val termo = busca.trim().semAcento()
        if (termo.isNotEmpty()) {
            filtros += "nome_busca LIKE ? ESCAPE '\\'"
            argumentos += "%${escaparLike(termo)}%"
        }

        val sql = buildString {
            append("SELECT id, nome, descricao, categoria, preco_centavos FROM $TABELA_PRODUTO")
            if (filtros.isNotEmpty()) append(" WHERE ").append(filtros.joinToString(" AND "))
            append(" ORDER BY categoria, nome_busca")
        }

        helper.readableDatabase.rawQuery(sql, argumentos.toTypedArray()).use { cursor ->
            val produtos = ArrayList<Produto>(cursor.count)
            while (cursor.moveToNext()) {
                produtos += Produto(
                    id = cursor.getLong(0),
                    nome = cursor.getString(1),
                    descricao = cursor.getString(2),
                    categoria = Categoria.valueOf(cursor.getString(3)),
                    precoCentavos = cursor.getLong(4),
                )
            }
            return produtos
        }
    }

    fun excluir(id: Long): Int =
        helper.writableDatabase.delete(TABELA_PRODUTO, "id = ?", arrayOf(id.toString()))

    private fun escaparLike(texto: String): String =
        texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
}
