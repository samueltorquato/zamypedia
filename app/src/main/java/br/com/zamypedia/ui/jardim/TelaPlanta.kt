// Arquivo: app/src/main/java/br/com/zamypedia/ui/jardim/TelaPlanta.kt
package br.com.zamypedia.ui.jardim

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import br.com.zamypedia.dados.Opcoes
import br.com.zamypedia.dados.local.PlantaJardim
import br.com.zamypedia.lembretes.CalculoLembretes
import br.com.zamypedia.lembretes.Previsao
import br.com.zamypedia.ui.comum.EscolhaMultipla
import br.com.zamypedia.ui.comum.EscolhaUnica
import br.com.zamypedia.ui.comum.SeletorDataParcial
import br.com.zamypedia.ui.comum.TituloSecao
import br.com.zamypedia.ui.comum.formatarDataParcial
import java.time.LocalDate

/**
 * Tela 5: ficha da planta. Cabeçalho, próximos cuidados e três abas:
 * Informações, História e Cuidados (esta última em AbaCuidados.kt).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaPlanta(
    vm: FichaViewModel,
    aoVoltar: () -> Unit,
    aoEditar: (String) -> Unit,
    aoAbrirGuia: () -> Unit,
) {
    val planta by vm.planta.collectAsState()
    val registros by vm.registros.collectAsState()
    val previsoes by vm.previsoes.collectAsState()
    var aba by rememberSaveable { mutableIntStateOf(0) }
    var confirmarExclusao by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(planta?.nomePopular ?: "") },
            navigationIcon = { TextButton(onClick = aoVoltar) { Text("Voltar") } },
        )
    }) { margens ->
        val p = planta ?: return@Scaffold
        Column(
            Modifier
                .padding(margens)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Cabecalho(p, aoEditar = { aoEditar(p.id) }, aoExcluir = { confirmarExclusao = true })
            // Planta que morreu não precisa mais de cuidados
            if (p.recebeLembrete) ProximosCuidados(previsoes)

            TabRow(selectedTabIndex = aba) {
                listOf("Informações", "História", "Cuidados").forEachIndexed { i, titulo ->
                    Tab(selected = aba == i, onClick = { aba = i }, text = { Text(titulo) })
                }
            }
            Column(Modifier.padding(16.dp)) {
                when (aba) {
                    0 -> AbaInformacoes(p, vm)
                    1 -> AbaHistoria(p, vm)
                    else -> AbaCuidados(p, registros, vm, aoAbrirGuia)
                }
            }
        }
    }

    if (confirmarExclusao) {
        AlertDialog(
            onDismissRequest = { confirmarExclusao = false },
            title = { Text("Excluir planta?") },
            text = { Text("A planta, as fotos e os registros dela serão removidos do seu jardim.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarExclusao = false
                    vm.excluirPlanta(aoTerminar = aoVoltar)
                }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { confirmarExclusao = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Cabecalho(p: PlantaJardim, aoEditar: () -> Unit, aoExcluir: () -> Unit) {
    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        FotoOuEmoji(p.fotoCaminho, Modifier.size(110.dp), tamanhoEmoji = 48)
        Spacer(Modifier.size(16.dp))
        Column {
            Text(p.nomePopular, style = MaterialTheme.typography.titleLarge)
            p.nomeCientifico?.let { Text(it, fontStyle = FontStyle.Italic) }
            Spacer(Modifier.height(6.dp))
            // Tag colorida do vínculo
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(p.vinculoEnum.corHex))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) { Text(p.vinculoEnum.rotulo, color = Color.White) }
            Row {
                TextButton(onClick = aoEditar) { Text("Editar") }
                TextButton(onClick = aoExcluir) { Text("Excluir") }
            }
        }
    }
}

/** Caixa "Próximos cuidados", calculada a partir dos registros. */
@Composable
private fun ProximosCuidados(previsoes: List<Previsao>) {
    val hoje = LocalDate.now()
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text("Próximos cuidados", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            if (previsoes.isEmpty()) {
                Text(
                    "Ainda sem previsão. Registre o mesmo cuidado duas vezes na aba Cuidados e o app aprende o ritmo da planta.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                previsoes.forEach { prev ->
                    val dias = prev.diasAte(hoje)
                    Text(
                        "${prev.tipo.emoji} ${prev.tipo.aFazer}: ${CalculoLembretes.descreverPrazo(dias)} " +
                            "(a cada ${prev.intervaloDias} ${if (prev.intervaloDias == 1) "dia" else "dias"})",
                        color = if (dias < 0) MaterialTheme.colorScheme.error else Color.Unspecified,
                    )
                }
            }
        }
    }
}

