// Arquivo: app/src/main/java/br/com/zamypedia/ui/jardim/FichaViewModel.kt
package br.com.zamypedia.ui.jardim

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.zamypedia.dados.JardimRepositorio
import br.com.zamypedia.dados.Opcoes
import br.com.zamypedia.dados.RegistrosRepositorio
import br.com.zamypedia.dados.local.Floracao
import br.com.zamypedia.dados.local.PlantaJardim
import br.com.zamypedia.dados.local.Registro
import br.com.zamypedia.dados.local.TipoRegistro
import br.com.zamypedia.dados.local.Vinculo
import br.com.zamypedia.lembretes.CalculoLembretes
import br.com.zamypedia.lembretes.Previsao
import br.com.zamypedia.util.Fotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * O que a pessoa preenche na aba Informações, antes de tocar em Salvar.
 * [taxonomia] tem os 8 níveis na ordem de Opcoes.TAXONOMIA (Reino até Espécie).
 */
data class InformacoesPlanta(
    val taxonomia: List<String> = List(Opcoes.TAXONOMIA.size) { "" },
    val luz: String? = null,
    val tipoVaso: String? = null,
    val drenagem: String? = null,
    val solo: Set<String> = emptySet(),
    val cobertura: Set<String> = emptySet(),
    val anotacoes: String = "",
) {
    companion object {
        fun de(p: PlantaJardim) = InformacoesPlanta(
            taxonomia = listOf(p.reino, p.filo, p.classe, p.ordem, p.familia, p.subfamilia, p.genero, p.especie)
                .map { it.orEmpty() },
            luz = p.luz,
            tipoVaso = p.tipoVaso,
            drenagem = p.drenagem,
            solo = Opcoes.separar(p.solo).toSet(),
            cobertura = Opcoes.separar(p.cobertura).toSet(),
            anotacoes = p.anotacoes.orEmpty(),
        )
    }
}

