// Arquivo: app/src/main/java/br/com/zamypedia/dados/nuvem/Supabase.kt
package br.com.zamypedia.dados.nuvem

import br.com.zamypedia.BuildConfig
import br.com.zamypedia.dados.local.SessaoLocal
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

/**
 * Cria a conexão com o Supabase.
 *
 * O endereço e a chave vêm do local.properties (ver local.properties.exemplo).
 * A chave usada é a "anon public": pode ficar no app porque quem protege os dados
 * são as regras de segurança (RLS) criadas pelos scripts da pasta supabase.
 */
object Supabase {
    fun criarCliente(): SupabaseClient {
        val url = BuildConfig.SUPABASE_URL.trim().removeSuffix("/").removeSuffix("/rest/v1")
        val chave = BuildConfig.SUPABASE_ANON_KEY.trim()
        // Avisa claramente quando o local.properties não foi preenchido (ou o app não foi recompilado depois)
        if (!url.startsWith("https://") || chave.isEmpty()) {
            throw IllegalStateException(
                "Supabase não configurado. Confira supabase.url e supabase.chave_publica no local.properties e rode o app de novo."
            )
        }
        return createSupabaseClient(supabaseUrl = url, supabaseKey = chave) {
            install(Auth)
            install(Postgrest)
            install(Storage) // fotos dos zamigos e da cópia de segurança
        }
    }
}

const val ENTRAR_DE_NOVO =
    "Seu acesso à nuvem expirou. Saia da conta em Configurações e entre de novo. O jardim continua neste celular."

/** Confere se a conta da nuvem está ativa e é a mesma do celular. Devolve o id dela. */
suspend fun SupabaseClient.conectar(sessao: SessaoLocal): String {
    auth.awaitInitialization()
    val id = sessao.usuarioId ?: throw IllegalStateException(ENTRAR_DE_NOVO)
    if (auth.currentUserOrNull()?.id != id) throw IllegalStateException(ENTRAR_DE_NOVO)
    return id
}
