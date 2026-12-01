package br.com.cafeteria.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.cafeteria.R
import br.com.cafeteria.ui.cardapio.CardapioScreen
import br.com.cafeteria.ui.carrinho.CarrinhoScreen
import br.com.cafeteria.ui.creditos.CreditosScreen
import br.com.cafeteria.ui.pedidos.PedidosScreen
import br.com.cafeteria.ui.produto.NovoProdutoScreen
import kotlinx.coroutines.launch

object Rotas {
    const val CARDAPIO = "cardapio"
    const val CARRINHO = "carrinho"
    const val PEDIDOS = "pedidos"
    const val NOVO_PRODUTO = "novo_produto"
    const val CREDITOS = "creditos"
}

private val TELAS_SECUNDARIAS = setOf(Rotas.NOVO_PRODUTO, Rotas.CREDITOS)

private fun tituloDa(rota: String?): String = when (rota) {
    Rotas.CARRINHO -> "Carrinho"
    Rotas.PEDIDOS -> "Pedidos"
    Rotas.NOVO_PRODUTO -> "Novo produto"
    Rotas.CREDITOS -> "Créditos"
    else -> "Cardápio"
}

/** Troca de aba sem empilhar telas repetidas e guardando o estado de cada aba. */
private fun NavHostController.irParaAba(rota: String) {
    navigate(rota) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CafeteriaApp(
    principalViewModel: PrincipalViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val navController = rememberNavController()
    val entradaAtual by navController.currentBackStackEntryAsState()
    val rotaAtual = entradaAtual?.destination?.route
    val telaSecundaria = rotaAtual in TELAS_SECUNDARIAS
    val itensNoCarrinho by principalViewModel.itensNoCarrinho.collectAsStateWithLifecycle()

    val temaEscuro = isSystemInDarkTheme()
    val cores = MaterialTheme.colorScheme
    val corDaBarra = if (temaEscuro) cores.primaryContainer else cores.primary
    val corDoTitulo = if (temaEscuro) cores.onPrimaryContainer else cores.onPrimary

    val snackbar = remember { SnackbarHostState() }
    val escopo = rememberCoroutineScope()
    val mostrarMensagem: (String) -> Unit = remember(snackbar, escopo) {
        { mensagem ->
            escopo.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(mensagem)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tituloDa(rotaAtual)) },
                navigationIcon = {
                    if (telaSecundaria) {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    }
                },
                actions = {
                    if (!telaSecundaria) {
                        IconButton(
                            onClick = { navController.navigate(Rotas.CREDITOS) { launchSingleTop = true } },
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = "Créditos")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = corDaBarra,
                    titleContentColor = corDoTitulo,
                    navigationIconContentColor = corDoTitulo,
                    actionIconContentColor = corDoTitulo,
                ),
            )
        },
        bottomBar = {
            if (!telaSecundaria) {
                BarraInferior(
                    rotaAtual = rotaAtual,
                    itensNoCarrinho = itensNoCarrinho,
                    aoSelecionar = navController::irParaAba,
                )
            }
        },
        floatingActionButton = {
            if (rotaAtual == Rotas.CARDAPIO) {
                ExtendedFloatingActionButton(
                    onClick = { navController.navigate(Rotas.NOVO_PRODUTO) { launchSingleTop = true } },
                    // O leitor de tela lê a descrição do ícone, não o texto do botão.
                    icon = { Icon(Icons.Filled.Add, contentDescription = "Novo produto") },
                    text = { Text("Novo produto") },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { espacamento ->
        NavHost(
            navController = navController,
            startDestination = Rotas.CARDAPIO,
            modifier = Modifier
                .padding(espacamento)
                .consumeWindowInsets(espacamento)
                .imePadding(),
        ) {
            composable(Rotas.CARDAPIO) {
                CardapioScreen(aoMostrarMensagem = mostrarMensagem)
            }
            composable(Rotas.CARRINHO) {
                CarrinhoScreen(
                    aoMostrarMensagem = mostrarMensagem,
                    aoRegistrarPedido = { pedidoId ->
                        navController.irParaAba(Rotas.PEDIDOS)
                        mostrarMensagem("Pedido #$pedidoId registrado!")
                    },
                    aoVerCardapio = { navController.irParaAba(Rotas.CARDAPIO) },
                )
            }
            composable(Rotas.PEDIDOS) {
                PedidosScreen(aoMostrarMensagem = mostrarMensagem)
            }
            composable(Rotas.NOVO_PRODUTO) {
                NovoProdutoScreen(
                    aoSalvar = { nome ->
                        navController.navigateUp()
                        mostrarMensagem("$nome adicionado ao cardápio")
                    },
                    aoMostrarMensagem = mostrarMensagem,
                )
            }
            composable(Rotas.CREDITOS) {
                CreditosScreen()
            }
        }
    }
}

@Composable
private fun BarraInferior(
    rotaAtual: String?,
    itensNoCarrinho: Int,
    aoSelecionar: (String) -> Unit,
) {
    NavigationBar {
        NavigationBarItem(
            selected = rotaAtual == Rotas.CARDAPIO,
            onClick = { aoSelecionar(Rotas.CARDAPIO) },
            icon = { Icon(painterResource(R.drawable.ic_cafe), contentDescription = null) },
            label = { Text("Cardápio") },
        )
        NavigationBarItem(
            selected = rotaAtual == Rotas.CARRINHO,
            onClick = { aoSelecionar(Rotas.CARRINHO) },
            icon = {
                BadgedBox(
                    badge = {
                        if (itensNoCarrinho > 0) Badge { Text(itensNoCarrinho.toString()) }
                    },
                ) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                }
            },
            label = { Text("Carrinho") },
        )
        NavigationBarItem(
            selected = rotaAtual == Rotas.PEDIDOS,
            onClick = { aoSelecionar(Rotas.PEDIDOS) },
            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
            label = { Text("Pedidos") },
        )
    }
}
