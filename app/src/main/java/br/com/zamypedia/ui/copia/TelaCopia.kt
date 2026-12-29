// Arquivo: app/src/main/java/br/com/zamypedia/ui/copia/TelaCopia.kt
package br.com.zamypedia.ui.copia

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.zamypedia.ZamypediaApp
import br.com.zamypedia.ui.zamigos.TelaNuvemViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class CopiaViewModel(private val app: ZamypediaApp, private val usuarioId: String) : TelaNuvemViewModel() {
    private val prefs = app.preferenciasCopia

    var ligada by mutableStateOf(prefs.ligada(usuarioId))
        private set
    var soWifi by mutableStateOf(prefs.soWifi(usuarioId))
        private set
    var progresso by mutableStateOf<Pair<Int, Int>?>(null)
        private set

    val pendentes = app.copia.observarPendentes(usuarioId)

    // Lidos de novo cada vez que a tela é redesenhada, porque o envio também acontece em segundo plano
    val ultima: Long get() = prefs.ultima(usuarioId)
    val erro: String? get() = prefs.erro(usuarioId)

    fun mudarWifi(valor: Boolean) {
        soWifi = valor
        prefs.definirSoWifi(usuarioId, valor)
        app.copia.agendar(recomecar = true)
    }

    fun ligar() {
        app.copia.ligar()
        ligada = true
    }

    fun desligar() = executar {
        app.copia.desligar()
        ligada = false
        mensagem = "Cópia desligada e apagada da nuvem. Seu jardim continua neste celular."
    }

    fun copiarAgora() = executar {
        // Confere antes se há algo na nuvem que falta aqui. Nesse caso, a pessoa precisa decidir primeiro.
        app.copia.situacaoInicial()
        if (!prefs.conferida(usuarioId)) {
            mensagem = "Há uma cópia na nuvem que não está neste celular. Toque em Restaurar da nuvem."
            return@executar
        }
        prefs.marcarAvisoMostrado(usuarioId)
        app.copia.enviarPendentes()
        mensagem = "Pronto. Tudo está copiado."
    }

    fun restaurar() = executar {
        try {
            mensagem = textoDoResultado(app.copia.restaurar { feitas, total -> progresso = feitas to total })
            app.copia.agendar()
        } finally {
            progresso = null
        }
    }
}

/** Configurações > Cópia de segurança. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaCopia(vm: CopiaViewModel, aoVoltar: () -> Unit) {
    val pendentes by remember(vm) { vm.pendentes }.collectAsState(initial = 0)
    var confirmarDesligar by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Cópia de segurança") },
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
            LinhaComChave("Copiar meu jardim para a nuvem", vm.ligada, !vm.carregando) { ligar ->
                if (ligar) vm.ligar() else confirmarDesligar = true
            }
            Text(TEXTO_O_QUE_VAI, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(TEXTO_QUEM_VE, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(Modifier.height(16.dp))
            if (vm.carregando) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                vm.progresso?.takeIf { it.second > 0 }?.let { (feitas, total) -> Text("Fotos: $feitas de $total") }
            }
            vm.mensagem?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

            if (vm.ligada) {
                Text("Última cópia completa: ${dataHora(vm.ultima)}", style = MaterialTheme.typography.titleMedium)
                Text(
                    when (pendentes) {
                        0 -> "Nenhuma planta ou registro à espera de envio."
                        1 -> "Falta enviar 1 item."
                        else -> "Faltam enviar $pendentes itens."
                    },
                )
                if (vm.mensagem == null) vm.erro?.let { Text("Última falha: $it", color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.height(8.dp))
                Button(onClick = vm::copiarAgora, enabled = !vm.carregando) { Text("Copiar agora") }

                Spacer(Modifier.height(16.dp))
                LinhaComChave("Copiar só pelo Wi-Fi", vm.soWifi, true, vm::mudarWifi)
                Text(
                    "Vale para a cópia automática. O botão Copiar agora usa a internet que estiver ligada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(24.dp))
                Text("Restaurar", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Traz da nuvem o que falta neste celular. Nada do que está aqui é apagado. " +
                        "Plantas e registros que você excluiu também saíram da cópia.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = vm::restaurar, enabled = !vm.carregando) { Text("Restaurar da nuvem") }
            }
        }
    }

    if (confirmarDesligar) {
        AlertDialog(
            onDismissRequest = { confirmarDesligar = false },
            title = { Text("Desligar e apagar a cópia?") },
            text = {
                Text(
                    "A cópia que está na nuvem será apagada. Seu jardim ficará só neste celular, " +
                        "e perder o aparelho ou desinstalar o app apagará tudo.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarDesligar = false
                    vm.desligar()
                }) { Text("Desligar e apagar") }
            },
            dismissButton = { TextButton(onClick = { confirmarDesligar = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun LinhaComChave(texto: String, valor: Boolean, habilitada: Boolean, aoMudar: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(texto, Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.titleMedium)
        Switch(checked = valor, onCheckedChange = aoMudar, enabled = habilitada)
    }
}

private fun dataHora(millis: Long): String =
    if (millis == 0L) "ainda não terminou"
    else DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm").format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
