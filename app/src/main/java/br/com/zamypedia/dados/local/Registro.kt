// Arquivo: app/src/main/java/br/com/zamypedia/dados/local/Registro.kt
package br.com.zamypedia.dados.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * Um registro da aba Cuidados: um cuidado, uma floração, uma doença, uma praga ou um tratamento.
 * Exemplo: "Reguei a Jiboia em 21/11/2026, rega por imersão, com foto".
 *
 * @Serializable: vai para a cópia de segurança em JSON. NÃO renomeie os campos (ver PlantaJardim).
 */
@Serializable
@Entity(tableName = "registro", indices = [Index("planta_id")])
data class Registro(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "planta_id") val plantaId: String,
    // Nome do TipoRegistro (REGA, ADUBACAO, ...)
    @ColumnInfo(name = "tipo") val tipo: String,
    // Dia do registro, guardado como número de dias desde 01/01/1970 (formato do LocalDate.toEpochDay)
    @ColumnInfo(name = "data") val dataDia: Long,
    @ColumnInfo(name = "criado_em") val criadoEm: Long,
    @ColumnInfo(name = "alterado_em") val alteradoEm: Long,
    @ColumnInfo(name = "apagado") val apagado: Boolean = false,
    @ColumnInfo(name = "pendente_envio") val pendenteEnvio: Boolean = true,

    // ----- Detalhes do registro (versão 3 do banco). Todos opcionais. -----
    // Foto opcional, comprimida como as fotos das plantas
    @ColumnInfo(name = "foto_caminho") val fotoCaminho: String? = null,
    // Opções marcadas (tipo de rega, nutrientes, tipo de vaso, sintomas, pragas), no formato de Opcoes.juntar
    @ColumnInfo(name = "opcoes") val opcoes: String? = null,
    // Título do "Como tratei"
    @ColumnInfo(name = "titulo") val titulo: String? = null,
    // Texto livre: outros nutrientes, descrição do tratamento, observações
    @ColumnInfo(name = "texto") val texto: String? = null,

    // Versão 4 do banco: a pessoa escolheu compartilhar com os zamigos. Começa sempre desligado.
    @ColumnInfo(name = "compartilhado", defaultValue = "0") val compartilhado: Boolean = false,
) {
    val data: LocalDate get() = LocalDate.ofEpochDay(dataDia)
    val tipoEnum: TipoRegistro? get() = TipoRegistro.entries.firstOrNull { it.name == tipo }
}

/**
 * Tipos de registro. Os que têm [cuidado] = true geram lembretes e aparecem nas Configurações.
 * [feito] é o texto do botão ("Reguei"), [aFazer] é o texto do lembrete ("Regar").
 * Todos, menos a floração, aparecem como botões na aba Cuidados.
 */
enum class TipoRegistro(val feito: String, val aFazer: String, val emoji: String, val cuidado: Boolean) {
    REGA("Reguei", "Regar", "💧", true),
    ADUBACAO("Adubei", "Adubar", "🌱", true),
    PODA("Podei", "Podar", "✂️", true),
    TROCA_VASO("Troquei de vaso", "Trocar de vaso", "🪴", true),
    LIMPEZA("Limpei as folhas", "Limpar as folhas", "🍃", true),
    FLORACAO("Floresceu", "", "🌸", false),
    DOENCA("Identifiquei uma doença", "", "🩺", false),
    PRAGA("Identifiquei uma praga", "", "🐛", false),
    TRATAMENTO("Como tratei", "", "💊", false);

    companion object {
        /** Tipos que geram lembrete. */
        val cuidados: List<TipoRegistro> get() = entries.filter { it.cuidado }

        /** Botões da aba Cuidados. A floração tem um botão próprio, na seção Floração. */
        val botoes: List<TipoRegistro> get() = entries.filter { it != FLORACAO }
    }
}
