package br.com.cafeteria.ui.cardapio

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.cafeteria.R
import br.com.cafeteria.domain.model.Categoria
import br.com.cafeteria.domain.model.Produto
import br.com.cafeteria.ui.AppViewModelProvider
import br.com.cafeteria.ui.componentes.Carregando
import br.com.cafeteria.ui.componentes.DialogoConfirmacao
import br.com.cafeteria.ui.componentes.EstadoVazio
import br.com.cafeteria.ui.componentes.IconeCategoria
import br.com.cafeteria.ui.componentes.SeletorQuantidade
import br.com.cafeteria.util.Moeda

@Composable
fun CardapioScreen(
    aoMostrarMensagem: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CardapioViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    // collectAsStateWithLifecycle para de coletar quando o app vai para segundo plano.
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    var produtoParaExcluir by remember { mutableStateOf<Produto?>(null) }

    // LazyColumn só compõe os cards visíveis. A key estável (id) faz o Compose
    // reaproveitar o card quando a lista muda, sem redesenhar tudo.
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "busca") {
            CampoBusca(
                texto = viewModel.busca,
                aoAlterar = viewModel::alterarBusca,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
        }
        item(key = "categorias") {
            FiltroCategorias(
                selecionada = estado.categoria,
                aoSelecionar = viewModel::selecionarCategoria,
            )
        }

        when {
            estado.carregando -> item(key = "carregando") {
                Carregando(Modifier.fillParentMaxHeight(0.5f))
            }

            estado.produtos.isEmpty() -> item(key = "vazio") {
                EstadoVazio(
                    icone = painterResource(R.drawable.ic_cafe),
                    titulo = "Nenhum produto encontrado",
                    descricao = "Tente outro nome ou outra categoria.",
                    modifier = Modifier.fillParentMaxHeight(0.5f),
                )
            }

            else -> items(items = estado.produtos, key = { it.id }) { produto ->
                ProdutoCard(
                    produto = produto,
                    quantidade = estado.carrinho[produto.id]?.quantidade ?: 0,
                    aoAdicionar = { viewModel.adicionar(produto) },
                    aoDiminuir = { viewModel.diminuir(produto) },
                    aoExcluir = { produtoParaExcluir = produto },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }

    produtoParaExcluir?.let { produto ->
        DialogoConfirmacao(
            titulo = "Excluir produto?",
            mensagem = "\"${produto.nome}\" será removido do cardápio. Os pedidos já feitos não mudam.",
            textoConfirmar = "Excluir",
            aoConfirmar = {
                viewModel.excluir(produto)
                produtoParaExcluir = null
                aoMostrarMensagem("${produto.nome} removido do cardápio")
            },
            aoCancelar = { produtoParaExcluir = null },
        )
    }
}

@Composable
private fun CampoBusca(texto: String, aoAlterar: (String) -> Unit, modifier: Modifier = Modifier) {
    val foco = LocalFocusManager.current
    OutlinedTextField(
        value = texto,
        onValueChange = aoAlterar,
        modifier = modifier,
        placeholder = { Text("Buscar no cardápio") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (texto.isNotEmpty()) {
                IconButton(onClick = { aoAlterar("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Limpar busca")
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { foco.clearFocus() }),
    )
}

@Composable
private fun FiltroCategorias(selecionada: Categoria?, aoSelecionar: (Categoria?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selecionada == null,
            onClick = { aoSelecionar(null) },
            label = { Text("Todos") },
        )
        Categoria.entries.forEach { categoria ->
            FilterChip(
                selected = selecionada == categoria,
                onClick = { aoSelecionar(categoria) },
                label = { Text(categoria.rotulo) },
            )
        }
    }
}

@Composable
private fun ProdutoCard(
    produto: Produto,
    quantidade: Int,
    aoAdicionar: () -> Unit,
    aoDiminuir: () -> Unit,
    aoExcluir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconeCategoria(produto.categoria)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = produto.nome,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (produto.descricao.isNotBlank()) {
                        Text(
                            text = produto.descricao,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                MenuDoProduto(aoExcluir = aoExcluir)
            }
            Row(
                modifier = Modifier
                    .padding(end = 12.dp)
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = Moeda.formatar(produto.precoCentavos),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                if (quantidade == 0) {
                    FilledTonalButton(onClick = aoAdicionar) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Adicionar")
                    }
                } else {
                    SeletorQuantidade(
                        quantidade = quantidade,
                        aoDiminuir = aoDiminuir,
                        aoAumentar = aoAdicionar,
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuDoProduto(aoExcluir: () -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { aberto = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções")
        }
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            DropdownMenuItem(
                text = { Text("Excluir do cardápio") },
                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                onClick = {
                    aberto = false
                    aoExcluir()
                },
            )
        }
    }
}
