// Arquivo: app/src/main/java/br/com/zamypedia/dados/local/PlantaJardimDao.kt
package br.com.zamypedia.dados.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Consultas ao banco local. "Flow" faz a tela se atualizar sozinha quando os dados mudam. */
@Dao
interface PlantaJardimDao {

    @Query("SELECT * FROM planta_jardim WHERE dono_id = :donoId AND apagado = 0")
    fun observarDoDono(donoId: String): Flow<List<PlantaJardim>>

    @Query("SELECT * FROM planta_jardim WHERE id = :id AND apagado = 0")
    fun observarPorId(id: String): Flow<PlantaJardim?>

    @Query("SELECT * FROM planta_jardim WHERE dono_id = :donoId AND apagado = 0")
    suspend fun listarDoDono(donoId: String): List<PlantaJardim>

    @Query("SELECT * FROM planta_jardim WHERE id = :id")
    suspend fun buscarPorId(id: String): PlantaJardim?

    /** Insere uma planta nova ou substitui a existente com o mesmo id. */
    @Upsert
    suspend fun salvar(planta: PlantaJardim)

    /** Usado ao sair dos Zamigos: nada mais fica marcado como compartilhado. */
    @Query("UPDATE planta_jardim SET compartilhado = 0, alterado_em = :agora, pendente_envio = 1 WHERE dono_id = :donoId AND compartilhado = 1")
    suspend fun descompartilharTudo(donoId: String, agora: Long)

    // ----- Cópia de segurança -----

    /** Plantas que mudaram desde a última cópia, inclusive as excluídas. */
    @Query("SELECT * FROM planta_jardim WHERE dono_id = :donoId AND pendente_envio = 1 ORDER BY alterado_em LIMIT :limite")
    suspend fun listarPendentes(donoId: String, limite: Int): List<PlantaJardim>

    @Query("SELECT COUNT(*) FROM planta_jardim WHERE dono_id = :donoId AND pendente_envio = 1")
    fun contarPendentes(donoId: String): Flow<Int>

    @Query("SELECT MIN(alterado_em) FROM planta_jardim WHERE dono_id = :donoId AND pendente_envio = 1")
    fun pendenteMaisAntiga(donoId: String): Flow<Long?>

    /** Só marca se a planta não mudou de novo enquanto era enviada. */
    @Query("UPDATE planta_jardim SET pendente_envio = 0 WHERE id = :id AND alterado_em = :alteradoEm")
    suspend fun marcarEnviada(id: String, alteradoEm: Long)

    @Query("UPDATE planta_jardim SET pendente_envio = 1 WHERE dono_id = :donoId")
    suspend fun marcarTudoPendente(donoId: String)

    /** Todas as plantas da pessoa, inclusive as excluídas. Usado ao apagar a conta. */
    @Query("SELECT * FROM planta_jardim WHERE dono_id = :donoId")
    suspend fun listarTudoDoDono(donoId: String): List<PlantaJardim>

    /** Apaga de verdade as plantas da pessoa. Só ao apagar a conta. */
    @Query("DELETE FROM planta_jardim WHERE dono_id = :donoId")
    suspend fun apagarTudoDoDono(donoId: String)
}
