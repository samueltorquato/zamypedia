// Arquivo: app/src/main/java/br/com/zamypedia/ui/perfil/TelaPerfil.kt
package br.com.zamypedia.ui.perfil

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.zamypedia.dados.Atualizacao
import br.com.zamypedia.dados.local.DadosPerfil
import br.com.zamypedia.dados.local.PlantaJardim
import br.com.zamypedia.dados.local.Vinculo
import br.com.zamypedia.dados.nuvem.PublicacaoNuvem
import br.com.zamypedia.dados.nuvem.Relacao
import coil.compose.AsyncImage
import java.io.File

/**
 * Aba Perfil: foto no meio, nome e @, minibio e o plantômetro
 * (quantas plantas a pessoa tem, já teve e quer ter, contadas no Meu Jardim).
 * Embaixo, o feed com as atualizações da própria pessoa (ver FeedPerfil.kt).
 */
@Composable
fun TelaPerfil(
    dados: DadosPerfil,
    arroba: String,
    plantas: List<PlantaJardim>,
    feed: List<Atualizacao>,
    // Zamigos: null em [relacoes] quando a pessoa participa, mas ainda não deu para carregar
    participa: Boolean,
    relacoes: List<Relacao>?,
    minhasNaNuvem: Map<String, PublicacaoNuvem>,
    aoAbrirZamigos: () -> Unit,
    aoAbrirComentarios: (String) -> Unit,
    aoAbrirConfiguracoes: () -> Unit,
    aoAbrirPlanta: (String) -> Unit,
) {
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        // LazyColumn desenha só o que está na tela, então o feed pode crescer sem deixar o app lento
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp)) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(24.dp))
                    FotoPerfil(dados.fotoCaminho, Modifier.size(120.dp))
                    Spacer(Modifier.height(12.dp))
                    if (dados.nome.isNotBlank()) Text(dados.nome, style = MaterialTheme.typography.titleLarge)
                    Text("@$arroba", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (dados.minibio.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(dados.minibio, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(20.dp))
                    Plantometro(plantas)
                    if (participa) {
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            val seguidores = relacoes?.count { it.meSegue && it.aceito }
                            val seguindo = relacoes?.count { !it.meSegue && it.aceito }
                            TextButton(onClick = aoAbrirZamigos) { Text("${seguidores ?: "–"} ${if (seguidores == 1) "seguidor" else "seguidores"}") }
                            TextButton(onClick = aoAbrirZamigos) { Text("${seguindo ?: "–"} seguindo") }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
            item { Text("Minhas atualizações", style = MaterialTheme.typography.titleMedium) }
            if (feed.isEmpty()) {
                item {
                    Text(
                        "Quando você adicionar uma planta ou registrar um cuidado, aparece aqui.",
                        Modifier.padding(top = 8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(feed, key = { it.id }) { atualizacao ->
                ItemDoFeed(
                    atualizacao,
                    nome = dados.nome.ifBlank { "@$arroba" },
                    fotoPerfil = dados.fotoCaminho,
                    aoTocar = { aoAbrirPlanta(atualizacao.plantaId) },
                    // Só o que foi compartilhado e já chegou à nuvem tem curtidas e comentários
                    naNuvem = minhasNaNuvem[atualizacao.idNuvem],
                    aoAbrirComentarios = { aoAbrirComentarios(atualizacao.idNuvem) },
                )
            }
        }
        // Engrenagem no canto superior direito, como no documento de requisitos
        TextButton(onClick = aoAbrirConfiguracoes, modifier = Modifier.align(Alignment.TopEnd)) {
            Text("⚙️", fontSize = 24.sp)
        }
    }
}

/** Plantômetro: três contadores, um para cada vínculo, com a cor da tag. */
@Composable
private fun Plantometro(plantas: List<PlantaJardim>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🌿 Plantômetro", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Vinculo.entries.forEach { v ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            plantas.count { it.vinculoEnum == v }.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(v.corHex),
                        )
                        Text(v.rotulo, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

/** Foto redonda do perfil, ou uma zamioculca quando não há foto. */
@Composable
fun FotoPerfil(caminho: String?, modifier: Modifier = Modifier, tamanhoEmoji: Int = 48) {
    if (caminho != null) {
        AsyncImage(
            model = File(caminho),
            contentDescription = "Foto do perfil",
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(CircleShape),
        )
    } else {
        Box(
            modifier.clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) { Text("🪴", fontSize = tamanhoEmoji.sp) }
    }
}
