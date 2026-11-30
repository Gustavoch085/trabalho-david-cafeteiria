package br.com.cafeteria.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.com.cafeteria.AppContainer
import br.com.cafeteria.CafeteriaApplication
import br.com.cafeteria.ui.cardapio.CardapioViewModel
import br.com.cafeteria.ui.carrinho.CarrinhoViewModel
import br.com.cafeteria.ui.pedidos.PedidosViewModel
import br.com.cafeteria.ui.produto.NovoProdutoViewModel

/** Fábrica única que entrega os repositórios para cada ViewModel. */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { PrincipalViewModel(container().carrinhoRepository) }
        initializer { CardapioViewModel(container().produtoRepository, container().carrinhoRepository) }
        initializer {
            CarrinhoViewModel(
                carrinho = container().carrinhoRepository,
                pedidos = container().pedidoRepository,
                enderecos = container().enderecoRepository,
            )
        }
        initializer { PedidosViewModel(container().pedidoRepository) }
        initializer { NovoProdutoViewModel(container().produtoRepository) }
    }
}

private fun CreationExtras.container(): AppContainer =
    (this[APPLICATION_KEY] as CafeteriaApplication).container
