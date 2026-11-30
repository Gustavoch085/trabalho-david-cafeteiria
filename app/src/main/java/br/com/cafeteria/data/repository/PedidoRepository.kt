package br.com.cafeteria.data.repository

import br.com.cafeteria.data.local.PedidoDao
import br.com.cafeteria.domain.model.ItemCarrinho
import br.com.cafeteria.domain.model.Pedido
import br.com.cafeteria.domain.model.ResumoVendas
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

class PedidoRepository(
    private val dao: PedidoDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val agora: () -> Long = System::currentTimeMillis,
) {
    private val _alteracoes = MutableStateFlow(0)
    val alteracoes: StateFlow<Int> = _alteracoes.asStateFlow()

    suspend fun registrar(cliente: String, endereco: String?, itens: List<ItemCarrinho>): Long {
        val id = withContext(io) { dao.inserir(cliente, endereco, itens, agora()) }
        _alteracoes.update { it + 1 }
        return id
    }

    suspend fun listar(): List<Pedido> = withContext(io) { dao.listar() }

    suspend fun resumo(): ResumoVendas = withContext(io) { dao.resumo() }

    suspend fun excluir(id: Long) {
        withContext(io) { dao.excluir(id) }
        _alteracoes.update { it + 1 }
    }
}
