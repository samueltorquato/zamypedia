// Arquivo: app/src/main/java/br/com/zamypedia/ui/configuracoes/TelaAvisos.kt
package br.com.zamypedia.ui.configuracoes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.zamypedia.dados.Novidades

/** Configurações > Avisos: o que chegou de novo em cada versão do app. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaAvisos(aoVoltar: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Avisos") },
            navigationIcon = { TextButton(onClick = aoVoltar) { Text("Voltar") } },
        )
    }) { margens ->
        Column(
            Modifier
                .padding(margens)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Novidades.LISTA.forEach { novidade ->
                Card(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Versão ${novidade.versao}", style = MaterialTheme.typography.titleMedium)
                        novidade.itens.forEach { Text("• $it", Modifier.padding(top = 6.dp)) }
                    }
                }
            }
        }
    }
}
