// Arquivo: app/src/main/java/br/com/zamypedia/dados/FilaDeEnvio.kt
package br.com.zamypedia.dados

import android.content.Context
import br.com.zamypedia.dados.local.EnvioPendente
import br.com.zamypedia.dados.local.SessaoLocal
import br.com.zamypedia.dados.local.ZamigosDao
import br.com.zamypedia.dados.nuvem.EnvioWorker

/** Anota o que mudou para os zamigos e pede ao Android para enviar quando houver internet. */
class FilaDeEnvio(
    private val context: Context,
    private val dao: ZamigosDao,
    private val sessao: SessaoLocal,
) {
    suspend fun pedirEnvio(id: String) {
        val donoId = sessao.usuarioId ?: return
        dao.pedirEnvio(EnvioPendente(id, donoId, System.currentTimeMillis()))
        EnvioWorker.agendar(context)
    }
}
