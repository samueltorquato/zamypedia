// Arquivo: app/src/main/java/br/com/zamypedia/dados/Feed.kt
package br.com.zamypedia.dados

import br.com.zamypedia.dados.local.PlantaJardim
import br.com.zamypedia.dados.local.Registro
import br.com.zamypedia.dados.local.TipoRegistro
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Uma atualização do feed: "Reguei", a planta, a data e a foto (se houver). */
data class Atualizacao(
    val id: String,
    val plantaId: String,
    val nomePlanta: String,
    val acao: String,
    val data: LocalDate,
    val fotoCaminho: String?,
    // Hora em que foi anotada, para desempatar atualizações do mesmo dia
    val criadoEm: Long,
    // O id usado na nuvem (o do registro ou o da planta) e se está compartilhada com os zamigos
    val idNuvem: String,
    val compartilhada: Boolean,
)

/**
 * Monta o feed a partir do que já está no banco: cada registro da aba Cuidados
 * e a data em que cada planta foi adicionada. Nada novo é guardado.
 */
object Feed {
    /** Tipo usado na nuvem para "planta nova". Os outros tipos são os de TipoRegistro. */
    const val TIPO_PLANTA = "PLANTA"

    /** O texto da ação. Um tipo desconhecido pode vir de um zamigo com uma versão mais nova do app. */
    fun acaoDe(tipo: String): String {
        if (tipo == TIPO_PLANTA) return "🌿 Adicionei ao meu jardim"
        val registro = TipoRegistro.entries.firstOrNull { it.name == tipo } ?: return "🌱 Cuidei do jardim"
        return "${registro.emoji} ${registro.feito}"
    }

    fun montar(
        plantas: List<PlantaJardim>,
        registros: List<Registro>,
        fuso: ZoneId = ZoneId.systemDefault(),
    ): List<Atualizacao> {
        val porId = plantas.associateBy { it.id }

        val adicoes = plantas.map { p ->
            Atualizacao(
                id = "planta-${p.id}",
                plantaId = p.id,
                nomePlanta = p.nomePopular,
                acao = acaoDe(TIPO_PLANTA),
                data = Instant.ofEpochMilli(p.criadoEm).atZone(fuso).toLocalDate(),
                fotoCaminho = p.fotoCaminho,
                criadoEm = p.criadoEm,
                idNuvem = p.id,
                compartilhada = p.compartilhado,
            )
        }
        val cuidados = registros.mapNotNull { r ->
            val planta = porId[r.plantaId] ?: return@mapNotNull null
            val tipo = r.tipoEnum ?: return@mapNotNull null
            Atualizacao(
                id = r.id,
                plantaId = planta.id,
                nomePlanta = planta.nomePopular,
                acao = acaoDe(tipo.name),
                data = r.data,
                // Sem foto no registro, mostra a foto da planta
                fotoCaminho = r.fotoCaminho ?: planta.fotoCaminho,
                criadoEm = r.criadoEm,
                idNuvem = r.id,
                compartilhada = r.compartilhado,
            )
        }
        return (adicoes + cuidados).sortedWith(
            compareByDescending<Atualizacao> { it.data }.thenByDescending { it.criadoEm }
        )
    }
}
