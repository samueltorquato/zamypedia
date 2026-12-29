// Arquivo: app/src/main/java/br/com/zamypedia/dados/nuvem/EnvioWorker.kt
package br.com.zamypedia.dados.nuvem

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import br.com.zamypedia.ZamypediaApp
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

/**
 * Envia para a nuvem o que está na fila dos Zamigos. O Android só roda esta tarefa quando há internet,
 * mesmo com o app fechado. Se algo falhar, tenta de novo mais tarde, com espera cada vez maior.
 */
class EnvioWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        (applicationContext as ZamypediaApp).zamigos.enviarPendentes()
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Só o tipo do erro: a mensagem completa do Supabase inclui a chave
        Log.w("EnvioWorker", "Falha ao enviar: ${e::class.simpleName}")
        // Depois de várias falhas para. A fila continua guardada e o envio volta ao abrir o app.
        if (runAttemptCount < TENTATIVAS) Result.retry() else Result.failure()
    }

    companion object {
        private const val NOME_TAREFA = "envio_zamigos"
        private const val TENTATIVAS = 8

        fun agendar(context: Context) {
            val pedido = OneTimeWorkRequestBuilder<EnvioWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            // Se um envio já estiver rodando, este entra depois dele, para nada ficar para trás
            WorkManager.getInstance(context)
                .enqueueUniqueWork(NOME_TAREFA, ExistingWorkPolicy.APPEND_OR_REPLACE, pedido)
        }
    }
}
