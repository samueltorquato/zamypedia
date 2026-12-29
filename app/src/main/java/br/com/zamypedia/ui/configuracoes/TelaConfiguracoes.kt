// Arquivo: app/src/main/java/br/com/zamypedia/ui/configuracoes/TelaConfiguracoes.kt
package br.com.zamypedia.ui.configuracoes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Configurações: uma lista de seções. Tocar numa seção abre a tela dela. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaConfiguracoes(
    aoVoltar: () -> Unit,
    aoAlterarPerfil: () -> Unit,
    aoAbrirLembretes: () -> Unit,
    aoAbrirAvisos: () -> Unit,
    aoAbrirCopia: () -> Unit,
    aoAbrirPrivacidade: () -> Unit,
    aoSair: () -> Unit,
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Configurações") },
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
            OutlinedCard(Modifier.fillMaxWidth()) {
                Secao("Alterar perfil", "Foto, nome e minibio.", aoAlterarPerfil)
                HorizontalDivider()
                Secao("Lembretes", "Quais cuidados avisar e o horário do aviso diário.", aoAbrirLembretes)
                HorizontalDivider()
                Secao("Cópia de segurança", "Situação da cópia na nuvem e restauração.", aoAbrirCopia)
                HorizontalDivider()
                Secao("Avisos", "Atualizações sobre novos recursos.", aoAbrirAvisos)
                HorizontalDivider()
                Secao("Privacidade", "Deixar os Zamigos ou apagar a conta.", aoAbrirPrivacidade)
            }

            Spacer(Modifier.height(24.dp))
            Text("Conta", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = aoSair) { Text("Sair da conta") }
        }
    }
}

/** Uma linha da lista: título, explicação curta e uma seta. */
@Composable
private fun Secao(titulo: String, explicacao: String, aoTocar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = aoTocar).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(explicacao, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
