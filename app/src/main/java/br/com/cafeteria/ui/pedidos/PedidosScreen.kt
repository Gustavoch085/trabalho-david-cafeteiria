package br.com.cafeteria.ui.pedidos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.cafeteria.domain.model.Pedido
import br.com.cafeteria.domain.model.ResumoVendas
import br.com.cafeteria.ui.AppViewModelProvider
import br.com.cafeteria.ui.componentes.Carregando
import br.com.cafeteria.ui.componentes.DialogoConfirmacao
import br.com.cafeteria.ui.componentes.EstadoVazio
import br.com.cafeteria.util.Moeda
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// DateTimeFormatter é imutável e thread-safe: uma instância só para o app todo.
private val FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")

@Composable
fun PedidosScreen(
    aoMostrarMensagem: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PedidosViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    var pedidoParaExcluir by remember { mutableStateOf<Pedido?>(null) }

    when {
        estado.carregando -> Carregando(modifier)

        estado.pedidos.isEmpty() -> EstadoVazio(
            icone = rememberVectorPainter(Icons.AutoMirrored.Filled.List),
            titulo = "Nenhum pedido registrado",
            descricao = "Os pedidos finalizados no carrinho aparecem aqui.",
            modifier = modifier,
        )

        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "resumo") { ResumoCard(estado.resumo) }
            items(items = estado.pedidos, key = { it.id }) { pedido ->
                PedidoCard(pedido = pedido, aoExcluir = { pedidoParaExcluir = pedido })
            }
        }
    }

    pedidoParaExcluir?.let { pedido ->
        DialogoConfirmacao(
            titulo = "Excluir pedido #${pedido.id}?",
            mensagem = "O pedido de ${pedido.cliente} será apagado do histórico.",
            textoConfirmar = "Excluir",
            aoConfirmar = {
                viewModel.excluir(pedido)
                pedidoParaExcluir = null
                aoMostrarMensagem("Pedido #${pedido.id} excluído")
            },
            aoCancelar = { pedidoParaExcluir = null },
        )
    }
}

@Composable
private fun ResumoCard(resumo: ResumoVendas) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Pedidos", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = resumo.quantidadePedidos.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Total vendido", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = Moeda.formatar(resumo.totalCentavos),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun PedidoCard(pedido: Pedido, aoExcluir: () -> Unit, modifier: Modifier = Modifier) {
    val data = remember(pedido.criadoEm) {
        FORMATO_DATA.format(Instant.ofEpochMilli(pedido.criadoEm).atZone(ZoneId.systemDefault()))
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)) {
            Row(modifier = Modifier.padding(end = 16.dp)) {
                Text(
                    text = "Pedido #${pedido.id}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = data,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = pedido.cliente,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(end = 16.dp),
            )
            Text(
                text = pedido.endereco?.let { "Entrega: $it" } ?: "Retirada no balcão",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 16.dp, bottom = 8.dp),
            )

            pedido.itens.forEach { item ->
                Row(modifier = Modifier.padding(end = 16.dp)) {
                    Text(
                        text = "${item.quantidade}x ${item.nomeProduto}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = Moeda.formatar(item.subtotalCentavos),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(top = 8.dp, end = 16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Total  ${Moeda.formatar(pedido.totalCentavos)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = aoExcluir) {
                    Icon(Icons.Filled.Delete, contentDescription = "Excluir pedido #${pedido.id}")
                }
            }
        }
    }
}
