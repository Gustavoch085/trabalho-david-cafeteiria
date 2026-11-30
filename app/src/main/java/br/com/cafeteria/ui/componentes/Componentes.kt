package br.com.cafeteria.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.cafeteria.R
import br.com.cafeteria.domain.model.Categoria
import br.com.cafeteria.ui.theme.cor

@DrawableRes
fun Categoria.icone(): Int = when (this) {
    Categoria.CAFE -> R.drawable.ic_cafe
    Categoria.DOCE -> R.drawable.ic_doce
    Categoria.GELADO -> R.drawable.ic_gelado
    Categoria.SALGADO -> R.drawable.ic_salgado
}

@Composable
fun IconeCategoria(categoria: Categoria, modifier: Modifier = Modifier) {
    val cor = categoria.cor()
    Box(
        modifier = modifier
            .size(44.dp)
            .background(cor.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(categoria.icone()),
            contentDescription = null,
            tint = cor,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
fun SeletorQuantidade(
    quantidade: Int,
    aoDiminuir: () -> Unit,
    aoAumentar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(onClick = aoDiminuir, modifier = Modifier.size(36.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_menos),
                contentDescription = "Diminuir quantidade",
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = quantidade.toString(),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 36.dp),
        )
        FilledTonalIconButton(onClick = aoAumentar, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Aumentar quantidade",
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun Carregando(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun EstadoVazio(
    icone: Painter,
    titulo: String,
    descricao: String,
    modifier: Modifier = Modifier,
    acao: @Composable (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = icone,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(
            text = descricao,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (acao != null) {
            Spacer(Modifier.height(16.dp))
            acao()
        }
    }
}

@Composable
fun DialogoConfirmacao(
    titulo: String,
    mensagem: String,
    textoConfirmar: String,
    aoConfirmar: () -> Unit,
    aoCancelar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = aoCancelar,
        title = { Text(titulo) },
        text = { Text(mensagem) },
        confirmButton = {
            TextButton(onClick = aoConfirmar) {
                Text(textoConfirmar, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = aoCancelar) { Text("Cancelar") }
        },
    )
}
