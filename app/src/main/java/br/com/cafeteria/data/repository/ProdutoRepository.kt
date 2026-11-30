package br.com.cafeteria.data.repository

import br.com.cafeteria.data.local.ProdutoDao
import br.com.cafeteria.domain.model.Categoria
import br.com.cafeteria.domain.model.Produto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * Único ponto de acesso aos produtos para o resto do app.
 * Todo acesso ao SQLite é feito em [io], fora da thread principal.
 */
class ProdutoRepository(
    private val dao: ProdutoDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val _alteracoes = MutableStateFlow(0)

    /** Muda de valor a cada escrita; as telas observam para recarregar a lista. */
    val alteracoes: StateFlow<Int> = _alteracoes.asStateFlow()

    suspend fun listar(categoria: Categoria?, busca: String): List<Produto> =
        withContext(io) { dao.listar(categoria, busca) }

    suspend fun inserir(produto: Produto): Long {
        val id = withContext(io) { dao.inserir(produto) }
        _alteracoes.update { it + 1 }
        return id
    }

    suspend fun excluir(id: Long) {
        withContext(io) { dao.excluir(id) }
        _alteracoes.update { it + 1 }
    }
}
