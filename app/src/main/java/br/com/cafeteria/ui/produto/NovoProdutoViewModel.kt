package br.com.cafeteria.ui.produto

import android.database.sqlite.SQLiteException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.cafeteria.data.repository.ProdutoRepository
import br.com.cafeteria.domain.Validador
import br.com.cafeteria.domain.model.Categoria
import br.com.cafeteria.domain.model.Produto
import br.com.cafeteria.util.Moeda
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class FormProduto(
    val nome: String = "",
    val descricao: String = "",
    val preco: String = "",
    val categoria: Categoria = Categoria.CAFE,
    val erroNome: String? = null,
    val erroPreco: String? = null,
    val salvando: Boolean = false,
)

sealed interface EventoProduto {
    data class Salvo(val nome: String) : EventoProduto
    data class Falha(val mensagem: String) : EventoProduto
}

class NovoProdutoViewModel(private val repository: ProdutoRepository) : ViewModel() {

    var form by mutableStateOf(FormProduto())
        private set

    private val _eventos = Channel<EventoProduto>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    fun alterarNome(texto: String) {
        form = form.copy(nome = texto.take(Validador.TAMANHO_MAXIMO_NOME), erroNome = null)
    }

    fun alterarDescricao(texto: String) {
        form = form.copy(descricao = texto.take(Validador.TAMANHO_MAXIMO_DESCRICAO))
    }

    fun alterarPreco(texto: String) {
        val permitido = texto.filter { it.isDigit() || it == ',' || it == '.' }.take(9)
        form = form.copy(preco = permitido, erroPreco = null)
    }

    fun alterarCategoria(categoria: Categoria) {
        form = form.copy(categoria = categoria)
    }

    fun salvar() {
        if (form.salvando) return

        val validado = form.copy(
            erroNome = Validador.nomeProduto(form.nome),
            erroPreco = Validador.preco(form.preco),
        )
        if (validado.erroNome != null || validado.erroPreco != null) {
            form = validado
            return
        }

        val produto = Produto(
            nome = validado.nome.trim(),
            descricao = validado.descricao.trim(),
            categoria = validado.categoria,
            precoCentavos = Moeda.paraCentavos(validado.preco) ?: return,
        )

        form = validado.copy(salvando = true)
        viewModelScope.launch {
            try {
                repository.inserir(produto)
                form = FormProduto()
                _eventos.send(EventoProduto.Salvo(produto.nome))
            } catch (e: SQLiteException) {
                form = form.copy(salvando = false)
                _eventos.send(EventoProduto.Falha("Não foi possível salvar o produto. Tente de novo."))
            }
        }
    }
}
