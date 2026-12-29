// Arquivo: app/src/main/java/br/com/zamypedia/ui/comum/Escolhas.kt
package br.com.zamypedia.ui.comum

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Título pequeno de uma seção, com uma explicação opcional embaixo. */
@Composable
fun TituloSecao(titulo: String, dica: String? = null) {
    Text(titulo, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
    if (dica != null) {
        Text(dica, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Chave "Compartilhar com zamigos". Começa sempre desligada: a pessoa escolhe, item por item. */
@Composable
fun ChaveCompartilhar(ligada: Boolean, explicacao: String, aoMudar: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text("👥 Compartilhar com zamigos")
            Text(explicacao, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (ligada) {
                Text(
                    "Confira se a foto não mostra pessoas, endereço ou algo da casa que você não quer mostrar.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Switch(checked = ligada, onCheckedChange = aoMudar)
    }
}

/**
 * Lista em que só uma opção pode ficar marcada (por exemplo, Luz).
 * Tocar de novo na opção marcada desmarca, para a pessoa poder deixar o campo vazio.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EscolhaUnica(opcoes: List<String>, marcada: String?, aoMudar: (String?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opcoes.forEach { opcao ->
            val selecionada = opcao == marcada
            FilterChip(
                selected = selecionada,
                onClick = { aoMudar(if (selecionada) null else opcao) },
                label = { Text(opcao) },
            )
        }
    }
}

/**
 * Lista em que várias opções podem ficar marcadas (por exemplo, Solo).
 * [emLista] = true mostra uma opção por linha, com caixinha de marcar. É melhor para textos longos,
 * como os sintomas de doença, que não cabem num botão.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EscolhaMultipla(
    opcoes: List<String>,
    marcadas: Set<String>,
    aoMudar: (Set<String>) -> Unit,
    emLista: Boolean = false,
) {
    fun alternar(opcao: String) = aoMudar(if (opcao in marcadas) marcadas - opcao else marcadas + opcao)

    if (emLista) {
        Column {
            opcoes.forEach { opcao ->
                Row(
                    Modifier.fillMaxWidth().clickable { alternar(opcao) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = opcao in marcadas, onCheckedChange = { alternar(opcao) })
                    Text(opcao, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    } else {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opcoes.forEach { opcao ->
                FilterChip(selected = opcao in marcadas, onClick = { alternar(opcao) }, label = { Text(opcao) })
            }
        }
    }
}
