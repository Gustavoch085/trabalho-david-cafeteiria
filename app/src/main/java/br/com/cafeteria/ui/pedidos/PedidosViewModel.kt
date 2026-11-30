package br.com.cafeteria.ui.pedidos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.cafeteria.data.repository.PedidoRepository
import br.com.cafeteria.domain.model.Pedido
import br.com.cafeteria.domain.model.ResumoVendas
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PedidosUiState(
    val carregando: Boolean = true,
    val pedidos: List<Pedido> = emptyList(),
    val resumo: ResumoVendas = ResumoVendas(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class PedidosViewModel(private val repository: PedidoRepository) : ViewModel() {

    /** Recarrega sozinho sempre que um pedido é gravado ou excluído. */
    val uiState: StateFlow<PedidosUiState> = repository.alteracoes
        .mapLatest {
            PedidosUiState(
                carregando = false,
                pedidos = repository.listar(),
                resumo = repository.resumo(),
            )
        }
        .catch { emit(PedidosUiState(carregando = false)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PedidosUiState())

    fun excluir(pedido: Pedido) {
        viewModelScope.launch { repository.excluir(pedido.id) }
    }
}
