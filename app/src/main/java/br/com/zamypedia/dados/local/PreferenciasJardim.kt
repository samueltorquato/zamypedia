// Arquivo: app/src/main/java/br/com/zamypedia/dados/local/PreferenciasJardim.kt
package br.com.zamypedia.dados.local

import android.content.Context

/** Escolhas da tela Meu Jardim que o app lembra entre uma abertura e outra. Guardado só no celular. */
class PreferenciasJardim(context: Context) {
    private val prefs = context.getSharedPreferences("jardim", Context.MODE_PRIVATE)

    /** Nome da última ordenação escolhida (ver enum Ordenacao), ou null se nunca escolheu. */
    var ordenacao: String?
        get() = prefs.getString("ordenacao", null)
        set(valor) = prefs.edit().putString("ordenacao", valor).apply()
}