/** Controla a ficha da planta: dados da planta, registros, próximos cuidados e a foto do registro novo. */
class FichaViewModel(
    private val jardim: JardimRepositorio,
    private val registrosRepo: RegistrosRepositorio,
    private val plantaId: String,
    /** A pessoa participa dos Zamigos. Sem isso, as opções de compartilhar nem aparecem. */
    val podeCompartilhar: Boolean,
) : ViewModel() {

    val planta: StateFlow<PlantaJardim?> = jardim.planta(plantaId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val registros: StateFlow<List<Registro>> = registrosRepo.daPlanta(plantaId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Próximos cuidados desta planta, do mais urgente para o mais distante. */
    val previsoes: StateFlow<List<Previsao>> = registrosRepo.daPlanta(plantaId)
        .map { lista -> CalculoLembretes.previsoes(lista).sortedBy { it.proxima } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Doenças e pragas já identificadas nesta planta. Viram sugestões de título no "Como tratei". */
    val sugestoesTratamento: StateFlow<List<String>> = registrosRepo.daPlanta(plantaId)
        .map { lista ->
            lista.filter { it.tipoEnum == TipoRegistro.DOENCA || it.tipoEnum == TipoRegistro.PRAGA }
                .flatMap { Opcoes.separar(it.opcoes) }
                .distinct()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ----- Foto do registro que está sendo preenchido -----

    /** Foto já comprimida do registro novo, enquanto a pessoa ainda não tocou em Registrar. */
    var fotoRegistro by mutableStateOf<String?>(null)
        private set
    var processandoFoto by mutableStateOf(false)
        private set
    var mensagem by mutableStateOf<String?>(null)
        private set

    /** Recebe a foto escolhida (câmera ou galeria) e comprime fora da tela principal. */
    fun aoEscolherFotoRegistro(context: Context, uri: Uri) {
        viewModelScope.launch {
            processandoFoto = true
            try {
                val caminho = withContext(Dispatchers.IO) { Fotos.comprimirESalvar(context.applicationContext, uri) }
                Fotos.apagar(fotoRegistro) // troca a foto anterior, se houver
                fotoRegistro = caminho
            } catch (e: Exception) {
                mensagem = "Não foi possível usar esta foto."
            } finally {
                processandoFoto = false
            }
        }
    }

    /** A pessoa removeu a foto ou desistiu do registro: a foto comprimida é apagada. */
    fun descartarFotoRegistro() {
        Fotos.apagar(fotoRegistro)
        fotoRegistro = null
    }

    fun limparMensagem() {
        mensagem = null
    }

    // ----- Aba Informações -----

    /** Grava a aba Informações. Campo vazio vira "sem informação" (null). */
    fun salvarInformacoes(info: InformacoesPlanta) = viewModelScope.launch {
        fun limpo(texto: String) = texto.trim().ifBlank { null }
        val t = info.taxonomia.map(::limpo)
        jardim.alterar(plantaId) {
            it.copy(
                reino = t[0], filo = t[1], classe = t[2], ordem = t[3],
                familia = t[4], subfamilia = t[5], genero = t[6], especie = t[7],
                luz = info.luz,
                tipoVaso = info.tipoVaso,
                drenagem = info.drenagem,
                solo = Opcoes.juntar(Opcoes.emOrdemAlfabetica(info.solo.toList())),
                cobertura = Opcoes.juntar(Opcoes.emOrdemAlfabetica(info.cobertura.toList())),
                anotacoes = limpo(info.anotacoes),
            )
        }
    }

    // ----- Aba História -----

    /** Grava "desde quando está em casa". Ano null apaga a informação. */
    fun salvarDesde(ano: Int?, mes: Int?, dia: Int?) = viewModelScope.launch {
        jardim.alterar(plantaId) { it.copy(desdeAno = ano, desdeMes = mes, desdeDia = dia) }
    }

    /**
     * Grava quando a planta morreu. Ano null apaga a informação.
     * Se a planta estava como "Tenho", passa para "Já tive", que é o que a data quer dizer.
     */
    fun salvarMorte(ano: Int?, mes: Int?, dia: Int?) = viewModelScope.launch {
        jardim.alterar(plantaId) {
            val vinculo = if (ano != null && it.vinculoEnum == Vinculo.TENHO) Vinculo.JA_TIVE.name else it.vinculo
            it.copy(morteAno = ano, morteMes = mes, morteDia = dia, vinculo = vinculo)
        }
    }

    fun salvarMotivoMorte(texto: String) = viewModelScope.launch {
        jardim.alterar(plantaId) { it.copy(motivoMorte = texto.trim().ifBlank { null }) }
    }

    // ----- Aba Cuidados -----

    fun salvarFloracao(floracao: Floracao?) = viewModelScope.launch {
        jardim.alterar(plantaId) { it.copy(floracao = floracao?.name) }
    }

    /** Grava um registro novo, com a foto escolhida (se houver). */
    fun adicionarRegistro(
        tipo: TipoRegistro,
        data: LocalDate,
        opcoes: Collection<String>,
        titulo: String?,
        texto: String?,
        compartilhado: Boolean,
    ) {
        // A foto passa a pertencer ao registro: não deve mais ser apagada ao fechar a janela
        val foto = fotoRegistro
        fotoRegistro = null
        viewModelScope.launch {
            registrosRepo.registrar(plantaId, tipo, data, opcoes, titulo, texto, foto, compartilhado)
            when (tipo) {
                // Anotar uma floração deixa a situação como "já floresceu", se ainda não estava marcada
                TipoRegistro.FLORACAO -> jardim.alterar(plantaId) {
                    if (it.floracao == null || it.floracao == Floracao.NUNCA.name) it.copy(floracao = Floracao.JA_FLORESCEU.name) else it
                }
                // Trocou de vaso e disse qual: a ficha passa a mostrar o vaso novo
                TipoRegistro.TROCA_VASO -> opcoes.firstOrNull()?.let { vaso ->
                    jardim.alterar(plantaId) { it.copy(tipoVaso = vaso) }
                }
                else -> Unit
            }
        }
    }

    fun compartilharRegistro(id: String, valor: Boolean) = viewModelScope.launch { registrosRepo.compartilhar(id, valor) }

    fun apagarRegistro(id: String) = viewModelScope.launch { registrosRepo.apagar(id) }

    /** Exclui a planta, a foto dela e as fotos dos registros. */
    fun excluirPlanta(aoTerminar: () -> Unit) = viewModelScope.launch {
        jardim.excluir(plantaId)
        registrosRepo.limparDaPlantaExcluida(plantaId)
        aoTerminar()
    }

    override fun onCleared() {
        // Saiu da ficha com uma foto escolhida e sem registrar: apaga a foto
        Fotos.apagar(fotoRegistro)
    }
}
