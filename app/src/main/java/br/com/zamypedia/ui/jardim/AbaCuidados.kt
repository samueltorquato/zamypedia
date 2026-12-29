// Arquivo: app/src/main/java/br/com/zamypedia/ui/jardim/AbaCuidados.kt
package br.com.zamypedia.ui.jardim

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.zamypedia.dados.GuiaProblemas
import br.com.zamypedia.dados.Opcoes
import br.com.zamypedia.dados.local.Floracao
import br.com.zamypedia.dados.local.PlantaJardim
import br.com.zamypedia.dados.local.Registro
import br.com.zamypedia.dados.local.TipoRegistro
import br.com.zamypedia.ui.comum.AcoesFoto
import br.com.zamypedia.ui.comum.BotoesFoto
import br.com.zamypedia.ui.comum.ChaveCompartilhar
import br.com.zamypedia.ui.comum.EscolhaMultipla
import br.com.zamypedia.ui.comum.EscolhaUnica
import br.com.zamypedia.ui.comum.TituloSecao
import br.com.zamypedia.ui.comum.lembrarAcoesFoto
import br.com.zamypedia.ui.guia.ExplicacaoDoGuia
import coil.compose.AsyncImage
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val formatoData: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Quais campos cada tipo de registro mostra na janela de registro, além da data e da foto. */
private data class CamposRegistro(
    val opcoes: List<String> = emptyList(),
    val rotuloOpcoes: String? = null,
    val multipla: Boolean = false,
    // Uma opção por linha, para textos longos (sintomas, pragas)
    val emLista: Boolean = false,
    val rotuloTitulo: String? = null,
    val rotuloTexto: String? = null,
)

private fun camposDe(tipo: TipoRegistro): CamposRegistro = when (tipo) {
    TipoRegistro.REGA -> CamposRegistro(Opcoes.REGA, "Tipo de rega (marque um)")
    TipoRegistro.ADUBACAO -> CamposRegistro(
        Opcoes.NUTRIENTES, "Nutrientes (marque um ou mais)", multipla = true, rotuloTexto = "Outros nutrientes",
    )
    TipoRegistro.TROCA_VASO -> CamposRegistro(Opcoes.VASOS, "Tipo do vaso novo (marque um)")
    TipoRegistro.DOENCA -> CamposRegistro(
        Opcoes.SINTOMAS, "Sintomas (marque um ou mais)", multipla = true, emLista = true,
        rotuloTexto = "Outros sintomas ou observações",
    )
    TipoRegistro.PRAGA -> CamposRegistro(
        Opcoes.PRAGAS, "Pragas (marque uma ou mais)", multipla = true, emLista = true, rotuloTexto = "Observações",
    )
    TipoRegistro.TRATAMENTO -> CamposRegistro(rotuloTitulo = "Título *", rotuloTexto = "Descrição")
    else -> CamposRegistro()
}

