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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.zamypedia.dados.Atualizacao
import br.com.zamypedia.dados.nuvem.PublicacaoNuvem
import coil.compose.AsyncImage
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val formatoData: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Uma atualização da própria pessoa, no Perfil. Se foi compartilhada, mostra curtidas e comentários. */
@Composable
fun ItemDoFeed(
    atualizacao: Atualizacao,
    nome: String,
    fotoPerfil: String?,
    aoTocar: () -> Unit,
    naNuvem: PublicacaoNuvem?,
    aoAbrirComentarios: () -> Unit,
) {
    CartaoDoFeed(
        nome = nome,
        data = atualizacao.data,
        acao = atualizacao.acao,
        nomePlanta = atualizacao.nomePlanta,
        fotoPerfil = { FotoPerfil(fotoPerfil, Modifier.size(44.dp), tamanhoEmoji = 20) },
        foto = atualizacao.fotoCaminho?.let(::File),
        aoTocarNoCartao = aoTocar,
        rodape = {
            if (naNuvem != null) {
                // A própria pessoa não se curte: aqui os números são só para ver
                TextButton(onClick = aoAbrirComentarios) {
                    Text("👥 ${contar(naNuvem.curtidas, "curtida")} · ${contar(naNuvem.comentarios, "comentário")}")
                }
            } else if (atualizacao.compartilhada) {
                Text(
                    "👥 Compartilhada com zamigos",
                    Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

/** "1 curtida", "2 curtidas". */
fun contar(quantidade: Int, palavra: String): String = "$quantidade $palavra" + if (quantidade == 1) "" else "s"

/**
 * O desenho de uma atualização, usado no Perfil e na Linha do tempo, como na imagem de referência:
 * foto e nome da pessoa com a data, a ação embaixo, um cartão com o nome da planta e a foto, e o rodapé.
 */
@Composable
fun CartaoDoFeed(
    nome: String,
    data: LocalDate,
    acao: String,
    nomePlanta: String,
    fotoPerfil: @Composable () -> Unit,
    foto: File?,
    aoTocarNaPessoa: (() -> Unit)? = null,
    aoTocarNoCartao: (() -> Unit)? = null,
    rodape: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Row(
            Modifier.clickable(enabled = aoTocarNaPessoa != null) { aoTocarNaPessoa?.invoke() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            fotoPerfil()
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
                        data.format(formatoData),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(acao)
            }
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth().clickable(enabled = aoTocarNoCartao != null) { aoTocarNoCartao?.invoke() }) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(nomePlanta, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (foto != null) {
                    Spacer(Modifier.size(12.dp))
                    AsyncImage(
                        model = foto,
                        contentDescription = "Foto de $nomePlanta",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(width = 80.dp, height = 104.dp).clip(RoundedCornerShape(10.dp)),
                    )
                }
            }
        }
        rodape()
        Spacer(Modifier.height(12.dp))
        HorizontalDivider()
    }
}
