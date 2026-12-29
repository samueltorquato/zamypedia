// Arquivo: app/src/main/java/br/com/zamypedia/dados/nuvem/ZamigosRepositorio.kt
package br.com.zamypedia.dados.nuvem

import android.content.Context
import br.com.zamypedia.dados.Feed
import br.com.zamypedia.dados.local.BancoLocal
import br.com.zamypedia.dados.local.EnvioPendente
import br.com.zamypedia.dados.local.PerfilLocal
import br.com.zamypedia.dados.local.PublicacaoRecebida
import br.com.zamypedia.dados.local.SessaoLocal
import br.com.zamypedia.util.Fotos
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

// ----- O que vem da nuvem. Os nomes seguem as funções de supabase/002_zamigos.sql -----

@Serializable
data class PublicacaoNuvem(
    val id: String,
    @SerialName("autor_id") val autorId: String,
    @SerialName("autor_arroba") val autorArroba: String,
    @SerialName("autor_nome") val autorNome: String?,
    @SerialName("autor_foto") val autorFoto: String?,
    val tipo: String,
    @SerialName("nome_planta") val nomePlanta: String,
    val data: String,
    val foto: String?,
    @SerialName("criado_em") val criadoEm: String,
    val curtidas: Int,
    val curti: Boolean,
    val comentarios: Int,
)

/** Uma pessoa com quem há relação. [meSegue] = true é seguidor (ou pedido recebido), false é quem eu sigo. */
@Serializable
data class Relacao(
    val id: String,
    val arroba: String,
    val nome: String?,
    @SerialName("me_segue") val meSegue: Boolean,
    val aceito: Boolean,
)

@Serializable
data class PerfilZamigo(
    val arroba: String,
    val nome: String?,
    val minibio: String?,
    val foto: String?,
    val seguidores: Int,
    val seguindo: Int,
)

@Serializable
data class Comentario(
    val id: String,
    @SerialName("autor_id") val autorId: String,
    @SerialName("autor_arroba") val autorArroba: String,
    @SerialName("autor_nome") val autorNome: String?,
    val texto: String,
    @SerialName("criado_em") val criadoEm: String,
    @SerialName("posso_apagar") val possoApagar: Boolean,
)

@Serializable
data class Notificacao(
    val tipo: String,
    @SerialName("pessoa_id") val pessoaId: String,
    val arroba: String,
    val nome: String?,
    @SerialName("publicacao_id") val publicacaoId: String?,
    val detalhe: String?,
    @SerialName("criado_em") val criadoEm: String,
)

// ----- O que vai para a nuvem -----

@Serializable
private data class PublicacaoEnviada(
    val id: String,
    @SerialName("autor_id") val autorId: String,
    val tipo: String,
    @SerialName("nome_planta") val nomePlanta: String,
    val data: String,
    val foto: String?,
)

@Serializable
private data class SoFoto(val foto: String?)

@Serializable
private data class SoParticipa(val participa: Boolean)

/** Data e hora do banco ("2026-12-29T18:00:00.123+00:00") em milissegundos. */
fun millisDe(dataHora: String): Long = OffsetDateTime.parse(dataHora).toInstant().toEpochMilli()

/**
 * Tudo dos Zamigos: publicar, seguir, feed, curtidas, comentários e notificações.
 *
 * Quem decide o que cada pessoa pode ver é o banco (RLS em supabase/002_zamigos.sql), e não este código.
 * Publicar funciona sem internet, pela fila. O resto precisa de conexão.
 */
