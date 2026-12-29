// Arquivo: app/src/main/java/br/com/zamypedia/dados/local/Zamigos.kt
package br.com.zamypedia.dados.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Fila do que precisa ir para a nuvem quando houver internet.
 * [id] é o de um registro, o de uma planta, ou [PERFIL]. A fila não guarda o que fazer: na hora do envio,
 * o app olha como o item está. Se ainda existe e está compartilhado, publica. Senão, tira da nuvem.
 */
@Entity(tableName = "envio_pendente", primaryKeys = ["id", "dono_id"])
data class EnvioPendente(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "dono_id") val donoId: String,
    @ColumnInfo(name = "pedido_em") val pedidoEm: Long,
) {
    companion object {
        const val PERFIL = "perfil"
    }
}

/** Cópia de uma publicação de um zamigo, para ler a Linha do tempo sem internet. */
@Entity(tableName = "publicacao_recebida", primaryKeys = ["id", "dono_id"])
data class PublicacaoRecebida(
    @ColumnInfo(name = "id") val id: String,
    // De quem é esta linha do tempo (a conta logada no celular)
    @ColumnInfo(name = "dono_id") val donoId: String,
    @ColumnInfo(name = "autor_id") val autorId: String,
    @ColumnInfo(name = "autor_arroba") val autorArroba: String,
    @ColumnInfo(name = "autor_nome") val autorNome: String?,
    // Fotos: caminho dentro da pasta privada do Supabase, e não um arquivo do celular
    @ColumnInfo(name = "autor_foto") val autorFoto: String?,
    @ColumnInfo(name = "tipo") val tipo: String,
    @ColumnInfo(name = "nome_planta") val nomePlanta: String,
    @ColumnInfo(name = "data") val dataDia: Long,
    @ColumnInfo(name = "foto") val foto: String?,
    @ColumnInfo(name = "criado_em") val criadoEm: Long,
    @ColumnInfo(name = "curtidas") val curtidas: Int,
    @ColumnInfo(name = "curti") val curti: Boolean,
    @ColumnInfo(name = "comentarios") val comentarios: Int,
)

@Dao
interface ZamigosDao {
    // ----- Fila de envio -----

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun pedirEnvio(envio: EnvioPendente)

    @Query("SELECT * FROM envio_pendente WHERE dono_id = :donoId ORDER BY pedido_em")
    suspend fun enviosPendentes(donoId: String): List<EnvioPendente>

    /** Só tira da fila se ninguém pediu o envio de novo enquanto este acontecia. */
    @Query("DELETE FROM envio_pendente WHERE id = :id AND dono_id = :donoId AND pedido_em = :pedidoEm")
    suspend fun concluirEnvio(id: String, donoId: String, pedidoEm: Long)

    @Query("DELETE FROM envio_pendente WHERE dono_id = :donoId")
    suspend fun limparFila(donoId: String)

    // ----- Linha do tempo -----

    @Query("SELECT * FROM publicacao_recebida WHERE dono_id = :donoId ORDER BY criado_em DESC")
    fun observarRecebidas(donoId: String): Flow<List<PublicacaoRecebida>>

    @Query("DELETE FROM publicacao_recebida WHERE dono_id = :donoId")
    suspend fun limparRecebidas(donoId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserirRecebidas(lista: List<PublicacaoRecebida>)

    /** Troca tudo de uma vez: o que um zamigo parou de compartilhar também some do celular. */
    @Transaction
    suspend fun trocarRecebidas(donoId: String, lista: List<PublicacaoRecebida>) {
        limparRecebidas(donoId)
        inserirRecebidas(lista)
    }

    @Query("UPDATE publicacao_recebida SET curti = :curti, curtidas = curtidas + :soma WHERE id = :id AND dono_id = :donoId")
    suspend fun marcarCurtida(id: String, donoId: String, curti: Boolean, soma: Int)
}
