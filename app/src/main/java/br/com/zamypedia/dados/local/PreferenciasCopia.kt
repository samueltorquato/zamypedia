// Arquivo: app/src/main/java/br/com/zamypedia/dados/local/PreferenciasCopia.kt
package br.com.zamypedia.dados.local

import android.content.Context

/** Situação da cópia de segurança neste celular, separada por conta. */
class PreferenciasCopia(context: Context) {
    private val prefs = context.getSharedPreferences("copia", Context.MODE_PRIVATE)

    /** Começa ligada para todos (decidido em 29/12/2026). A pessoa desliga em Configurações. */
    fun ligada(id: String) = prefs.getBoolean("ligada_$id", true)
    fun definirLigada(id: String, valor: Boolean) = prefs.edit().putBoolean("ligada_$id", valor).apply()

    /** O aviso que explica a cópia já apareceu. Nada é enviado antes disso. */
    fun avisoMostrado(id: String) = prefs.getBoolean("aviso_$id", false)
    fun marcarAvisoMostrado(id: String) = prefs.edit().putBoolean("aviso_$id", true).apply()

    /**
     * Já sabemos se existe na nuvem algo que falta neste celular, e a pessoa já decidiu o que fazer.
     * Antes disso nada é enviado, para um celular novo e vazio não mexer na cópia.
     */
    fun conferida(id: String) = prefs.getBoolean("conferida_$id", false)
    fun definirConferida(id: String, valor: Boolean) = prefs.edit().putBoolean("conferida_$id", valor).apply()

    /** Enviar só pelo Wi-Fi, para não gastar os dados móveis. */
    fun soWifi(id: String) = prefs.getBoolean("so_wifi_$id", false)
    fun definirSoWifi(id: String, valor: Boolean) = prefs.edit().putBoolean("so_wifi_$id", valor).apply()

    /** Hora da última cópia completa, ou 0 se nunca terminou uma. */
    fun ultima(id: String) = prefs.getLong("ultima_$id", 0)

    /** Quando a cópia passou a valer neste celular. Serve para avisar se ela nunca der certo. */
    fun desde(id: String): Long {
        val salvo = prefs.getLong("desde_$id", 0)
        if (salvo != 0L) return salvo
        return System.currentTimeMillis().also { prefs.edit().putLong("desde_$id", it).apply() }
    }

    /** Última falha, em português, para mostrar na tela da cópia. null se a última tentativa deu certo. */
    fun erro(id: String): String? = prefs.getString("erro_$id", null)
    fun definirErro(id: String, erro: String?) = prefs.edit().putString("erro_$id", erro).apply()

    fun concluir(id: String) = prefs.edit().putLong("ultima_$id", System.currentTimeMillis()).remove("erro_$id").apply()

    // ----- Perfil e lembretes não ficam no banco, por isso a marca de "falta enviar" deles fica aqui -----

    fun perfilAlteradoEm(id: String) = prefs.getLong("perfil_alterado_$id", 1)
    fun perfilPendente(id: String) = perfilAlteradoEm(id) != prefs.getLong("perfil_enviado_$id", 0)
    fun marcarPerfilAlterado(id: String) =
        prefs.edit().putLong("perfil_alterado_$id", System.currentTimeMillis()).apply()
    fun marcarPerfilEnviado(id: String, alteradoEm: Long) = prefs.edit().putLong("perfil_enviado_$id", alteradoEm).apply()
    fun marcarPerfilRestaurado(id: String, alteradoEm: Long) =
        prefs.edit().putLong("perfil_alterado_$id", alteradoEm).putLong("perfil_enviado_$id", alteradoEm).apply()

    /** A cópia foi apagada da nuvem: se for ligada de novo, tudo precisa ir outra vez. */
    fun esquecerEnvios(id: String) =
        prefs.edit().remove("ultima_$id").remove("perfil_enviado_$id").remove("erro_$id").remove("desde_$id").apply()

    /** Só ao apagar a conta. */
    fun apagar(id: String) {
        prefs.edit().apply { prefs.all.keys.filter { it.endsWith("_$id") }.forEach(::remove) }.apply()
    }
}
