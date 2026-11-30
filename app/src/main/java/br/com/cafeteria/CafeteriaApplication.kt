package br.com.cafeteria

import android.app.Application
import android.content.Context
import br.com.cafeteria.data.local.CafeteriaDbHelper
import br.com.cafeteria.data.local.PedidoDao
import br.com.cafeteria.data.local.ProdutoDao
import br.com.cafeteria.data.remote.ViaCepApi
import br.com.cafeteria.data.repository.CarrinhoRepository
import br.com.cafeteria.data.repository.EnderecoRepository
import br.com.cafeteria.data.repository.PedidoRepository
import br.com.cafeteria.data.repository.ProdutoRepository

class CafeteriaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/**
 * Injeção de dependência manual. Tudo é `by lazy`: o banco só é aberto quando
 * a primeira tela pede dados (e isso já acontece fora da thread principal),
 * então a abertura do app não espera o SQLite.
 */
class AppContainer(context: Context) {
    private val dbHelper by lazy { CafeteriaDbHelper(context) }

    val produtoRepository by lazy { ProdutoRepository(ProdutoDao(dbHelper)) }
    val pedidoRepository by lazy { PedidoRepository(PedidoDao(dbHelper)) }
    val enderecoRepository by lazy { EnderecoRepository(ViaCepApi()) }
    val carrinhoRepository by lazy { CarrinhoRepository() }
}
