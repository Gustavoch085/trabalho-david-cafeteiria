package br.com.cafeteria.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.cafeteria.data.repository.CarrinhoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Alimenta o contador de itens mostrado no ícone do carrinho da barra inferior. */
class PrincipalViewModel(carrinho: CarrinhoRepository) : ViewModel() {

    val itensNoCarrinho: StateFlow<Int> = carrinho.itens
        .map { itens -> itens.values.sumOf { it.quantidade } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}
