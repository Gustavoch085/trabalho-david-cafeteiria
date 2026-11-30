package br.com.cafeteria.ui.carrinho

import android.database.sqlite.SQLiteException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.cafeteria.data.repository.CarrinhoRepository
import br.com.cafeteria.data.repository.EnderecoRepository
import br.com.cafeteria.data.repository.PedidoRepository
import br.com.cafeteria.data.repository.ResultadoCep
import br.com.cafeteria.domain.Validador
import br.com.cafeteria.domain.model.ItemCarrinho
import br.com.cafeteria.domain.model.Produto
import br.com.cafeteria.util.formatarCep
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CarrinhoUiState(
    val itens: List<ItemCarrinho> = emptyList(),
    val totalCentavos: Long = 0,
)

data class FormPedido(
    val cliente: String = "",
    val entrega: Boolean = false,
    val cep: String = "",
    val logradouro: String = "",
    val numero: String = "",
    val bairro: String = "",
    val cidade: String = "",
    val erroCliente: String? = null,
    val erroCep: String? = null,
    val erroLogradouro: String? = null,
    val erroNumero: String? = null,
    val buscandoCep: Boolean = false,
    val avisoCep: String? = null,
    val enviando: Boolean = false,
)

sealed interface EventoCarrinho {
    data class Aviso(val mensagem: String) : EventoCarrinho
    data class PedidoRegistrado(val pedidoId: Long) : EventoCarrinho
}

class CarrinhoViewModel(
    private val carrinho: CarrinhoRepository,
    private val pedidos: PedidoRepository,
    private val enderecos: EnderecoRepository,
) : ViewModel() {

    val uiState: StateFlow<CarrinhoUiState> = carrinho.itens
        .map { itens ->
            CarrinhoUiState(
                itens = itens.values.toList(),
                totalCentavos = itens.values.sumOf { it.subtotalCentavos },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CarrinhoUiState())

    var form by mutableStateOf(FormPedido())
        private set

    private val _eventos = Channel<EventoCarrinho>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    private var buscaCep: Job? = null

    fun adicionar(produto: Produto) = carrinho.adicionar(produto)

    fun diminuir(produto: Produto) = carrinho.diminuir(produto.id)

    fun remover(produto: Produto) = carrinho.remover(produto.id)

    fun alterarCliente(texto: String) {
        form = form.copy(cliente = texto.take(Validador.TAMANHO_MAXIMO_NOME), erroCliente = null)
    }

    fun alterarEntrega(entrega: Boolean) {
        form = form.copy(entrega = entrega)
    }

    fun alterarLogradouro(texto: String) {
        form = form.copy(logradouro = texto.take(TAMANHO_MAXIMO_ENDERECO), erroLogradouro = null)
    }

    fun alterarNumero(texto: String) {
        form = form.copy(numero = texto.take(TAMANHO_MAXIMO_NUMERO), erroNumero = null)
    }

    fun alterarBairro(texto: String) {
        form = form.copy(bairro = texto.take(TAMANHO_MAXIMO_ENDERECO))
    }

    fun alterarCidade(texto: String) {
        form = form.copy(cidade = texto.take(TAMANHO_MAXIMO_ENDERECO))
    }

    /**
     * Aceita só números. Ao completar 8 dígitos dispara a consulta na ViaCEP
     * em uma coroutine; a tela continua respondendo enquanto a rede trabalha.
     */
    fun alterarCep(texto: String) {
        val digitos = texto.filter(Char::isDigit).take(8)
        if (digitos == form.cep) return

        // Se o usuário mudou o CEP, a resposta da consulta anterior não interessa mais.
        buscaCep?.cancel()
        form = form.copy(cep = digitos, erroCep = null, avisoCep = null, buscandoCep = false)

        if (digitos.length == 8) {
            buscaCep = viewModelScope.launch { buscarEndereco(digitos) }
        }
    }

    private suspend fun buscarEndereco(cep: String) {
        form = form.copy(buscandoCep = true)
        form = when (val resultado = enderecos.buscarPorCep(cep)) {
            is ResultadoCep.Encontrado -> {
                val endereco = resultado.endereco
                form.copy(
                    buscandoCep = false,
                    logradouro = endereco.logradouro,
                    bairro = endereco.bairro,
                    cidade = listOf(endereco.cidade, endereco.uf)
                        .filter { it.isNotBlank() }
                        .joinToString("/"),
                    erroLogradouro = null,
                    avisoCep = "Endereço preenchido pelo CEP",
                )
            }
            ResultadoCep.NaoEncontrado -> form.copy(
                buscandoCep = false,
                avisoCep = "CEP não encontrado. Confira o número ou preencha o endereço.",
            )
            ResultadoCep.FalhaDeRede -> form.copy(
                buscandoCep = false,
                avisoCep = "Sem conexão para buscar o CEP. Preencha o endereço manualmente.",
            )
        }
    }

    fun finalizar() {
        if (form.enviando) return

        val itens = carrinho.itens.value.values.toList()
        if (itens.isEmpty()) {
            _eventos.trySend(EventoCarrinho.Aviso("Adicione pelo menos um item ao carrinho"))
            return
        }

        val validado = form.copy(
            erroCliente = Validador.nomeCliente(form.cliente),
            erroCep = if (form.entrega) Validador.cep(form.cep) else null,
            erroLogradouro = if (form.entrega) Validador.logradouro(form.logradouro) else null,
            erroNumero = if (form.entrega) Validador.numero(form.numero) else null,
        )
        val temErro = validado.erroCliente != null || validado.erroCep != null ||
            validado.erroLogradouro != null || validado.erroNumero != null
        if (temErro) {
            form = validado
            _eventos.trySend(EventoCarrinho.Aviso("Confira os campos destacados"))
            return
        }

        form = validado.copy(enviando = true)
        viewModelScope.launch {
            try {
                val pedidoId = pedidos.registrar(
                    cliente = validado.cliente.trim(),
                    endereco = if (validado.entrega) montarEndereco(validado) else null,
                    itens = itens,
                )
                buscaCep?.cancel()
                carrinho.limpar()
                form = FormPedido()
                _eventos.send(EventoCarrinho.PedidoRegistrado(pedidoId))
            } catch (e: SQLiteException) {
                form = form.copy(enviando = false)
                _eventos.send(EventoCarrinho.Aviso("Não foi possível salvar o pedido. Tente de novo."))
            }
        }
    }

    private fun montarEndereco(form: FormPedido): String = buildString {
        append(form.logradouro.trim()).append(", ").append(form.numero.trim())
        if (form.bairro.isNotBlank()) append(" - ").append(form.bairro.trim())
        if (form.cidade.isNotBlank()) append(", ").append(form.cidade.trim())
        append(" - CEP ").append(formatarCep(form.cep))
    }

    private companion object {
        const val TAMANHO_MAXIMO_ENDERECO = 60
        const val TAMANHO_MAXIMO_NUMERO = 8
    }
}
