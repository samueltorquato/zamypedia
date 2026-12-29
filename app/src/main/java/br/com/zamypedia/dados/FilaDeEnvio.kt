// Arquivo: app/src/main/java/br/com/zamypedia/dados/FilaDeEnvio.kt
package br.com.zamypedia.dados

import android.content.Context
import br.com.zamypedia.dados.local.EnvioPendente
import br.com.zamypedia.dados.local.PreferenciasCopia
import br.com.zamypedia.dados.local.SessaoLocal
import br.com.zamypedia.dados.local.ZamigosDao
import br.com.zamypedia.dados.nuvem.CopiaWorker
import br.com.zamypedia.dados.nuvem.EnvioWorker

/** Anota o que mudou, para os zamigos e para a cópia de segurança, e pede ao Android para enviar quando houver internet. */
class FilaDeEnvio(
    private val context: Context,
    private val dao: ZamigosDao,
    private val sessao: SessaoLocal,
    private val copia: PreferenciasCopia,
) {
    /** Uma planta ou um registro mudou. O que falta copiar está marcado no próprio banco. */
    fun copiarJardim() {
        val donoId = sessao.usuarioId ?: return
        if (copia.ligada(donoId) && copia.avisoMostrado(donoId)) CopiaWorker.agendar(context, copia.soWifi(donoId))
    }

    /** O perfil ou os lembretes mudaram. Eles não ficam no banco, por isso têm uma marca própria. */
    fun copiarPerfil() {
        copia.marcarPerfilAlterado(sessao.usuarioId ?: return)
        copiarJardim()
    }

    /** Algo compartilhado com os zamigos mudou. */
    suspend fun pedirEnvio(id: String) {
        val donoId = sessao.usuarioId ?: return
        dao.pedirEnvio(EnvioPendente(id, donoId, System.currentTimeMillis()))
        EnvioWorker.agendar(context)
    }
}
