// Arquivo: app/src/main/java/br/com/zamypedia/dados/nuvem/CopiaRepositorio.kt
package br.com.zamypedia.dados.nuvem

import android.content.Context
import androidx.room.withTransaction
import br.com.zamypedia.dados.local.BancoLocal
import br.com.zamypedia.dados.local.DadosPerfil
import br.com.zamypedia.dados.local.PerfilLocal
import br.com.zamypedia.dados.local.PlantaJardim
import br.com.zamypedia.dados.local.PreferenciasCopia
import br.com.zamypedia.dados.local.Registro
import br.com.zamypedia.dados.local.SessaoLocal
import br.com.zamypedia.dados.local.TipoRegistro
import br.com.zamypedia.lembretes.AvisoDiarioWorker
import br.com.zamypedia.lembretes.PreferenciasLembretes
import br.com.zamypedia.util.Fotos
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import java.io.File

/** Uma linha da tabela copia_jardim (ver supabase/003_copia_do_jardim.sql). */
@Serializable
private data class LinhaCopia(
    @SerialName("dono_id") val donoId: String,
    @SerialName("item_id") val itemId: String,
    val tipo: String,
    val dados: JsonElement,
    val foto: String?,
    @SerialName("alterado_em") val alteradoEm: Long,
)

/** O resumo de uma linha, para comparar com o celular sem baixar tudo. */
@Serializable
private data class ResumoCopia(
    @SerialName("item_id") val itemId: String,
    val tipo: String,
    val foto: String?,
    @SerialName("alterado_em") val alteradoEm: Long,
)

/** Perfil e lembretes, guardados juntos numa linha só. */
@Serializable
private data class PerfilCopiado(
    val nome: String = "",
    val minibio: String = "",
    val horaDoAviso: Int = 8,
    val lembretesDesligados: List<String> = emptyList(),
)

/** O que fazer ao abrir o Meu Jardim. */
sealed interface SituacaoInicial {
    data object Nada : SituacaoInicial
    /** Primeira vez: explicar que a cópia está ligada. */
    data object Explicar : SituacaoInicial
    /** Há plantas ou registros na nuvem que não estão neste celular. */
    data class Restaurar(val plantas: Int, val registros: Int) : SituacaoInicial
}

/** O resultado de uma restauração. [fotosPerdidas] são as que não estavam mais na nuvem. */
data class ResultadoRestauracao(val plantas: Int, val registros: Int, val fotosPerdidas: Int)

/**
 * Cópia de segurança do jardim inteiro.
 *
 * O celular continua sendo a fonte da verdade. Cada mudança marca o item como "falta enviar"
 * (coluna pendente_envio) e o CopiaWorker chama [enviarPendentes] quando há internet.
 * Não é um uso em dois celulares ao mesmo tempo: a nuvem só volta para o celular em [restaurar].
 */
