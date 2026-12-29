// Arquivo: app/src/main/java/br/com/zamypedia/dados/local/PerfilLocal.kt
package br.com.zamypedia.dados.local

import android.content.Context

/** Os dados do perfil que a pessoa pode alterar: nome, minibio e foto. */
data class DadosPerfil(val nome: String = "", val minibio: String = "", val fotoCaminho: String? = null)

/**
 * Guarda o perfil no celular, separado por conta (caso duas pessoas usem o mesmo aparelho).
 *
 * O perfil só vai para a nuvem se a pessoa aceitar participar dos Zamigos (LGPD). Sem isso,
 * só quem usa o celular vê.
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

    // ----- Zamigos -----

    /** A pessoa leu o que os zamigos veem e aceitou participar. Sem isso, nada do perfil vai para a nuvem. */
    fun participa(usuarioId: String): Boolean = prefs.getBoolean("participa_$usuarioId", false)

    fun definirParticipa(usuarioId: String, valor: Boolean) = prefs.edit().putBoolean("participa_$usuarioId", valor).apply()

    /** Hora da notificação mais nova já vista, para saber quando mostrar a bolinha no sino. */
    fun ultimaNotificacaoVista(usuarioId: String): Long = prefs.getLong("notificacao_$usuarioId", 0)

    fun definirUltimaNotificacaoVista(usuarioId: String, hora: Long) =
        prefs.edit().putLong("notificacao_$usuarioId", hora).apply()

    /** Apaga do celular tudo do perfil desta conta. Só ao apagar a conta. */
    fun apagar(usuarioId: String) {
        prefs.edit().apply {
            listOf("nome", "minibio", "foto", "participa", "notificacao").forEach { remove("${it}_$usuarioId") }
        }.apply()
    }

    companion object {
        /** Tamanho máximo da minibio, pedido no documento da usuária. */
        const val MINIBIO_MAXIMO = 150
        const val NOME_MAXIMO = 50
    }
}
