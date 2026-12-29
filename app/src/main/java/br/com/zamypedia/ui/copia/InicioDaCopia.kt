// Arquivo: app/src/main/java/br/com/zamypedia/ui/copia/InicioDaCopia.kt
package br.com.zamypedia.ui.copia

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.zamypedia.ZamypediaApp
import br.com.zamypedia.dados.nuvem.ResultadoRestauracao
import br.com.zamypedia.dados.nuvem.SituacaoInicial
import br.com.zamypedia.ui.zamigos.TelaNuvemViewModel
import br.com.zamypedia.ui.zamigos.tentar

/** "1 planta e 3 registros" */
fun contagem(plantas: Int, registros: Int): String {
    val p = if (plantas == 1) "1 planta" else "$plantas plantas"
    val r = if (registros == 1) "1 registro" else "$registros registros"
    return "$p e $r"
}

fun textoDoResultado(r: ResultadoRestauracao): String = when {
    r.plantas == 0 && r.registros == 0 -> "Este celular já tem tudo o que está na cópia."
    r.fotosPerdidas > 0 -> "Restaurados: ${contagem(r.plantas, r.registros)}. Fotos que não estavam mais na nuvem: ${r.fotosPerdidas}."
    else -> "Restaurados: ${contagem(r.plantas, r.registros)}."
}

/** Decide, ao abrir o Meu Jardim, se explica a cópia ou se oferece a restauração. */
class InicioDaCopiaViewModel(private val app: ZamypediaApp, private val usuarioId: String) : TelaNuvemViewModel() {
    var situacao by mutableStateOf<SituacaoInicial>(SituacaoInicial.Nada)
        private set
    /** Fotos baixadas e o total, durante a restauração. */
    var progresso by mutableStateOf<Pair<Int, Int>?>(null)
        private set
    var resultado by mutableStateOf<String?>(null)
        private set

    fun conferir() {
        if (situacao != SituacaoInicial.Nada || resultado != null) return
        executar {
            // Sem internet, tenta de novo na próxima vez. A falha fica anotada na tela da cópia.
            tentar { situacao = app.copia.situacaoInicial() }
            if (situacao == SituacaoInicial.Explicar) {
                // A cópia já está ligada: mostrar o aviso é o que libera o primeiro envio
                app.preferenciasCopia.marcarAvisoMostrado(usuarioId)
                app.copia.agendar()
            }
        }
    }

    fun entendi() {
        situacao = SituacaoInicial.Nada
    }

    fun restaurar() = executar {
        try {
            val r = app.copia.restaurar { feitas, total -> progresso = feitas to total }
            situacao = SituacaoInicial.Nada
            resultado = textoDoResultado(r)
            app.copia.agendar()
        } finally {
            progresso = null
        }
    }

    fun agoraNao() {
        app.copia.deixarParaDepois()
        situacao = SituacaoInicial.Nada
    }

    fun fecharResultado() {
        resultado = null
    }
}

/** As janelas da cópia de segurança que aparecem sobre o Meu Jardim. */
@Composable
fun InicioDaCopia(vm: InicioDaCopiaViewModel, aoAbrirCopia: () -> Unit) {
    LaunchedEffect(Unit) { vm.conferir() }

    when (val situacao = vm.situacao) {
        SituacaoInicial.Nada -> Unit

        SituacaoInicial.Explicar -> AlertDialog(
            onDismissRequest = vm::entendi,
            title = { Text("Seu jardim agora tem cópia de segurança") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(TEXTO_O_QUE_VAI)
                    Spacer(Modifier.height(8.dp))
                    Text(TEXTO_QUEM_VE)
                    Spacer(Modifier.height(8.dp))
                    Text("A cópia usa a internet do celular. Em Opções dá para usar só o Wi-Fi ou desligar.")
                }
            },
            confirmButton = { TextButton(onClick = vm::entendi) { Text("Entendi") } },
            dismissButton = {
                TextButton(onClick = {
                    vm.entendi()
                    aoAbrirCopia()
                }) { Text("Opções") }
            },
        )

        is SituacaoInicial.Restaurar -> AlertDialog(
            // Só fecha com uma escolha, para ninguém perder a cópia de vista sem querer
            onDismissRequest = {},
            title = { Text("Encontramos sua cópia de segurança") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("Ela tem ${contagem(situacao.plantas, situacao.registros)} que não estão neste celular.")
                    Spacer(Modifier.height(8.dp))
                    Text("Restaurar junta a cópia com o que já está aqui. Se escolher \"Agora não\", ela continua guardada e você pode restaurar em Configurações > Cópia de segurança.")
                    if (vm.carregando) {
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        vm.progresso?.takeIf { it.second > 0 }?.let { (feitas, total) -> Text("Fotos: $feitas de $total") }
                    }
                    vm.mensagem?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = { TextButton(onClick = vm::restaurar, enabled = !vm.carregando) { Text("Restaurar") } },
            dismissButton = { TextButton(onClick = vm::agoraNao, enabled = !vm.carregando) { Text("Agora não") } },
        )
    }

    vm.resultado?.let { texto ->
        AlertDialog(
            onDismissRequest = vm::fecharResultado,
            title = { Text("Cópia restaurada") },
            text = { Text(texto) },
            confirmButton = { TextButton(onClick = vm::fecharResultado) { Text("Ver meu jardim") } },
        )
    }
}

const val TEXTO_O_QUE_VAI =
    "Plantas, registros, fotos, anotações, perfil e lembretes são guardados na nuvem. " +
        "Se você trocar ou perder o celular, basta entrar na sua conta para recuperar tudo."
const val TEXTO_QUEM_VE =
    "Seus zamigos não veem a cópia. Quem administra o Zamiopédia consegue acessar os dados pelo painel do servidor."
