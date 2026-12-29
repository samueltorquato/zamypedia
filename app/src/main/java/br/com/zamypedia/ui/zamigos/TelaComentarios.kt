// Arquivo: app/src/main/java/br/com/zamypedia/ui/zamigos/TelaComentarios.kt
package br.com.zamypedia.ui.zamigos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Comentários de uma publicação. Quem comentou e o dono da publicação podem apagar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaComentarios(vm: ComentariosViewModel, aoVoltar: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Comentários") },
            navigationIcon = { TextButton(onClick = aoVoltar) { Text("Voltar") } },
        )
    }) { margens ->
        Column(Modifier.padding(margens).fillMaxSize().imePadding()) {
            if (vm.carregando) LinearProgressIndicator(Modifier.fillMaxWidth())
            vm.mensagem?.let { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
            if (vm.carregou && vm.lista.isEmpty()) Text("Nenhum comentário ainda.", Modifier.padding(16.dp))

            LazyColumn(Modifier.weight(1f)) {
                items(vm.lista, key = { it.id }) { c ->
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, bottom = 8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(c.autorNome ?: "@${c.autorArroba}", fontWeight = FontWeight.Bold)
                            Text(c.texto)
                            Text(
                                dataHoraLocal(c.criadoEm),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (c.possoApagar) TextButton(onClick = { vm.apagar(c.id) }) { Text("Apagar") }
                    }
                    HorizontalDivider()
                }
            }

            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = vm.texto,
                    onValueChange = vm::aoMudarTexto,
                    label = { Text("Escreva um comentário") },
                    maxLines = 4,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Button(onClick = vm::enviar, enabled = !vm.carregando && vm.texto.isNotBlank()) { Text("Enviar") }
            }
        }
    }
}
