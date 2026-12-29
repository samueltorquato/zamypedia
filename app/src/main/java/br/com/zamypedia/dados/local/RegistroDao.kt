// Arquivo: app/src/main/java/br/com/zamypedia/dados/local/RegistroDao.kt
package br.com.zamypedia.dados.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Consultas da tabela de registros. */
@Dao
interface RegistroDao {

    /** Registros de uma planta, do mais recente para o mais antigo. */
    @Query("SELECT * FROM registro WHERE planta_id = :plantaId AND apagado = 0 ORDER BY data DESC, criado_em DESC")
    fun observarDaPlanta(plantaId: String): Flow<List<Registro>>

    /** Todos os registros das plantas (não excluídas) de uma pessoa. Usado pelo aviso diário. */
    @Query(
        """
        SELECT r.* FROM registro r
        INNER JOIN planta_jardim p ON p.id = r.planta_id
        WHERE p.dono_id = :donoId AND p.apagado = 0 AND r.apagado = 0
        """
    )
    suspend fun listarDoDono(donoId: String): List<Registro>

    /** O mesmo que [listarDoDono], mas avisando a tela quando algo muda. Usado pelo feed do perfil. */
    @Query(
        """
        SELECT r.* FROM registro r
        INNER JOIN planta_jardim p ON p.id = r.planta_id
        WHERE p.dono_id = :donoId AND p.apagado = 0 AND r.apagado = 0
        """
    )
    fun observarDoDono(donoId: String): Flow<List<Registro>>

    /** Todos os registros de uma planta, inclusive os apagados. Usado para apagar as fotos ao excluir a planta. */
    @Query("SELECT * FROM registro WHERE planta_id = :plantaId")
    suspend fun listarDaPlanta(plantaId: String): List<Registro>

    @Query("SELECT * FROM registro WHERE id = :id")
    suspend fun buscarPorId(id: String): Registro?

    @Upsert
    suspend fun salvar(registro: Registro)

    /** Usado ao sair dos Zamigos: nada mais fica marcado como compartilhado. */
    @Query(
        "UPDATE registro SET compartilhado = 0, alterado_em = :agora, pendente_envio = 1 " +
            "WHERE compartilhado = 1 AND planta_id IN (SELECT id FROM planta_jardim WHERE dono_id = :donoId)"
    )
    suspend fun descompartilharTudo(donoId: String, agora: Long)

    // ----- Cópia de segurança -----

    /** Registros que mudaram desde a última cópia, inclusive os apagados. */
    @Query(
        "SELECT * FROM registro WHERE pendente_envio = 1 AND planta_id IN (SELECT id FROM planta_jardim WHERE dono_id = :donoId) " +
            "ORDER BY alterado_em LIMIT :limite"
    )
    suspend fun listarPendentes(donoId: String, limite: Int): List<Registro>

    @Query("SELECT COUNT(*) FROM registro WHERE pendente_envio = 1 AND planta_id IN (SELECT id FROM planta_jardim WHERE dono_id = :donoId)")
    fun contarPendentes(donoId: String): Flow<Int>

    @Query("SELECT MIN(alterado_em) FROM registro WHERE pendente_envio = 1 AND planta_id IN (SELECT id FROM planta_jardim WHERE dono_id = :donoId)")
    fun pendenteMaisAntigo(donoId: String): Flow<Long?>

    /** Só marca se o registro não mudou de novo enquanto era enviado. */
    @Query("UPDATE registro SET pendente_envio = 0 WHERE id = :id AND alterado_em = :alteradoEm")
    suspend fun marcarEnviado(id: String, alteradoEm: Long)

    @Query("UPDATE registro SET pendente_envio = 1 WHERE planta_id IN (SELECT id FROM planta_jardim WHERE dono_id = :donoId)")
    suspend fun marcarTudoPendente(donoId: String)

    /** Apaga de verdade os registros da pessoa. Só ao apagar a conta, e antes de apagar as plantas. */
    @Query("DELETE FROM registro WHERE planta_id IN (SELECT id FROM planta_jardim WHERE dono_id = :donoId)")
    suspend fun apagarTudoDoDono(donoId: String)
}
