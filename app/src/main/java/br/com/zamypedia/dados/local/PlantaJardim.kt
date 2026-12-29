// Arquivo: app/src/main/java/br/com/zamypedia/dados/local/PlantaJardim.kt
package br.com.zamypedia.dados.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Uma planta do Meu Jardim, como fica guardada no banco do aparelho.
 *
 * As colunas alterado_em, apagado e pendente_envio servem para a cópia de segurança (ver CopiaRepositorio).
 *
 * @Serializable: a planta vai para a cópia em JSON, com os nomes destes campos em Kotlin. NÃO os renomeie,
 * e dê um valor padrão a todo campo novo, senão as cópias antigas deixam de ser lidas.
 *
 * Campos de várias escolhas (solo, cobertura) guardam as opções juntas num texto,
 * no formato de Opcoes.juntar, por exemplo "Areia | Perlita".
 */
@Serializable
@Entity(tableName = "planta_jardim")
data class PlantaJardim(
    // Identificador criado no próprio aparelho (UUID), assim dois celulares nunca geram o mesmo id
    @PrimaryKey val id: String,
    @ColumnInfo(name = "dono_id") val donoId: String,
    @ColumnInfo(name = "nome_popular") val nomePopular: String,
    @ColumnInfo(name = "nome_cientifico") val nomeCientifico: String?,
    // Guardamos o nome do Vinculo (TENHO, JA_TIVE ou QUERO_TER) como texto
    @ColumnInfo(name = "vinculo") val vinculo: String,
    // Caminho do arquivo .webp já comprimido, dentro da pasta privada do app
    @ColumnInfo(name = "foto_caminho") val fotoCaminho: String?,
    // Datas em milissegundos desde 1970 (formato padrão do Android)
    @ColumnInfo(name = "criado_em") val criadoEm: Long,
    @ColumnInfo(name = "alterado_em") val alteradoEm: Long,
    @ColumnInfo(name = "apagado") val apagado: Boolean = false,
    @ColumnInfo(name = "pendente_envio") val pendenteEnvio: Boolean = true,

    // ----- Aba Informações: hierarquia taxonômica (versão 3 do banco). Todos opcionais. -----
    @ColumnInfo(name = "reino") val reino: String? = null,
    @ColumnInfo(name = "filo") val filo: String? = null,
    @ColumnInfo(name = "classe") val classe: String? = null,
    @ColumnInfo(name = "ordem") val ordem: String? = null,
    @ColumnInfo(name = "familia") val familia: String? = null,
    @ColumnInfo(name = "subfamilia") val subfamilia: String? = null,
    @ColumnInfo(name = "genero") val genero: String? = null,
    @ColumnInfo(name = "especie") val especie: String? = null,

    // ----- Aba Informações: escolhas das listas de Opcoes -----
    @ColumnInfo(name = "luz") val luz: String? = null,             // uma opção de Opcoes.LUZ
    @ColumnInfo(name = "tipo_vaso") val tipoVaso: String? = null,  // uma opção de Opcoes.VASOS
    @ColumnInfo(name = "drenagem") val drenagem: String? = null,   // uma opção de Opcoes.DRENAGEM
    @ColumnInfo(name = "solo") val solo: String? = null,           // várias de Opcoes.SOLO
    @ColumnInfo(name = "cobertura") val cobertura: String? = null, // várias de Opcoes.COBERTURA
    // Texto livre. Recebeu, na migração para a versão 3, o que estava escrito nas caixas de texto antigas.
    @ColumnInfo(name = "anotacoes") val anotacoes: String? = null,

    // ----- Aba História: desde quando está em casa e quando morreu (mês e dia podem ficar vazios) -----
    @ColumnInfo(name = "desde_ano") val desdeAno: Int? = null,
    @ColumnInfo(name = "desde_mes") val desdeMes: Int? = null,
    @ColumnInfo(name = "desde_dia") val desdeDia: Int? = null,
    @ColumnInfo(name = "morte_ano") val morteAno: Int? = null,
    @ColumnInfo(name = "morte_mes") val morteMes: Int? = null,
    @ColumnInfo(name = "morte_dia") val morteDia: Int? = null,
    @ColumnInfo(name = "motivo_morte") val motivoMorte: String? = null,

    // ----- Aba Cuidados: situação de floração. ESTA_FLORINDO, ESTA_FLORIDA, JA_FLORESCEU ou NUNCA (ver enum Floracao) -----
    @ColumnInfo(name = "floracao") val floracao: String? = null,

    // Versão 4 do banco: a pessoa escolheu compartilhar com os zamigos. Começa sempre desligado.
    @ColumnInfo(name = "compartilhado", defaultValue = "0") val compartilhado: Boolean = false,
) {
    val vinculoEnum: Vinculo get() = Vinculo.deTexto(vinculo)
    val floracaoEnum: Floracao? get() = Floracao.entries.firstOrNull { it.name == floracao }

    /** Planta que morreu, ou que a pessoa não tem mais, não gera lembrete de cuidado. */
    val recebeLembrete: Boolean get() = morteAno == null && vinculoEnum != Vinculo.JA_TIVE
}

/** Situação de floração, mostrada na aba Cuidados. */
enum class Floracao(val rotulo: String) {
    ESTA_FLORINDO("Está florindo"), // botões começando a abrir
    ESTA_FLORIDA("Está florida"),   // flores abertas
    JA_FLORESCEU("Já floresceu"),
    NUNCA("Nunca floresceu"),
}

/** As três opções de vínculo do PDF de requisitos, cada uma com sua cor de tag. */
enum class Vinculo(val rotulo: String, val corHex: Long) {
    TENHO("Tenho", 0xFF6F7F5F),      // Verde Oliva
    JA_TIVE("Já tive", 0xFFB08D57),  // Dourado, combina com o Champagne
    QUERO_TER("Quero ter", 0xFF7C9BB0); // Azul acinzentado, para contrastar com os verdes

    companion object {
        fun deTexto(texto: String): Vinculo = entries.firstOrNull { it.name == texto } ?: TENHO
    }
}
