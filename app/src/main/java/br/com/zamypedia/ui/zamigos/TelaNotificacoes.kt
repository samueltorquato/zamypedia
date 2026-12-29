// Arquivo: app/src/main/java/br/com/zamypedia/ui/zamigos/TelaNotificacoes.kt
package br.com.zamypedia.ui.zamigos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.zamypedia.dados.nuvem.Notificacao
import br.com.zamypedia.dados.nuvem.millisDe
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val formatoDataHora: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")

/** Data e hora do banco no fuso do celular. */
fun dataHoraLocal(doBanco: String): String =
    Instant.ofEpochMilli(millisDe(doBanco)).atZone(ZoneId.systemDefault()).format(formatoDataHora)

/** Notificações: pedidos, curtidas, comentários, plantas novas e perfis atualizados. Só dentro do app. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaNotificacoes(vm: NotificacoesViewModel, aoVoltar: () -> Unit, aoAbrirComentarios: (String) -> Unit) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Notificações") },
            navigationIcon = { TextButton(onClick = aoVoltar) { Text("Voltar") } },
        )
    }) { margens ->
        Column(Modifier.padding(margens).fillMaxSize()) {
            if (vm.carregando) LinearProgressIndicator(Modifier.fillMaxWidth())
            vm.mensagem?.let { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
            if (vm.carregou && vm.lista.isEmpty()) Text("Nenhuma notificação.", Modifier.padding(16.dp))
            LazyColumn {
                items(vm.lista) { n ->
                    LinhaDeNotificacao(n, vm, aoAbrirComentarios)
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun LinhaDeNotificacao(n: Notificacao, vm: NotificacoesViewModel, aoAbrirComentarios: (String) -> Unit) {
    val quem = n.nome ?: "@${n.arroba}"
    val (emoji, texto) = when (n.tipo) {
        "PEDIDO" -> "👋" to "$quem (@${n.arroba}) quer seguir você"
        "ACEITOU" -> "🤝" to "$quem aceitou seu pedido"
        "CURTIU" -> "❤️" to "$quem curtiu sua atualização de ${n.detalhe}"
        "COMENTOU" -> "💬" to "$quem comentou: ${n.detalhe}"
        "PLANTA_NOVA" -> "🌿" to "$quem adicionou ${n.detalhe} ao jardim"
        "PERFIL" -> "👤" to "$quem atualizou o perfil"
        else -> return // tipo de uma versão mais nova
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = n.publicacaoId != null) { n.publicacaoId?.let(aoAbrirComentarios) }
            .padding(16.dp),
    ) {
        Text(emoji, Modifier.padding(end = 12.dp), fontSize = 22.sp)
        Column(Modifier.weight(1f)) {
            Text(texto)
            Text(
                dataHoraLocal(n.criadoEm),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (n.tipo == "PEDIDO") {
                Row {
                    Button(onClick = { vm.aceitar(n.pessoaId) }, enabled = !vm.carregando) { Text("Aceitar") }
                    TextButton(onClick = { vm.recusar(n.pessoaId) }, enabled = !vm.carregando) { Text("Recusar") }
                }
            }
        }
    }
}
