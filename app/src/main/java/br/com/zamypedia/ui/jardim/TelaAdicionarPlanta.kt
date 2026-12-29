// Arquivo: app/src/main/java/br/com/zamypedia/ui/jardim/TelaAdicionarPlanta.kt
package br.com.zamypedia.ui.jardim

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.zamypedia.dados.local.Vinculo
import br.com.zamypedia.ui.comum.BotoesFoto
import br.com.zamypedia.ui.comum.ChaveCompartilhar
import br.com.zamypedia.ui.comum.lembrarAcoesFoto

/** Tela 4: Adicionar (ou editar) planta: nomes, vínculo e uma foto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaAdicionarPlanta(vm: EdicaoPlantaViewModel, aoTerminar: () -> Unit) {
    val context = LocalContext.current

    // Câmera e galeria (ver ui/comum/SeletorFoto.kt)
    val acoesFoto = lembrarAcoesFoto { uri -> vm.aoEscolherFoto(context, uri) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (vm.editando) "Editar planta" else "Adicionar planta") },
            navigationIcon = { TextButton(onClick = aoTerminar) { Text("Cancelar") } },
        )
    }) { margens ->
        Column(
            Modifier
                .padding(margens)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            // Foto
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                FotoOuEmoji(vm.fotoCaminho, Modifier.size(160.dp), tamanhoEmoji = 64)
                if (vm.processandoFoto) CircularProgressIndicator()
            }
            Spacer(Modifier.height(8.dp))
            BotoesFoto(acoesFoto, temFoto = vm.fotoCaminho != null, aoRemover = vm::removerFoto, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = vm.nomePopular,
                onValueChange = { vm.nomePopular = it },
                label = { Text("Nome popular *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = vm.nomeCientifico,
                onValueChange = { vm.nomeCientifico = it },
                label = { Text("Nome científico (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(16.dp))
            Text("Vínculo com a planta", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Vinculo.entries.forEach { v ->
                    FilterChip(
                        selected = vm.vinculo == v,
                        onClick = { vm.vinculo = v },
                        label = { Text(v.rotulo, color = Color(v.corHex)) },
                    )
                }
            }

            if (vm.podeCompartilhar) {
                Spacer(Modifier.height(12.dp))
                ChaveCompartilhar(vm.compartilhado, "Seus zamigos veem o nome popular, a foto e o dia em que você adicionou.") {
                    vm.compartilhado = it
                }
            }

            vm.mensagem?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { vm.salvar(aoTerminar) },
                enabled = !vm.processandoFoto,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Salvar") }
        }
    }
}
