// Arquivo: app/src/main/java/br/com/zamypedia/ui/perfil/FeedPerfil.kt
package br.com.zamypedia.ui.perfil

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.zamypedia.dados.Atualizacao
import coil.compose.AsyncImage
import java.io.File
import java.time.format.DateTimeFormatter

private val formatoData: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/**
 * Uma atualização do feed, no desenho da imagem de referência: foto e nome da pessoa com a data,
 * a ação embaixo, e um cartão com o nome da planta e a foto. Tocar no cartão abre a planta.
 */
@Composable
fun ItemDoFeed(atualizacao: Atualizacao, nome: String, fotoPerfil: String?, aoTocar: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FotoPerfil(fotoPerfil, Modifier.size(44.dp), tamanhoEmoji = 20)
            Spacer(Modifier.size(10.dp))
            Column(Modifier.weight(1f)) {
                Row {
                    Text(
                        nome,
                        Modifier.weight(1f),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        atualizacao.data.format(formatoData),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(atualizacao.acao)
            }
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth().clickable(onClick = aoTocar)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(atualizacao.nomePlanta, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                atualizacao.fotoCaminho?.let { caminho ->
                    Spacer(Modifier.size(12.dp))
                    AsyncImage(
                        model = File(caminho),
                        contentDescription = "Foto de ${atualizacao.nomePlanta}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(width = 80.dp, height = 104.dp).clip(RoundedCornerShape(10.dp)),
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider()
    }
}
