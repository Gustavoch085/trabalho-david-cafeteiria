package br.com.cafeteria.data.repository

import br.com.cafeteria.domain.model.ItemCarrinho
import br.com.cafeteria.domain.model.Produto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Carrinho em memória, compartilhado entre a tela do cardápio e a do carrinho.
 * O Map (id do produto -> item) dá acesso O(1) e mantém a ordem de inserção.
 */
class CarrinhoRepository {

    private val _itens = MutableStateFlow<Map<Long, ItemCarrinho>>(emptyMap())
    val itens: StateFlow<Map<Long, ItemCarrinho>> = _itens.asStateFlow()

    fun adicionar(produto: Produto) = _itens.update { atual ->
        val quantidade = atual[produto.id]?.quantidade ?: 0
        if (quantidade >= QUANTIDADE_MAXIMA) atual
        else atual + (produto.id to ItemCarrinho(produto, quantidade + 1))
    }

    fun diminuir(produtoId: Long) = _itens.update { atual ->
        val item = atual[produtoId] ?: return@update atual
        if (item.quantidade <= 1) atual - produtoId
        else atual + (produtoId to item.copy(quantidade = item.quantidade - 1))
    }

    fun remover(produtoId: Long) = _itens.update { it - produtoId }

    fun limpar() {
        _itens.value = emptyMap()
    }

    companion object {
        const val QUANTIDADE_MAXIMA = 99
    }
}
