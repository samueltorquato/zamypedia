// Arquivo: app/src/main/java/br/com/zamypedia/ui/guia/TelaGuia.kt
package br.com.zamypedia.ui.guia

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.zamypedia.dados.GuiaProblemas
import br.com.zamypedia.dados.ItemGuia

/** Guia de problemas: busca e lista de sintomas. Tocar num sintoma abre as causas e o que fazer. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaGuia(aoVoltar: () -> Unit) {
    var busca by rememberSaveable { mutableStateOf("") }
    val itens = remember(busca) { GuiaProblemas.buscar(busca) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Guia de problemas") },
            navigationIcon = { TextButton(onClick = aoVoltar) { Text("Voltar") } },
        )
    }) { margens ->
        LazyColumn(Modifier.padding(margens).fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
            item {
                Text(GuiaProblemas.AVISO, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = busca,
                    onValueChange = { busca = it },
                    label = { Text("Buscar, por exemplo: amareladas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                )
            }
            if (itens.isEmpty()) item { Text("Nada encontrado. Tente outra palavra.") }
            items(itens, key = { it.sintoma }) { CartaoDoGuia(it) }
        }
    }
}

@Composable
private fun CartaoDoGuia(item: ItemGuia) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().padding(bottom = 10.dp).clickable { aberto = !aberto }) {
        Column(Modifier.padding(16.dp)) {
            Row {
                Text(item.sintoma, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(if (aberto) "▴" else "▾")
            }
            if (aberto) ExplicacaoDoGuia(item)
        }
    }
}

/** Causas, o que fazer e fontes de um sintoma. Também usada na janela "Identifiquei uma doença". */
@Composable
fun ExplicacaoDoGuia(item: ItemGuia) {
    Column {
        Text("Causas prováveis", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall)
        item.causas.forEach { Text("• $it") }
        Text("O que fazer", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall)
        item.oQueFazer.forEach { Text("• $it") }
        Text(
            "Fontes: " + item.fontes.joinToString(". ") { it.referencia } + ".",
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