class ZamigosRepositorio(
    private val context: Context,
    private val supabase: SupabaseClient,
    private val sessao: SessaoLocal,
    private val perfil: PerfilLocal,
    private val banco: BancoLocal,
) {
    private val dao = banco.zamigosDao()
    private val fotosNuvem get() = supabase.storage.from("zamigos")
    private val pastaFotos = File(context.filesDir, "zamigos")

    /** As próprias publicações, por id, com curtidas e comentários. Aparecem no feed do Perfil. */
    private val _minhas = MutableStateFlow<Map<String, PublicacaoNuvem>>(emptyMap())
    val minhas: StateFlow<Map<String, PublicacaoNuvem>> = _minhas

    /** Seguidores, seguindo e pedidos. null enquanto não foi possível carregar. */
    private val _relacoes = MutableStateFlow<List<Relacao>?>(null)
    val relacoes: StateFlow<List<Relacao>?> = _relacoes

    /** Confere se a conta da nuvem está ativa e é a mesma do celular. Devolve o id dela. */
    private suspend fun conectar(): String {
        supabase.auth.awaitInitialization()
        val id = sessao.usuarioId ?: throw IllegalStateException(ENTRAR_DE_NOVO)
        if (supabase.auth.currentUserOrNull()?.id != id) throw IllegalStateException(ENTRAR_DE_NOVO)
        return id
    }

    // ----- Participar -----

    /** A pessoa leu o que os zamigos veem e aceitou. Só então o perfil vai para a nuvem. */
    suspend fun participar() {
        val eu = conectar()
        supabase.from("perfil").update({ set("participa", true) }) { filter { eq("id", eu) } }
        perfil.definirParticipa(eu, true)
        dao.pedirEnvio(EnvioPendente(EnvioPendente.PERFIL, eu, System.currentTimeMillis()))
        EnvioWorker.agendar(context)
    }

    /** Em um celular novo, descobre se a conta já participava. */
    suspend fun conferirParticipacao(): Boolean {
        val eu = conectar()
        val participa = supabase.from("perfil")
            .select(Columns.list("participa")) { filter { eq("id", eu) } }
            .decodeSingle<SoParticipa>().participa
        perfil.definirParticipa(eu, participa)
        return participa
    }

    /** Apaga da nuvem tudo o que foi compartilhado. O jardim continua no celular. */
    suspend fun sairDosZamigos() {
        val eu = conectar()
        // Primeiro para de enviar, para a fila não publicar algo de novo enquanto apagamos
        perfil.definirParticipa(eu, false)
        try {
            supabase.postgrest.rpc("sair_dos_zamigos")
            apagarFotosDaNuvem(eu)
        } catch (e: Exception) {
            perfil.definirParticipa(eu, true)
            throw e
        }
        dao.limparFila(eu)
        banco.plantaJardimDao().descompartilharTudo(eu)
        banco.registroDao().descompartilharTudo(eu)
        esquecerZamigos(eu)
    }

    /** Apaga a conta na nuvem e, se deu certo, o jardim desta conta neste celular. */
    suspend fun apagarConta() {
        val eu = conectar()
        apagarFotosDaNuvem(eu)
        supabase.postgrest.rpc("apagar_minha_conta")

        val plantas = banco.plantaJardimDao().listarTudoDoDono(eu)
        plantas.forEach { planta ->
            Fotos.apagar(planta.fotoCaminho)
            banco.registroDao().listarDaPlanta(planta.id).forEach { Fotos.apagar(it.fotoCaminho) }
        }
        banco.registroDao().apagarTudoDoDono(eu)
        banco.plantaJardimDao().apagarTudoDoDono(eu)
        Fotos.apagar(perfil.ler(eu).fotoCaminho)
        perfil.apagar(eu)
        dao.limparFila(eu)
        esquecerZamigos(eu)
    }

    /** Tira do celular o que veio de outras pessoas. Usado também ao sair da conta. */
    suspend fun esquecerZamigos(usuarioId: String) {
        dao.limparRecebidas(usuarioId)
        _minhas.value = emptyMap()
        _relacoes.value = null
        withContext(Dispatchers.IO) { pastaFotos.deleteRecursively() }
    }

    private suspend fun apagarFotosDaNuvem(eu: String) {
        // A listagem vem em partes, por isso repete até a pasta ficar vazia
        while (true) {
            val nomes = fotosNuvem.list(eu).map { "$eu/${it.name}" }
            if (nomes.isEmpty()) return
            fotosNuvem.delete(nomes)
        }
    }

    // ----- Enviar (chamado pelo EnvioWorker) -----

    suspend fun enviarPendentes() {
        val donoId = sessao.usuarioId ?: return
        if (!perfil.participa(donoId)) return
        val pendentes = dao.enviosPendentes(donoId)
        if (pendentes.isEmpty()) return
        val eu = conectar()

        // Um item com problema não impede o envio dos outros
        var falha: Exception? = null
        pendentes.forEach { envio ->
            try {
                if (envio.id == EnvioPendente.PERFIL) enviarPerfil(eu) else enviarPublicacao(eu, envio.id)
                dao.concluirEnvio(envio.id, eu, envio.pedidoEm)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                falha = e
            }
        }
        falha?.let { throw it }
    }

    private suspend fun enviarPerfil(eu: String) {
        val dados = perfil.ler(eu)
        val fotoAntiga = supabase.from("perfil")
            .select(Columns.list("foto")) { filter { eq("id", eu) } }.decodeSingle<SoFoto>().foto
        val foto = enviarFoto(eu, dados.fotoCaminho, fotoAntiga)
        supabase.from("perfil").update({
            set("nome", dados.nome.ifBlank { null })
            set("minibio", dados.minibio.ifBlank { null })
            set("foto", foto)
        }) { filter { eq("id", eu) } }
        if (fotoAntiga != null && fotoAntiga != foto) fotosNuvem.delete(fotoAntiga)
    }

    private suspend fun enviarPublicacao(eu: String, id: String) {
        val fotoAntiga = supabase.from("publicacao")
            .select(Columns.list("foto")) { filter { eq("id", id) } }.decodeSingleOrNull<SoFoto>()?.foto
        val nova = montarPublicacao(eu, id)
        if (nova == null) {
            // Foi apagado ou deixou de ser compartilhado
            if (fotoAntiga != null) fotosNuvem.delete(fotoAntiga)
            supabase.from("publicacao").delete { filter { eq("id", id) } }
            return
        }
        val foto = enviarFoto(eu, nova.foto, fotoAntiga)
        supabase.from("publicacao").upsert(nova.copy(foto = foto))
        if (fotoAntiga != null && fotoAntiga != foto) fotosNuvem.delete(fotoAntiga)
    }

    /** O que publicar de um registro ou planta. null se não existe mais ou não está compartilhado. */
    private suspend fun montarPublicacao(eu: String, id: String): PublicacaoEnviada? {
        val plantas = banco.plantaJardimDao()
        val registro = banco.registroDao().buscarPorId(id)
        if (registro != null) {
            val planta = plantas.buscarPorId(registro.plantaId)
            if (registro.apagado || !registro.compartilhado || planta == null || planta.apagado || planta.donoId != eu) return null
            // Só a ação, a data, o nome da planta e a foto. Sintomas e anotações ficam no celular.
            return PublicacaoEnviada(id, eu, registro.tipo, planta.nomePopular.take(200), registro.data.toString(), registro.fotoCaminho)
        }
        val planta = plantas.buscarPorId(id) ?: return null
        if (planta.apagado || !planta.compartilhado || planta.donoId != eu) return null
        val dia = Instant.ofEpochMilli(planta.criadoEm).atZone(ZoneId.systemDefault()).toLocalDate()
        return PublicacaoEnviada(id, eu, Feed.TIPO_PLANTA, planta.nomePopular.take(200), dia.toString(), planta.fotoCaminho)
    }

    /** Envia a foto do celular, se ainda não estiver na nuvem, e devolve o caminho dela lá. */
    private suspend fun enviarFoto(eu: String, caminhoLocal: String?, jaNaNuvem: String?): String? {
        val arquivo = caminhoLocal?.let(::File)?.takeIf { it.exists() } ?: return null
        val destino = "$eu/${arquivo.name}"
        if (destino != jaNaNuvem) {
            val bytes = withContext(Dispatchers.IO) { arquivo.readBytes() }
            fotosNuvem.upload(destino, bytes) {
                upsert = true
                // A pasta na nuvem só aceita WebP, então o tipo precisa ir certo
                contentType = ContentType("image", "webp")
            }
        }
        return destino
    }

    // ----- Linha do tempo -----

    suspend fun atualizarLinhaDoTempo() {
        val eu = conectar()
        val lista = buscarFeed(minhas = false)
        dao.trocarRecebidas(eu, lista.map { p ->
            PublicacaoRecebida(
                id = p.id, donoId = eu, autorId = p.autorId, autorArroba = p.autorArroba, autorNome = p.autorNome,
                autorFoto = p.autorFoto, tipo = p.tipo, nomePlanta = p.nomePlanta,
                dataDia = LocalDate.parse(p.data).toEpochDay(), foto = p.foto, criadoEm = millisDe(p.criadoEm),
                curtidas = p.curtidas, curti = p.curti, comentarios = p.comentarios,
            )
        })
        // Fotos que saíram do feed deixam de ocupar espaço no celular
        val usadas = lista.flatMap { listOfNotNull(it.foto, it.autorFoto) }.map(::nomeLocal).toSet()
        withContext(Dispatchers.IO) { pastaFotos.listFiles()?.filter { it.name !in usadas }?.forEach { it.delete() } }
    }

    /** Curtidas e comentários do que a própria pessoa compartilhou, e os números de seguidores. */
    suspend fun atualizarPerfil() {
        conectar()
        _minhas.value = buscarFeed(minhas = true).associateBy { it.id }
        atualizarRelacoes()
    }

    private suspend fun buscarFeed(minhas: Boolean): List<PublicacaoNuvem> =
        supabase.postgrest.rpc("feed", buildJsonObject { put("p_minhas", minhas) }).decodeList()

    /** Baixa uma foto compartilhada, uma vez só, e devolve o arquivo. null se não for possível. */
    suspend fun foto(caminho: String): File? = withContext(Dispatchers.IO) {
        val arquivo = File(pastaFotos, nomeLocal(caminho))
        if (arquivo.exists()) return@withContext arquivo
        try {
            conectar()
            val bytes = fotosNuvem.downloadAuthenticated(caminho)
            pastaFotos.mkdirs()
            // Grava com outro nome e depois renomeia, para nunca sobrar uma foto pela metade
            val temporario = File.createTempFile("baixando", null, pastaFotos)
            temporario.writeBytes(bytes)
            temporario.renameTo(arquivo)
            arquivo
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private fun nomeLocal(caminho: String) = caminho.replace('/', '_')

    // ----- Curtir e comentar -----

    suspend fun curtir(publicacaoId: String, curtir: Boolean) {
        val eu = conectar()
        if (curtir) {
            supabase.from("curtida").insert(buildJsonObject {
                put("publicacao_id", publicacaoId)
                put("autor_id", eu)
            })
        } else {
            supabase.from("curtida").delete {
                filter {
                    eq("publicacao_id", publicacaoId)
                    eq("autor_id", eu)
                }
            }
        }
        dao.marcarCurtida(publicacaoId, eu, curtir, if (curtir) 1 else -1)
    }

    suspend fun comentarios(publicacaoId: String): List<Comentario> {
        conectar()
        return supabase.postgrest
            .rpc("comentarios_da_publicacao", buildJsonObject { put("p_publicacao", publicacaoId) }).decodeList()
    }

    suspend fun comentar(publicacaoId: String, texto: String) {
        val eu = conectar()
        supabase.from("comentario").insert(buildJsonObject {
            put("publicacao_id", publicacaoId)
            put("autor_id", eu)
            put("texto", texto.trim())
        })
    }

    suspend fun apagarComentario(id: String) {
        conectar()
        supabase.from("comentario").delete { filter { eq("id", id) } }
    }

    // ----- Seguir -----

    /** Devolve a resposta em português, pronta para mostrar. */
    suspend fun pedirParaSeguir(arroba: String): String {
        conectar()
        val limpo = arroba.trim().removePrefix("@").lowercase()
        val resposta = supabase.postgrest
            .rpc("pedir_para_seguir", buildJsonObject { put("p_arroba", limpo) }).decodeAs<String>()
        atualizarRelacoes()
        return when (resposta) {
            "enviado" -> "Pedido enviado para @$limpo. Quando a pessoa aceitar, as atualizações dela aparecem aqui."
            "ja_existe" -> "Você já segue ou já pediu para seguir @$limpo."
            "voce_mesmo" -> "Este é o seu próprio @."
            "nao_participa" -> "Ative os Zamigos na Linha do tempo antes de seguir alguém."
            else -> "Não encontramos @$limpo. Confira o @ e se a pessoa já ativou os Zamigos."
        }
    }

    suspend fun atualizarRelacoes() {
        conectar()
        _relacoes.value = supabase.postgrest.rpc("minhas_relacoes").decodeList<Relacao>()
    }

    suspend fun aceitar(pessoaId: String) {
        conectar()
        supabase.postgrest.rpc("aceitar_pedido", buildJsonObject { put("p_seguidor", pessoaId) })
        atualizarRelacoes()
    }

    /** Recusa um pedido, remove um seguidor ([meSegue] = true) ou deixa de seguir ([meSegue] = false). */
    suspend fun desfazer(pessoaId: String, meSegue: Boolean) {
        val eu = conectar()
        supabase.from("seguir").delete {
            filter {
                eq("seguidor_id", if (meSegue) pessoaId else eu)
                eq("seguido_id", if (meSegue) eu else pessoaId)
            }
        }
        atualizarRelacoes()
    }

    suspend fun perfilDe(pessoaId: String): PerfilZamigo? {
        conectar()
        return supabase.postgrest.rpc("perfil_do_zamigo", buildJsonObject { put("p_id", pessoaId) })
            .decodeList<PerfilZamigo>().firstOrNull()
    }

    // ----- Notificações -----

    suspend fun notificacoes(): List<Notificacao> {
        conectar()
        return supabase.postgrest.rpc("notificacoes").decodeList()
    }

    companion object {
        const val ENTRAR_DE_NOVO = "Para usar os Zamigos, saia da conta em Configurações e entre de novo."
    }
}