/**
 * Aba Informações: taxonomia em campos separados e listas de opções (luz, vaso, drenagem, solo, cobertura).
 * Nesta fase, sem ficha oficial, quem preenche é a própria pessoa.
 */
@Composable
private fun AbaInformacoes(p: PlantaJardim, vm: FichaViewModel) {
    val salvo = InformacoesPlanta.de(p)
    // Começa com o que está salvo. Só recomeça se abrir outra planta.
    var info by remember(p.id) { mutableStateOf(salvo) }
    val mudou = info != salvo

    TituloSecao("Hierarquia taxonômica", "Preencha só o que souber.")
    // Dois campos por linha: Reino e Divisão/Filo, Classe e Ordem, e assim por diante
    Opcoes.TAXONOMIA.indices.chunked(2).forEach { par ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            par.forEach { i ->
                OutlinedTextField(
                    value = info.taxonomia[i],
                    onValueChange = { texto ->
                        info = info.copy(taxonomia = info.taxonomia.toMutableList().also { it[i] = texto })
                    },
                    label = { Text(Opcoes.TAXONOMIA[i]) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).padding(bottom = 6.dp),
                )
            }
        }
    }

    TituloSecao("Luz", "Marque uma.")
    EscolhaUnica(Opcoes.LUZ, info.luz) { info = info.copy(luz = it) }

    TituloSecao("Tipo de vaso", "Marque um. Ao registrar \"Troquei de vaso\", este campo é atualizado.")
    EscolhaUnica(Opcoes.VASOS, info.tipoVaso) { info = info.copy(tipoVaso = it) }

    TituloSecao("Solo", "Marque um ou mais.")
    EscolhaMultipla(Opcoes.SOLO, info.solo, { info = info.copy(solo = it) })

    TituloSecao("Camada de drenagem", "Marque uma.")
    EscolhaUnica(Opcoes.DRENAGEM, info.drenagem) { info = info.copy(drenagem = it) }

    TituloSecao("Camada de cobertura", "Marque uma ou mais.")
    EscolhaMultipla(Opcoes.COBERTURA, info.cobertura, { info = info.copy(cobertura = it) })

    TituloSecao("Anotações", "Texto livre. O que estava escrito nos campos antigos foi guardado aqui.")
    OutlinedTextField(
        value = info.anotacoes,
        onValueChange = { info = info.copy(anotacoes = it) },
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        maxLines = 8,
    )

    Button(onClick = { vm.salvarInformacoes(info) }, enabled = mudou) {
        Text(if (mudou) "Salvar informações" else "Informações salvas ✓")
    }
}

/** Aba História: desde quando está em casa, e quando morreu (com os possíveis motivos). */
@Composable
private fun AbaHistoria(p: PlantaJardim, vm: FichaViewModel) {
    Text("Desde quando está em sua casa", style = MaterialTheme.typography.titleSmall)
    Text(
        formatarDataParcial(p.desdeAno, p.desdeMes, p.desdeDia) ?: "Não informado. Só o ano é obrigatório.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    SeletorDataParcial(p.desdeAno, p.desdeMes, p.desdeDia) { ano, mes, dia -> vm.salvarDesde(ano, mes, dia) }

    Spacer(Modifier.height(20.dp))
    HorizontalDivider()
    Spacer(Modifier.height(12.dp))

    Text("Quando morreu", style = MaterialTheme.typography.titleSmall)
    Text(
        formatarDataParcial(p.morteAno, p.morteMes, p.morteDia)
            ?: "Preencha só se a planta morreu. Ela passa a aparecer como \"Já tive\".",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    SeletorDataParcial(p.morteAno, p.morteMes, p.morteDia) { ano, mes, dia -> vm.salvarMorte(ano, mes, dia) }

    Spacer(Modifier.height(12.dp))
    // Começa com o motivo salvo. Recomeça se o motivo salvo mudar.
    var motivo by remember(p.id, p.motivoMorte) { mutableStateOf(p.motivoMorte.orEmpty()) }
    OutlinedTextField(
        value = motivo,
        onValueChange = { motivo = it },
        label = { Text("Possíveis motivos da morte") },
        modifier = Modifier.fillMaxWidth(),
        maxLines = 6,
    )
    Spacer(Modifier.height(4.dp))
    val motivoMudou = motivo.trim() != p.motivoMorte.orEmpty()
    OutlinedButton(onClick = { vm.salvarMotivoMorte(motivo) }, enabled = motivoMudou) {
        Text(if (motivoMudou || p.motivoMorte == null) "Salvar motivo" else "Motivo salvo ✓")
    }
}
