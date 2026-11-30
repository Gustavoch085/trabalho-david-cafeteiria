package br.com.cafeteria.ui.produto

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.cafeteria.domain.model.Categoria
import br.com.cafeteria.ui.AppViewModelProvider

@Composable
fun NovoProdutoScreen(
    aoSalvar: (String) -> Unit,
    aoMostrarMensagem: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NovoProdutoViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val form = viewModel.form
    val foco = LocalFocusManager.current
    val salvo by rememberUpdatedState(aoSalvar)
    val mostrarMensagem by rememberUpdatedState(aoMostrarMensagem)

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is EventoProduto.Salvo -> salvo(evento.nome)
                is EventoProduto.Falha -> mostrarMensagem(evento.mensagem)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = form.nome,
            onValueChange = viewModel::alterarNome,
            label = { Text("Nome do produto") },
            isError = form.erroNome != null,
            supportingText = form.erroNome?.let { erro -> { Text(erro) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.descricao,
            onValueChange = viewModel::alterarDescricao,
            label = { Text("Descrição (opcional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.preco,
            onValueChange = viewModel::alterarPreco,
            label = { Text("Preço") },
            prefix = { Text("R$ ") },
            placeholder = { Text("0,00") },
            isError = form.erroPreco != null,
            supportingText = form.erroPreco?.let { erro -> { Text(erro) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { foco.clearFocus() }),
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Categoria", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Categoria.entries.forEach { categoria ->
                FilterChip(
                    selected = form.categoria == categoria,
                    onClick = { viewModel.alterarCategoria(categoria) },
                    label = { Text(categoria.rotulo) },
                )
            }
        }

        Button(
            onClick = {
                foco.clearFocus()
                viewModel.salvar()
            },
            enabled = !form.salvando,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .height(52.dp),
        ) {
            if (form.salvando) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("Salvar produto")
            }
        }
    }
}
