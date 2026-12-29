// Arquivo: app/src/main/java/br/com/zamypedia/ui/zamigos/TelaZamigos.kt
package br.com.zamypedia.ui.zamigos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.zamypedia.dados.nuvem.Relacao

/** Encontrar zamigos pelo @, responder pedidos, e ver seguidores e seguindo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaZamigos(vm: ZamigosViewModel, aoVoltar: () -> Unit) {
    val relacoes by vm.relacoes.collectAsState()

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Zamigos") },
            navigationIcon = { TextButton(onClick = aoVoltar) { Text("Voltar") } },
        )
    }) { margens ->
        Column(Modifier.padding(margens).fillMaxSize()) {
            if (vm.carregando) LinearProgressIndicator(Modifier.fillMaxWidth())
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = vm.arroba,
                        onValueChange = { vm.arroba = it },
                        label = { Text("@ de quem você quer seguir") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Button(onClick = vm::pedir, enabled = !vm.carregando) { Text("Pedir") }
                }
                Text(
                    "Peça o @ exato à pessoa. Não existe lista pública de usuários.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                vm.mensagem?.let { Text(it, Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.primary) }

                val lista = relacoes ?: return@Column
                Grupo("Pedidos recebidos", lista.filter { it.meSegue && !it.aceito }) { r ->
                    TextButton(onClick = { vm.aceitar(r) }) { Text("Aceitar") }
                    TextButton(onClick = { vm.desfazer(r) }) { Text("Recusar") }
                }
                Grupo("Pedidos enviados", lista.filter { !it.meSegue && !it.aceito }) { r ->
                    TextButton(onClick = { vm.desfazer(r) }) { Text("Cancelar") }
                }
                Grupo("Seguindo", lista.filter { !it.meSegue && it.aceito }) { r ->
                    TextButton(onClick = { vm.desfazer(r) }) { Text("Deixar de seguir") }
                }
                Grupo("Seguidores", lista.filter { it.meSegue && it.aceito }) { r ->
                    TextButton(onClick = { vm.desfazer(r) }) { Text("Remover") }
                }
            }
        }
    }
}

@Composable
private fun Grupo(titulo: String, pessoas: List<Relacao>, botoes: @Composable (Relacao) -> Unit) {
    if (pessoas.isEmpty()) return
    Text("$titulo (${pessoas.size})", Modifier.padding(top = 20.dp), style = MaterialTheme.typography.titleMedium)
    pessoas.forEach { r ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(r.nome ?: "@${r.arroba}")
                if (r.nome != null) Text("@${r.arroba}", style = MaterialTheme.typography.bodySmall)
            }
            botoes(r)
        }
    }
}
