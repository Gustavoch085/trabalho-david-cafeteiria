package br.com.cafeteria.ui.cardapio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.cafeteria.data.repository.CarrinhoRepository
import br.com.cafeteria.data.repository.ProdutoRepository
import br.com.cafeteria.domain.model.Categoria
import br.com.cafeteria.domain.model.ItemCarrinho
import br.com.cafeteria.domain.model.Produto
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CardapioUiState(
    val carregando: Boolean = true,
    val produtos: List<Produto> = emptyList(),
    val categoria: Categoria? = null,
    val carrinho: Map<Long, ItemCarrinho> = emptyMap(),
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class CardapioViewModel(
    private val produtoRepository: ProdutoRepository,
    private val carrinhoRepository: CarrinhoRepository,
) : ViewModel() {

    /** Texto do campo de busca (estado do Compose para a digitação não ter atraso). */
    var busca by mutableStateOf("")
        private set

    private val termoBusca = MutableStateFlow("")
    private val categoria = MutableStateFlow<Categoria?>(null)

    /**
     * - debounce: só consulta o banco quando o usuário para de digitar por
     *   300 ms, em vez de uma consulta por letra;
     * - mapLatest: se chegar um filtro novo com a consulta anterior ainda
     *   rodando, a anterior é cancelada e o resultado velho é descartado.
     */
    private val produtosFiltrados = combine(
        categoria,
        termoBusca.debounce { termo -> if (termo.isEmpty()) 0L else ATRASO_BUSCA_MS },
        produtoRepository.alteracoes,
    ) { categoria, termo, _ -> categoria to termo }
        .mapLatest { (categoria, termo) -> produtoRepository.listar(categoria, termo) }
        .catch { emit(emptyList()) }

    val uiState: StateFlow<CardapioUiState> = combine(
        produtosFiltrados,
        categoria,
        carrinhoRepository.itens,
    ) { produtos, categoria, carrinho ->
        CardapioUiState(
            carregando = false,
            produtos = produtos,
            categoria = categoria,
            carrinho = carrinho,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CardapioUiState())

    fun alterarBusca(texto: String) {
        busca = texto.take(TAMANHO_MAXIMO_BUSCA)
        termoBusca.value = busca
    }

    fun selecionarCategoria(nova: Categoria?) {
        categoria.value = nova
    }

    fun adicionar(produto: Produto) = carrinhoRepository.adicionar(produto)

    fun diminuir(produto: Produto) = carrinhoRepository.diminuir(produto.id)

    fun excluir(produto: Produto) {
        viewModelScope.launch {
            produtoRepository.excluir(produto.id)
            carrinhoRepository.remover(produto.id)
        }
    }

    private companion object {
        const val ATRASO_BUSCA_MS = 300L
        const val TAMANHO_MAXIMO_BUSCA = 30
    }
}
