// Arquivo: app/src/main/java/br/com/zamypedia/ui/configuracoes/TelaPrivacidade.kt
package br.com.zamypedia.ui.configuracoes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.zamypedia.ZamypediaApp
import br.com.zamypedia.ui.zamigos.TelaNuvemViewModel

class PrivacidadeViewModel(private val app: ZamypediaApp, private val usuarioId: String) : TelaNuvemViewModel() {
    var participa by mutableStateOf(app.perfil.participa(usuarioId))
        private set

    fun deixarZamigos() = executar {
        app.zamigos.sairDosZamigos()
        participa = false
        mensagem = "Pronto. O que você tinha compartilhado foi apagado da nuvem."
    }

    fun apagarConta(aoTerminar: () -> Unit) = executar {
        // Primeiro a cópia, para as fotos dela não sobrarem na nuvem sem dono
        val tinhaCopia = app.preferenciasCopia.ligada(usuarioId)
        if (tinhaCopia) app.copia.desligar()
        try {
            app.zamigos.apagarConta()
        } catch (e: Exception) {
            // A conta continua, então a cópia volta a funcionar
            if (tinhaCopia) app.copia.ligar()
            throw e
        }
        app.preferenciasCopia.apagar(usuarioId)
        app.conta.sair()
        aoTerminar()
    }
}

/** Configurações > Privacidade: deixar os Zamigos ou apagar a conta. As duas opções precisam de internet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaPrivacidade(vm: PrivacidadeViewModel, aoVoltar: () -> Unit, aoApagarConta: () -> Unit) {
    var confirmarSaida by remember { mutableStateOf(false) }
    var confirmarConta by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Privacidade") },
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
            if (vm.carregando) LinearProgressIndicator(Modifier.fillMaxWidth())
            vm.mensagem?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

            if (vm.participa) {
                Text("Zamigos", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Apaga da nuvem seu perfil, o que você compartilhou, suas curtidas e comentários, e desfaz " +
                        "seguidores e seguindo. A conta e o jardim neste celular continuam.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = { confirmarSaida = true }, enabled = !vm.carregando) { Text("Deixar os Zamigos") }
                Spacer(Modifier.height(24.dp))
            }

            Text("Conta", style = MaterialTheme.typography.titleMedium)
            Text(
                "Apaga sua conta, tudo o que você compartilhou, a cópia de segurança e também o seu jardim neste celular. Não tem volta.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = { confirmarConta = true }, enabled = !vm.carregando) {
                Text("Apagar minha conta", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (confirmarSaida) {
        AlertDialog(
            onDismissRequest = { confirmarSaida = false },
            title = { Text("Deixar os Zamigos?") },
            text = { Text("O que você compartilhou será apagado da nuvem.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarSaida = false
                    vm.deixarZamigos()
                }) { Text("Deixar") }
            },
            dismissButton = { TextButton(onClick = { confirmarSaida = false }) { Text("Cancelar") } },
        )
    }

    if (confirmarConta) {
        // Pede para digitar a palavra, porque não dá para desfazer
        var palavra by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { confirmarConta = false },
            title = { Text("Apagar a conta e o jardim?") },
            text = {
                Column {
                    Text("Todas as suas plantas, registros e fotos serão apagados deste celular e da cópia de segurança. Para confirmar, digite APAGAR.")
                    OutlinedTextField(value = palavra, onValueChange = { palavra = it }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = palavra.trim().uppercase() == "APAGAR",
                    onClick = {
                        confirmarConta = false
                        vm.apagarConta(aoApagarConta)
                    },
                ) { Text("Apagar tudo") }
            },
            dismissButton = { TextButton(onClick = { confirmarConta = false }) { Text("Cancelar") } },
        )
    }
}
