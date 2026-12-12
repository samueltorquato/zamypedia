// Arquivo: app/src/main/java/br/com/zamypedia/ui/perfil/TelaAlterarPerfil.kt
package br.com.zamypedia.ui.perfil

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.zamypedia.dados.local.PerfilLocal
import br.com.zamypedia.ui.comum.BotoesFoto
import br.com.zamypedia.ui.comum.lembrarAcoesFoto

/** Alterar perfil (aberta pelas Configurações): foto, nome e minibio. O @ não muda por aqui. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaAlterarPerfil(vm: AlterarPerfilViewModel, arroba: String, aoTerminar: () -> Unit) {
    val context = LocalContext.current
    val acoesFoto = lembrarAcoesFoto { uri -> vm.aoEscolherFoto(context, uri) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Alterar perfil") },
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
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                FotoPerfil(vm.fotoCaminho, Modifier.size(140.dp))
                if (vm.processandoFoto) CircularProgressIndicator()
            }
            Spacer(Modifier.height(8.dp))
            BotoesFoto(acoesFoto, temFoto = vm.fotoCaminho != null, aoRemover = vm::removerFoto, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = vm.nome,
                onValueChange = vm::aoMudarNome,
                label = { Text("Nome (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = vm.minibio,
                onValueChange = vm::aoMudarMinibio,
                label = { Text("Minibio (opcional)") },
                supportingText = { Text("${vm.minibio.length}/${PerfilLocal.MINIBIO_MAXIMO}") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))
            Text("@$arroba", style = MaterialTheme.typography.titleSmall)
            Text(
                "O @ ainda não pode ser trocado. Nome, minibio e foto ficam só neste celular por enquanto: " +
                    "ninguém mais vê até o perfil público chegar, e o app vai avisar antes de enviar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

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
