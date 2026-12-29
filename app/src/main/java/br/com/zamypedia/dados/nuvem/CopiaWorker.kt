// Arquivo: app/src/main/java/br/com/zamypedia/dados/nuvem/CopiaWorker.kt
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
 * Atualiza a cópia de segurança em segundo plano. O Android só roda esta tarefa quando há internet
 * (ou Wi-Fi, se a pessoa escolheu), mesmo com o app fechado.
 */
class CopiaWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        (applicationContext as ZamypediaApp).copia.enviarPendentes()
        Result.success()
    } catch (e: CancellationException) {
        throw e // o Android interrompeu. O que já foi enviado fica marcado, e o resto continua depois.
    } catch (e: Exception) {
        // Só o tipo do erro: a mensagem completa do Supabase inclui a chave
        Log.w("CopiaWorker", "Falha na cópia: ${e::class.simpleName}")
        if (runAttemptCount < TENTATIVAS) Result.retry() else Result.failure()
    }

    companion object {
        private const val NOME_TAREFA = "copia_do_jardim"
        private const val TENTATIVAS = 8

        /** [recomecar] = true troca a tarefa que estiver esperando, por exemplo quando muda a escolha do Wi-Fi. */
        fun agendar(context: Context, soWifi: Boolean, recomecar: Boolean = false) {
            val rede = if (soWifi) NetworkType.UNMETERED else NetworkType.CONNECTED
            val pedido = OneTimeWorkRequestBuilder<CopiaWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(rede).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                NOME_TAREFA,
                // Se uma cópia já estiver rodando, esta entra depois dela, para nada ficar para trás
                if (recomecar) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.APPEND_OR_REPLACE,
                pedido,
            )
        }

        fun cancelar(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(NOME_TAREFA)
        }
    }
}
