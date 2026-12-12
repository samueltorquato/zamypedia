// Arquivo: app/src/main/java/br/com/zamypedia/dados/local/PerfilLocal.kt
package br.com.zamypedia.dados.local

import android.content.Context

/** Os dados do perfil que a pessoa pode alterar: nome, minibio e foto. */
data class DadosPerfil(val nome: String = "", val minibio: String = "", val fotoCaminho: String? = null)

/**
 * Guarda o perfil no celular, separado por conta (caso duas pessoas usem o mesmo aparelho).
 *
 * Por enquanto o perfil NÃO vai para a nuvem: só quem usa o celular vê. Quando o perfil
 * público chegar (Fase 2), estes dados passam a ser enviados ao Supabase, e a pessoa
 * precisa saber disso antes (LGPD).
 */
class PerfilLocal(context: Context) {
    private val prefs = context.getSharedPreferences("perfil", Context.MODE_PRIVATE)

    fun ler(usuarioId: String) = DadosPerfil(
        nome = prefs.getString("nome_$usuarioId", "").orEmpty(),
        minibio = prefs.getString("minibio_$usuarioId", "").orEmpty(),
        fotoCaminho = prefs.getString("foto_$usuarioId", null),
    )

    fun salvar(usuarioId: String, dados: DadosPerfil) {
        prefs.edit()
            .putString("nome_$usuarioId", dados.nome.trim())
            .putString("minibio_$usuarioId", dados.minibio.trim().take(MINIBIO_MAXIMO))
            .putString("foto_$usuarioId", dados.fotoCaminho)
            .apply()
    }

    companion object {
        /** Tamanho máximo da minibio, pedido no documento da usuária. */
        const val MINIBIO_MAXIMO = 150
        const val NOME_MAXIMO = 50
    }
}