/**
 * Aba Cuidados: botões de registro, floração (veio da aba História) e o histórico.
 * Cada registro pode ter foto, opções marcadas e texto.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AbaCuidados(p: PlantaJardim, registros: List<Registro>, vm: FichaViewModel, aoAbrirGuia: () -> Unit) {
    val context = LocalContext.current
    var tipoAberto by remember { mutableStateOf<TipoRegistro?>(null) }
    val sugestoes by vm.sugestoesTratamento.collectAsState()
    // Câmera e galeria da janela de registro. Ficam aqui, fora da janela, para não se perderem ao abrir a câmera.
    val acoesFoto = lembrarAcoesFoto { uri -> vm.aoEscolherFotoRegistro(context, uri) }

    TituloSecao("Registrar", "A data começa em hoje. Dá para escolher outro dia, se esqueceu de anotar.")
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TipoRegistro.botoes.forEach { tipo ->
            OutlinedButton(onClick = { tipoAberto = tipo }) { Text("${tipo.emoji} ${tipo.feito}") }
        }
    }
    TextButton(onClick = aoAbrirGuia) { Text("📖 Guia de problemas: causas e o que fazer") }

    Spacer(Modifier.height(16.dp))
    HorizontalDivider()

    // ----- Floração -----
    TituloSecao("Floração")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Floracao.entries.forEach { f ->
            val marcado = p.floracaoEnum == f
            // Tocar de novo na opção marcada desmarca
            FilterChip(selected = marcado, onClick = { vm.salvarFloracao(if (marcado) null else f) }, label = { Text(f.rotulo) })
        }
    }
    OutlinedButton(onClick = { tipoAberto = TipoRegistro.FLORACAO }) { Text("🌸 Anotar floração") }
    val floracoes = registros.filter { it.tipoEnum == TipoRegistro.FLORACAO }
    if (floracoes.isEmpty()) {
        Text("Nenhuma floração anotada.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        floracoes.forEach { LinhaRegistro(it, vm) }
    }

    Spacer(Modifier.height(16.dp))
    HorizontalDivider()

    // ----- Histórico -----
    TituloSecao("Histórico")
    val historico = registros.filter { it.tipoEnum != null && it.tipoEnum != TipoRegistro.FLORACAO }
    if (historico.isEmpty()) {
        Text("Nenhum cuidado registrado ainda.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        historico.forEach { LinhaRegistro(it, vm) }
    }

    tipoAberto?.let { tipo ->
        DialogoRegistro(
            tipo = tipo,
            sugestoesTitulo = if (tipo == TipoRegistro.TRATAMENTO) sugestoes else emptyList(),
            vm = vm,
            acoesFoto = acoesFoto,
            aoFechar = { tipoAberto = null },
        )
    }
}

/** Janela para preencher um registro: data, opções, textos e foto opcional. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoRegistro(
    tipo: TipoRegistro,
    sugestoesTitulo: List<String>,
    vm: FichaViewModel,
    acoesFoto: AcoesFoto,
    aoFechar: () -> Unit,
) {
    val campos = camposDe(tipo)
    val rotuloOpcoes = campos.rotuloOpcoes
    val rotuloTitulo = campos.rotuloTitulo
    val rotuloTexto = campos.rotuloTexto
    var data by remember { mutableStateOf(LocalDate.now()) }
    var escolherData by remember { mutableStateOf(false) }
    var marcadas by remember { mutableStateOf(setOf<String>()) }
    var titulo by remember { mutableStateOf("") }
    var texto by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }
    var verTodosTitulos by remember { mutableStateOf(false) }
    var compartilhar by remember { mutableStateOf(false) }
    var verGuia by remember { mutableStateOf(false) }

    // Põe uma doença ou praga no título. Se já houver algo escrito, junta com vírgula.
    fun usarNoTitulo(opcao: String) {
        titulo = if (titulo.isBlank()) opcao else "${titulo.trim()}, $opcao"
        erro = null
    }

    // Desistiu: a foto escolhida é apagada
    fun cancelar() {
        vm.descartarFotoRegistro()
        vm.limparMensagem()
        aoFechar()
    }

    AlertDialog(
        onDismissRequest = ::cancelar,
        // Tocar fora da janela não fecha, para não perder o que já foi preenchido
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text("${tipo.emoji} ${tipo.feito}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Data: ${data.format(formatoData)}", Modifier.weight(1f))
                    TextButton(onClick = { escolherData = true }) { Text("Mudar") }
                }

                if (rotuloOpcoes != null) {
                    Text(rotuloOpcoes, style = MaterialTheme.typography.titleSmall)
                    if (campos.multipla) {
                        EscolhaMultipla(campos.opcoes, marcadas, { marcadas = it }, emLista = campos.emLista)
                    } else {
                        EscolhaUnica(campos.opcoes, marcadas.firstOrNull()) { marcadas = setOfNotNull(it) }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (rotuloTitulo != null) {
                    OutlinedTextField(
                        value = titulo,
                        onValueChange = {
                            titulo = it
                            erro = null
                        },
                        label = { Text(rotuloTitulo) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (sugestoesTitulo.isNotEmpty()) {
                        Text(
                            "Doenças e pragas desta planta. Toque para pôr no título:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            sugestoesTitulo.forEach { s ->
                                SuggestionChip(
                                    onClick = { usarNoTitulo(s) },
                                    label = { Text(s) },
                                )
                            }
                        }
                    }
                    // Todas as doenças e pragas das listas, para tratar algo que ainda não foi registrado
                    TextButton(onClick = { verTodosTitulos = !verTodosTitulos }) {
                        Text(if (verTodosTitulos) "Esconder a lista ▴" else "Escolher da lista de doenças e pragas ▾")
                    }
                    if (verTodosTitulos) {
                        Opcoes.TITULOS_TRATAMENTO.filter { it !in sugestoesTitulo }.forEach { opcao ->
                            Text(
                                opcao,
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        usarNoTitulo(opcao)
                                        verTodosTitulos = false
                                    }
                                    .padding(vertical = 8.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Explicação dos sintomas marcados, sem sair da janela para não perder o que foi preenchido
                if (tipo == TipoRegistro.DOENCA && marcadas.isNotEmpty()) {
                    TextButton(onClick = { verGuia = !verGuia }) {
                        Text(if (verGuia) "Esconder as causas ▴" else "📖 O que pode ser? ▾")
                    }
                    if (verGuia) {
                        Opcoes.SINTOMAS.filter { it in marcadas }.mapNotNull { GuiaProblemas.de(it) }.forEach {
                            Text(it.sintoma, style = MaterialTheme.typography.titleSmall)
                            ExplicacaoDoGuia(it)
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }

                if (rotuloTexto != null) {
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it },
                        label = { Text(rotuloTexto) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 6,
                    )
                    Spacer(Modifier.height(8.dp))
                }

                Text("Foto (opcional)", style = MaterialTheme.typography.titleSmall)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    vm.fotoRegistro?.let { caminho ->
                        AsyncImage(
                            model = File(caminho),
                            contentDescription = "Foto do registro",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(140.dp).clip(RoundedCornerShape(10.dp)),
                        )
                    }
                    if (vm.processandoFoto) CircularProgressIndicator()
                }
                BotoesFoto(
                    acoesFoto,
                    temFoto = vm.fotoRegistro != null,
                    aoRemover = vm::descartarFotoRegistro,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (vm.podeCompartilhar) {
                    ChaveCompartilhar(compartilhar, "Vão a ação, a data, o nome da planta e a foto. O resto fica só com você.") {
                        compartilhar = it
                    }
                }

                (erro ?: vm.mensagem)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !vm.processandoFoto,
                onClick = {
                    if (rotuloTitulo != null && titulo.isBlank()) {
                        erro = "Escreva um título."
                    } else {
                        // Guarda as opções na mesma ordem da lista, e não na ordem em que foram tocadas
                        val opcoes = campos.opcoes.filter { it in marcadas }
                        vm.adicionarRegistro(tipo, data, opcoes, titulo, texto, compartilhar)
                        vm.limparMensagem()
                        aoFechar()
                    }
                },
            ) { Text("Registrar") }
        },
        dismissButton = { TextButton(onClick = ::cancelar) { Text("Cancelar") } },
    )

    if (escolherData) {
        DialogoData(
            inicial = data,
            aoConfirmar = { data = it },
            aoFechar = { escolherData = false },
        )
    }
}

/** Uma linha do histórico, com foto (toque para ampliar), detalhes e opção de apagar. */
@Composable
private fun LinhaRegistro(r: Registro, vm: FichaViewModel) {
    var confirmar by remember { mutableStateOf(false) }
    var verFoto by remember { mutableStateOf(false) }
    val tipo = r.tipoEnum ?: return
    val campos = camposDe(tipo)

    // Detalhes em texto: título, opções marcadas e texto livre (com o nome do campo antes)
    val detalhes = listOfNotNull(
        r.titulo,
        Opcoes.separar(r.opcoes).joinToString(", ").ifBlank { null },
        r.texto?.let { t -> campos.rotuloTexto?.let { "$it: $t" } ?: t },
    )

    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        r.fotoCaminho?.let { caminho ->
            AsyncImage(
                model = File(caminho),
                contentDescription = "Foto do registro",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { verFoto = true },
            )
            Spacer(Modifier.size(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text("${tipo.emoji} ${tipo.feito} em ${r.data.format(formatoData)}")
            detalhes.forEach {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            TextButton(onClick = { confirmar = true }) { Text("Apagar") }
            if (vm.podeCompartilhar) {
                TextButton(onClick = { vm.compartilharRegistro(r.id, !r.compartilhado) }) {
                    Text(if (r.compartilhado) "👥 Parar de compartilhar" else "Compartilhar", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Apagar registro?") },
            text = { Text("${tipo.feito} em ${r.data.format(formatoData)}" + if (r.fotoCaminho != null) ", com a foto." else "") },
            confirmButton = {
                TextButton(onClick = {
                    confirmar = false
                    vm.apagarRegistro(r.id)
                }) { Text("Apagar") }
            },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } },
        )
    }

    // Foto ampliada. Toque em qualquer lugar para fechar.
    if (verFoto && r.fotoCaminho != null) {
        Dialog(onDismissRequest = { verFoto = false }) {
            AsyncImage(
                model = File(r.fotoCaminho),
                contentDescription = "Foto do registro ampliada",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().clickable { verFoto = false },
            )
        }
    }
}

/**
 * Calendário para escolher o dia. Dias futuros ficam bloqueados.
 * O calendário do Material trabalha com milissegundos em UTC, por isso as conversões abaixo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogoData(inicial: LocalDate, aoConfirmar: (LocalDate) -> Unit, aoFechar: () -> Unit) {
    val hoje = LocalDate.now()
    val estado = rememberDatePickerState(
        initialSelectedDateMillis = paraMillisUtc(inicial),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = !deMillisUtc(utcTimeMillis).isAfter(hoje)
            override fun isSelectableYear(year: Int) = year <= hoje.year
        },
    )
    DatePickerDialog(
        onDismissRequest = aoFechar,
        confirmButton = {
            TextButton(onClick = {
                estado.selectedDateMillis?.let { aoConfirmar(deMillisUtc(it)) }
                aoFechar()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } },
    ) {
        DatePicker(
            state = estado,
            title = { Text("Quando foi?", Modifier.padding(start = 24.dp, top = 16.dp)) },
        )
    }
}

private fun paraMillisUtc(data: LocalDate): Long = data.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun deMillisUtc(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