class CopiaRepositorio(
    private val context: Context,
    // Só é criada no primeiro uso da nuvem: sem o endereço no local.properties, o Meu Jardim precisa abrir mesmo assim
    conexao: () -> SupabaseClient,
    private val sessao: SessaoLocal,
    private val prefs: PreferenciasCopia,
    private val perfil: PerfilLocal,
    private val lembretes: PreferenciasLembretes,
    private val banco: BancoLocal,
) {
    private val supabase by lazy(conexao)
    private val plantas = banco.plantaJardimDao()
    private val registros = banco.registroDao()
    private val fotosNuvem get() = supabase.storage.from("jardim")
    private val tabela get() = supabase.from("copia_jardim")

    // Uma operação por vez: enviar, restaurar e desligar nunca acontecem juntos
    private val trava = Mutex()

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true // uma cópia feita por uma versão mais nova do app ainda pode ser lida
    }

    private suspend fun conectar() = supabase.conectar(sessao)

    /** Quantos itens ainda faltam enviar. Atualiza sozinho. */
    fun observarPendentes(donoId: String): Flow<Int> =
        combine(plantas.contarPendentes(donoId), registros.contarPendentes(donoId)) { p, r -> p + r }

    /** Desde quando a mudança mais antiga espera para ser enviada. null se não falta nada. */
    fun observarEspera(donoId: String): Flow<Long?> =
        combine(plantas.pendenteMaisAntiga(donoId), registros.pendenteMaisAntigo(donoId)) { p, r -> listOfNotNull(p, r).minOrNull() }

    // ----- Ao abrir o app -----

    /** Descobre se é preciso explicar a cópia ou oferecer a restauração. */
    suspend fun situacaoInicial(): SituacaoInicial = trava.withLock {
        val eu = sessao.usuarioId ?: return SituacaoInicial.Nada
        if (!prefs.ligada(eu)) return SituacaoInicial.Nada
        prefs.desde(eu)
        if (!prefs.conferida(eu)) {
            val faltam = try {
                conectar()
                oQueFaltaAqui()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                prefs.definirErro(eu, mensagemDeErro(e))
                throw e
            }
            if (faltam.isNotEmpty()) {
                return SituacaoInicial.Restaurar(
                    plantas = faltam.count { it.tipo == PLANTA },
                    registros = faltam.count { it.tipo == REGISTRO },
                )
            }
            prefs.definirConferida(eu, true)
        }
        if (prefs.avisoMostrado(eu)) SituacaoInicial.Nada else SituacaoInicial.Explicar
    }

    /** O que existe na nuvem e não existe neste celular. */
    private suspend fun oQueFaltaAqui(): List<ResumoCopia> =
        emPartes { inicio, fim ->
            tabela.select(Columns.list("item_id", "tipo", "foto", "alterado_em")) {
                order("item_id", Order.ASCENDING)
                range(inicio, fim)
            }.decodeList<ResumoCopia>()
        }.filter {
            when (it.tipo) {
                PLANTA -> plantas.buscarPorId(it.itemId) == null
                REGISTRO -> registros.buscarPorId(it.itemId) == null
                else -> false
            }
        }

    /** O Supabase devolve no máximo mil linhas por vez, por isso a leitura é em partes. */
    private suspend fun <T> emPartes(ler: suspend (Long, Long) -> List<T>): List<T> {
        val tudo = mutableListOf<T>()
        while (true) {
            val parte = ler(tudo.size.toLong(), tudo.size + PARTE - 1L)
            tudo += parte
            if (parte.size < PARTE) return tudo
        }
    }

    // ----- Enviar -----

    /** Envia tudo o que mudou. Pode ser interrompido: o que já foi fica marcado, e o resto vai na próxima vez. */
    suspend fun enviarPendentes() = trava.withLock {
        val eu = sessao.usuarioId ?: return@withLock
        // Sem o aviso lido ou com uma restauração à espera de resposta, ainda não envia nada
        if (!prefs.ligada(eu) || !prefs.avisoMostrado(eu) || !prefs.conferida(eu)) return@withLock
        try {
            conectar()
            while (true) {
                val lote = plantas.listarPendentes(eu, LOTE)
                if (lote.isEmpty()) break
                enviarPlantas(eu, lote)
            }
            while (true) {
                val lote = registros.listarPendentes(eu, LOTE)
                if (lote.isEmpty()) break
                enviarRegistros(eu, lote)
            }
            if (prefs.perfilPendente(eu)) enviarPerfil(eu)
            prefs.concluir(eu)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            prefs.definirErro(eu, mensagemDeErro(e))
            throw e
        }
    }

    private suspend fun enviarPlantas(eu: String, lote: List<PlantaJardim>) {
        val (apagadas, vivas) = lote.partition { it.apagado }
        // Excluir a planta tira da cópia também os registros dela
        apagarDaNuvem(apagadas.map { it.id } + apagadas.flatMap { p -> registros.listarDaPlanta(p.id).map { it.id } })
        enviarLinhas(eu, vivas.map { p ->
            val dados = json.encodeToJsonElement(p.copy(fotoCaminho = null, pendenteEnvio = false))
            ItemLocal(p.id, PLANTA, dados, p.fotoCaminho, p.alteradoEm)
        })
        lote.forEach { plantas.marcarEnviada(it.id, it.alteradoEm) }
    }

    private suspend fun enviarRegistros(eu: String, lote: List<Registro>) {
        val (apagados, vivos) = lote.partition { it.apagado || plantas.buscarPorId(it.plantaId)?.apagado != false }
        apagarDaNuvem(apagados.map { it.id })
        enviarLinhas(eu, vivos.map { r ->
            val dados = json.encodeToJsonElement(r.copy(fotoCaminho = null, pendenteEnvio = false))
            ItemLocal(r.id, REGISTRO, dados, r.fotoCaminho, r.alteradoEm)
        })
        lote.forEach { registros.marcarEnviado(it.id, it.alteradoEm) }
    }

    private suspend fun enviarPerfil(eu: String) {
        val alteradoEm = prefs.perfilAlteradoEm(eu)
        val dados = perfil.ler(eu)
        val copiado = PerfilCopiado(
            nome = dados.nome,
            minibio = dados.minibio,
            horaDoAviso = lembretes.hora,
            lembretesDesligados = TipoRegistro.cuidados.filterNot(lembretes::ligado).map { it.name },
        )
        enviarLinhas(eu, listOf(ItemLocal(ID_PERFIL, PERFIL, json.encodeToJsonElement(copiado), dados.fotoCaminho, alteradoEm)))
        prefs.marcarPerfilEnviado(eu, alteradoEm)
    }

    private class ItemLocal(val id: String, val tipo: String, val dados: JsonElement, val fotoLocal: String?, val alteradoEm: Long)

    private suspend fun resumos(ids: List<String>): Map<String, ResumoCopia> =
        tabela.select(Columns.list("item_id", "tipo", "foto", "alterado_em")) { filter { isIn("item_id", ids) } }
            .decodeList<ResumoCopia>().associateBy { it.itemId }

    private suspend fun enviarLinhas(eu: String, itens: List<ItemLocal>) {
        if (itens.isEmpty()) return
        val naNuvem = resumos(itens.map { it.id })
        // Se a nuvem já tem a mesma versão, ou uma mais nova, ela fica como está
        val novos = itens.filter { (naNuvem[it.id]?.alteradoEm ?: Long.MIN_VALUE) < it.alteradoEm }
        if (novos.isEmpty()) return
        // Primeiro as fotos, depois as linhas: assim a cópia nunca aponta para uma foto que não chegou
        val linhas = novos.map { LinhaCopia(eu, it.id, it.tipo, it.dados, enviarFoto(eu, it.fotoLocal, naNuvem[it.id]?.foto), it.alteradoEm) }
        tabela.upsert(linhas)
        // Por último, as fotos que foram trocadas ou removidas
        val sobraram = linhas.mapNotNull { linha -> naNuvem[linha.itemId]?.foto?.takeIf { it != linha.foto } }
        if (sobraram.isNotEmpty()) fotosNuvem.delete(sobraram)
    }

    /** Envia a foto, se ainda não estiver na nuvem, e devolve o caminho dela lá. */
    private suspend fun enviarFoto(eu: String, caminhoLocal: String?, jaNaNuvem: String?): String? {
        if (caminhoLocal == null) return null
        val arquivo = File(caminhoLocal)
        // Cada foto tem um nome único e nunca muda de conteúdo, então o mesmo nome é a mesma foto
        val destino = "$eu/${arquivo.name}"
        if (destino == jaNaNuvem) return destino
        if (!arquivo.exists()) return null
        fotosNuvem.upload(destino, withContext(Dispatchers.IO) { arquivo.readBytes() }) {
            upsert = true
            contentType = ContentType("image", "webp")
        }
        return destino
    }

    private suspend fun apagarDaNuvem(ids: List<String>) {
        // Em partes, para o endereço do pedido não ficar grande demais
        ids.chunked(LOTE).forEach { parte ->
            val fotos = resumos(parte).values.mapNotNull { it.foto }
            if (fotos.isNotEmpty()) fotosNuvem.delete(fotos)
            tabela.delete { filter { isIn("item_id", parte) } }
        }
    }

    // ----- Restaurar -----

    /**
     * Traz a cópia para este celular. Junta com o que já existe e fica com a versão mais recente de cada item.
     * As fotos vêm primeiro. Se a internet cair no meio, nada muda no jardim e a próxima tentativa
     * aproveita as fotos já baixadas.
     */
    suspend fun restaurar(aoProgredir: (feitas: Int, total: Int) -> Unit = { _, _ -> }): ResultadoRestauracao = trava.withLock {
        val eu = conectar()
        val linhas = emPartes { inicio, fim ->
            tabela.select {
                order("item_id", Order.ASCENDING)
                range(inicio, fim)
            }.decodeList<LinhaCopia>()
        }.filter { linha ->
            // Só o que falta aqui ou está mais novo na nuvem
            when (linha.tipo) {
                PLANTA -> (plantas.buscarPorId(linha.itemId)?.alteradoEm ?: Long.MIN_VALUE) < linha.alteradoEm
                REGISTRO -> (registros.buscarPorId(linha.itemId)?.alteradoEm ?: Long.MIN_VALUE) < linha.alteradoEm
                PERFIL -> perfil.ler(eu) == DadosPerfil() || prefs.perfilAlteradoEm(eu) < linha.alteradoEm
                else -> false // tipo criado por uma versão mais nova do app
            }
        }

        val pasta = File(context.filesDir, "fotos")
        val comFoto = linhas.filter { it.foto != null }
        val fotos = mutableMapOf<String, String>() // id do item -> arquivo no celular
        comFoto.forEachIndexed { i, linha ->
            aoProgredir(i, comFoto.size)
            baixarFoto(linha.foto!!, pasta)?.let { fotos[linha.itemId] = it.absolutePath }
        }
        aoProgredir(comFoto.size, comFoto.size)

        val novasPlantas = linhas.filter { it.tipo == PLANTA }.map {
            json.decodeFromJsonElement<PlantaJardim>(it.dados)
                .copy(id = it.itemId, donoId = eu, fotoCaminho = fotos[it.itemId], alteradoEm = it.alteradoEm, pendenteEnvio = false)
        }
        val novosRegistros = linhas.filter { it.tipo == REGISTRO }.map {
            json.decodeFromJsonElement<Registro>(it.dados)
                .copy(id = it.itemId, fotoCaminho = fotos[it.itemId], alteradoEm = it.alteradoEm, pendenteEnvio = false)
        }
        // Tudo de uma vez: ou entra o jardim inteiro, ou não muda nada
        val fotosTrocadas = mutableListOf<String?>()
        banco.withTransaction {
            novasPlantas.forEach { nova ->
                fotosTrocadas += plantas.buscarPorId(nova.id)?.fotoCaminho?.takeIf { it != nova.fotoCaminho }
                plantas.salvar(nova)
            }
            novosRegistros.forEach { novo ->
                fotosTrocadas += registros.buscarPorId(novo.id)?.fotoCaminho?.takeIf { it != novo.fotoCaminho }
                registros.salvar(novo)
            }
        }
        linhas.firstOrNull { it.tipo == PERFIL }?.let { linha ->
            fotosTrocadas += perfil.ler(eu).fotoCaminho?.takeIf { it != fotos[linha.itemId] }
            restaurarPerfil(eu, json.decodeFromJsonElement(linha.dados), fotos[linha.itemId], linha.alteradoEm)
        }
        fotosTrocadas.forEach(Fotos::apagar)

        // Quem restaurou já conhece a cópia, então o aviso inicial não precisa aparecer
        prefs.marcarAvisoMostrado(eu)
        prefs.definirConferida(eu, true)
        prefs.definirErro(eu, null)
        ResultadoRestauracao(novasPlantas.size, novosRegistros.size, comFoto.size - fotos.size)
    }

    private fun restaurarPerfil(eu: String, copiado: PerfilCopiado, foto: String?, alteradoEm: Long) {
        perfil.salvar(eu, DadosPerfil(copiado.nome, copiado.minibio, foto))
        TipoRegistro.cuidados.forEach { lembretes.definirLigado(it, it.name !in copiado.lembretesDesligados) }
        lembretes.hora = copiado.horaDoAviso.coerceIn(0, 23)
        AvisoDiarioWorker.agendar(context, lembretes.hora, reagendar = true)
        prefs.marcarPerfilRestaurado(eu, alteradoEm)
    }

    /** Baixa uma foto e devolve o arquivo, ou null se ela não existe mais na nuvem. Falha de internet vira erro. */
    private suspend fun baixarFoto(caminho: String, pasta: File): File? = withContext(Dispatchers.IO) {
        val arquivo = File(pasta, File(caminho).name)
        if (arquivo.exists()) return@withContext arquivo
        val bytes = try {
            fotosNuvem.downloadAuthenticated(caminho)
        } catch (e: RestException) {
            // Só "não encontrada" quer dizer que a foto se perdeu. O código do erro não basta, porque o Storage
            // também responde 400 em outras falhas, e nelas vale a pena tentar de novo.
            val texto = "${e.error} ${e.description.orEmpty()}".lowercase()
            if ("not found" in texto || "not_found" in texto) return@withContext null
            throw e
        }
        pasta.mkdirs()
        // Grava com outro nome e depois renomeia, para nunca sobrar uma foto pela metade
        val temporario = File.createTempFile("baixando", null, pasta)
        temporario.writeBytes(bytes)
        if (!temporario.renameTo(arquivo)) error("Não foi possível guardar uma foto. Confira o espaço livre do celular.")
        arquivo
    }

    /** "Agora não": continua com o que está neste celular. A cópia da nuvem fica guardada e pode ser restaurada depois. */
    fun deixarParaDepois() {
        val eu = sessao.usuarioId ?: return
        prefs.marcarAvisoMostrado(eu)
        prefs.definirConferida(eu, true)
        agendar()
    }

    // ----- Ligar e desligar -----

    fun ligar() {
        val eu = sessao.usuarioId ?: return
        prefs.definirLigada(eu, true)
        prefs.marcarAvisoMostrado(eu)
        prefs.desde(eu)
        agendar()
    }

    /** Desliga e apaga a cópia da nuvem. O jardim continua no celular. */
    suspend fun desligar() {
        CopiaWorker.cancelar(context)
        trava.withLock {
            val eu = conectar()
            // Marcado antes de apagar: se algo falhar no meio, a cópia continua ligada e é refeita inteira
            plantas.marcarTudoPendente(eu)
            registros.marcarTudoPendente(eu)
            prefs.esquecerEnvios(eu)
            tabela.delete { filter { eq("dono_id", eu) } }
            while (true) {
                // A listagem vem em partes, por isso repete até a pasta ficar vazia
                val nomes = fotosNuvem.list(eu).map { "$eu/${it.name}" }
                if (nomes.isEmpty()) break
                fotosNuvem.delete(nomes)
            }
            prefs.definirLigada(eu, false)
            prefs.definirConferida(eu, true)
        }
    }

    fun agendar(recomecar: Boolean = false) {
        val eu = sessao.usuarioId ?: return
        if (prefs.ligada(eu) && prefs.avisoMostrado(eu)) CopiaWorker.agendar(context, prefs.soWifi(eu), recomecar)
    }

    /**
     * Texto de alerta quando a cópia está parada há mais de três dias, ou null se está tudo bem.
     * Sem isso, a pessoa poderia confiar numa cópia que não existe.
     */
    fun alerta(donoId: String, esperaDesde: Long?, agora: Long = System.currentTimeMillis()): String? {
        if (!prefs.ligada(donoId) || esperaDesde == null) return null
        // Mudanças antigas só contam a partir do dia em que a cópia passou a existir neste celular
        val dias = (agora - maxOf(esperaDesde, prefs.desde(donoId))) / DIA
        return if (dias >= DIAS_ATE_ALERTA) "⚠️ Sua cópia de segurança está parada há $dias dias. Toque para ver." else null
    }

    companion object {
        private const val PLANTA = "PLANTA"
        private const val REGISTRO = "REGISTRO"
        private const val PERFIL = "PERFIL"
        private const val ID_PERFIL = "perfil"
        private const val LOTE = 20
        private const val PARTE = 500
        private const val DIA = 24 * 60 * 60 * 1000L
        private const val DIAS_ATE_ALERTA = 3
    }
}
