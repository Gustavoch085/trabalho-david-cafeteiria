package br.com.cafeteria.ui.carrinho

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.cafeteria.domain.model.ItemCarrinho
import br.com.cafeteria.ui.AppViewModelProvider
import br.com.cafeteria.ui.componentes.EstadoVazio
import br.com.cafeteria.ui.componentes.IconeCategoria
import br.com.cafeteria.ui.componentes.SeletorQuantidade
import br.com.cafeteria.util.Moeda

@Composable
fun CarrinhoScreen(
    aoMostrarMensagem: (String) -> Unit,
    aoRegistrarPedido: (Long) -> Unit,
    aoVerCardapio: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CarrinhoViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val form = viewModel.form
    val mostrarMensagem by rememberUpdatedState(aoMostrarMensagem)
    val registrarPedido by rememberUpdatedState(aoRegistrarPedido)

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is EventoCarrinho.Aviso -> mostrarMensagem(evento.mensagem)
                is EventoCarrinho.PedidoRegistrado -> registrarPedido(evento.pedidoId)
            }
        }
    }

    if (estado.itens.isEmpty()) {
        EstadoVazio(
            icone = rememberVectorPainter(Icons.Filled.ShoppingCart),
            titulo = "Seu carrinho está vazio",
            descricao = "Escolha os produtos no cardápio para montar o pedido.",
            modifier = modifier,
            acao = { Button(onClick = aoVerCardapio) { Text("Ver cardápio") } },
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = estado.itens, key = { it.produto.id }) { item ->
            ItemCarrinhoCard(
                item = item,
                aoAumentar = { viewModel.adicionar(item.produto) },
                aoDiminuir = { viewModel.diminuir(item.produto) },
                aoRemover = { viewModel.remover(item.produto) },
            )
        }

        item(key = "total") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Total", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text(
                    text = Moeda.formatar(estado.totalCentavos),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            HorizontalDivider()
        }

        item(key = "formulario") {
            FormularioPedido(
                form = form,
                aoAlterarCliente = viewModel::alterarCliente,
                aoAlterarEntrega = viewModel::alterarEntrega,
                aoAlterarCep = viewModel::alterarCep,
                aoAlterarLogradouro = viewModel::alterarLogradouro,
                aoAlterarNumero = viewModel::alterarNumero,
                aoAlterarBairro = viewModel::alterarBairro,
                aoAlterarCidade = viewModel::alterarCidade,
            )
        }

        item(key = "finalizar") {
            Button(
                onClick = viewModel::finalizar,
                enabled = !form.enviando,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(52.dp),
            ) {
                if (form.enviando) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Finalizar pedido")
                }
            }
        }
    }
}

@Composable
private fun ItemCarrinhoCard(
    item: ItemCarrinho,
    aoAumentar: () -> Unit,
    aoDiminuir: () -> Unit,
    aoRemover: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconeCategoria(item.produto.categoria)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.produto.nome,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${Moeda.formatar(item.produto.precoCentavos)} cada",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = aoRemover) {
                    Icon(Icons.Filled.Delete, contentDescription = "Remover ${item.produto.nome}")
                }
            }
            Row(
                modifier = Modifier
                    .padding(end = 12.dp)
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = Moeda.formatar(item.subtotalCentavos),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                SeletorQuantidade(
                    quantidade = item.quantidade,
                    aoDiminuir = aoDiminuir,
                    aoAumentar = aoAumentar,
                )
            }
        }
    }
}

@Composable
private fun FormularioPedido(
    form: FormPedido,
    aoAlterarCliente: (String) -> Unit,
    aoAlterarEntrega: (Boolean) -> Unit,
    aoAlterarCep: (String) -> Unit,
    aoAlterarLogradouro: (String) -> Unit,
    aoAlterarNumero: (String) -> Unit,
    aoAlterarBairro: (String) -> Unit,
    aoAlterarCidade: (String) -> Unit,
) {
    val foco = LocalFocusManager.current
    val proximo = KeyboardOptions(
        capitalization = KeyboardCapitalization.Words,
        imeAction = ImeAction.Next,
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Dados do pedido",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 8.dp),
        )

        OutlinedTextField(
            value = form.cliente,
            onValueChange = aoAlterarCliente,
            label = { Text("Nome do cliente") },
            isError = form.erroCliente != null,
            supportingText = form.erroCliente?.let { erro -> { Text(erro) } },
            singleLine = true,
            keyboardOptions = proximo.copy(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { foco.clearFocus() }),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !form.entrega,
                onClick = {
                    foco.clearFocus()
                    aoAlterarEntrega(false)
                },
                label = { Text("Retirar no balcão") },
            )
            FilterChip(
                selected = form.entrega,
                onClick = {
                    foco.clearFocus()
                    aoAlterarEntrega(true)
                },
                label = { Text("Entrega") },
            )
        }

        if (form.entrega) {
            OutlinedTextField(
                value = form.cep,
                onValueChange = aoAlterarCep,
                label = { Text("CEP") },
                placeholder = { Text("00000-000") },
                isError = form.erroCep != null,
                supportingText = (form.erroCep ?: form.avisoCep)?.let { texto -> { Text(texto) } },
                trailingIcon = {
                    if (form.buscandoCep) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                },
                visualTransformation = MascaraCep,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.logradouro,
                onValueChange = aoAlterarLogradouro,
                label = { Text("Rua") },
                isError = form.erroLogradouro != null,
                supportingText = form.erroLogradouro?.let { erro -> { Text(erro) } },
                singleLine = true,
                keyboardOptions = proximo,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = form.numero,
                    onValueChange = aoAlterarNumero,
                    label = { Text("Número") },
                    isError = form.erroNumero != null,
                    supportingText = form.erroNumero?.let { erro -> { Text(erro) } },
                    singleLine = true,
                    keyboardOptions = proximo,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = form.bairro,
                    onValueChange = aoAlterarBairro,
                    label = { Text("Bairro") },
                    singleLine = true,
                    keyboardOptions = proximo,
                    modifier = Modifier.weight(2f),
                )
            }
            OutlinedTextField(
                value = form.cidade,
                onValueChange = aoAlterarCidade,
                label = { Text("Cidade/UF") },
                singleLine = true,
                keyboardOptions = proximo.copy(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { foco.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Mostra o CEP como 00000-000, mas o valor guardado continua só com os números. */
private object MascaraCep : VisualTransformation {
    private val deslocamento = object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = if (offset > 5) offset + 1 else offset
        override fun transformedToOriginal(offset: Int) = if (offset > 5) offset - 1 else offset
    }

    override fun filter(text: AnnotatedString): TransformedText {
        val digitos = text.text
        val comHifen = if (digitos.length > 5) {
            digitos.substring(0, 5) + "-" + digitos.substring(5)
        } else {
            digitos
        }
        return TransformedText(AnnotatedString(comHifen), deslocamento)
    }
}
