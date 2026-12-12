// Arquivo: app/src/main/java/br/com/zamypedia/ui/comum/SeletorFoto.kt
package br.com.zamypedia.ui.comum

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import br.com.zamypedia.util.Fotos

/** As duas formas de escolher uma foto: tirar com a câmera ou pegar da galeria. */
class AcoesFoto(val abrirCamera: () -> Unit, val abrirGaleria: () -> Unit)

/**
 * Prepara a câmera e a galeria. [aoEscolher] recebe a foto escolhida, ainda sem comprimir.
 * Usado na planta, nos registros de cuidado e no perfil.
 */
@Composable
fun lembrarAcoesFoto(aoEscolher: (Uri) -> Unit): AcoesFoto {
    val context = LocalContext.current
    // Garante que a versão mais nova de aoEscolher seja chamada, mesmo depois de a tela mudar
    val aoEscolherAtual by rememberUpdatedState(aoEscolher)

    // Galeria: usa o seletor de fotos do Android, que não exige permissão de acesso aos arquivos
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) aoEscolherAtual(uri)
    }

    // Câmera: o app de câmera do celular grava a foto num arquivo temporário nosso
    var uriCamera by remember { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tirou ->
        val uri = uriCamera
        if (tirou && uri != null) aoEscolherAtual(uri)
    }

    return remember(galeria, camera) {
        AcoesFoto(
            abrirCamera = {
                val arquivo = Fotos.arquivoTemporarioDaCamera(context)
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.arquivos", arquivo)
                uriCamera = uri
                camera.launch(uri)
            },
            abrirGaleria = {
                galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        )
    }
}

/** Fileira de botões Câmera, Galeria e, se já houver foto, Remover. Quebra a linha se não couber. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotoesFoto(acoes: AcoesFoto, temFoto: Boolean, aoRemover: () -> Unit, modifier: Modifier = Modifier) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        OutlinedButton(onClick = acoes.abrirCamera) { Text("📷 Câmera") }
        OutlinedButton(onClick = acoes.abrirGaleria) { Text("🖼️ Galeria") }
        if (temFoto) TextButton(onClick = aoRemover) { Text("Remover") }
    }
}
