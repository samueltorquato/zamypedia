// Arquivo: app/src/test/java/br/com/zamypedia/dados/FeedTest.kt
package br.com.zamypedia.dados

import br.com.zamypedia.dados.local.PlantaJardim
import br.com.zamypedia.dados.local.Registro
import br.com.zamypedia.dados.local.Vinculo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/** Testes do feed do perfil e da regra de quais plantas recebem lembrete. */
class FeedTest {

    private fun dia(texto: String) = LocalDate.parse(texto)
    private fun millis(texto: String) = dia(texto).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun planta(id: String, criada: String, foto: String? = null, vinculo: Vinculo = Vinculo.TENHO, morteAno: Int? = null) =
        PlantaJardim(
            id = id, donoId = "eu", nomePopular = "Planta $id", nomeCientifico = null, vinculo = vinculo.name,
            fotoCaminho = foto, criadoEm = millis(criada), alteradoEm = 0, morteAno = morteAno,
        )

    private fun registro(id: String, plantaId: String, tipo: String, data: String, criadoEm: Long = 0, foto: String? = null) =
        Registro(
            id = id, plantaId = plantaId, tipo = tipo, dataDia = dia(data).toEpochDay(),
            criadoEm = criadoEm, alteradoEm = 0, fotoCaminho = foto,
        )

    @Test
    fun `mostra registros e plantas novas, do mais recente para o mais antigo`() {
        val feed = Feed.montar(
            listOf(planta("a", "2026-12-01")),
            listOf(
                registro("r1", "a", "REGA", "2026-12-10", criadoEm = 1),
                registro("r2", "a", "PODA", "2026-12-10", criadoEm = 2),
                registro("r3", "a", "ADUBACAO", "2026-12-20"),
            ),
            ZoneOffset.UTC,
        )
        assertEquals(listOf("r3", "r2", "r1", "planta-a"), feed.map { it.id })
        assertEquals("💧 Reguei", feed[2].acao)
        assertEquals(dia("2026-12-01"), feed[3].data)
    }

    @Test
    fun `usa a foto do registro e, sem ela, a da planta`() {
        val feed = Feed.montar(
            listOf(planta("a", "2026-12-01", foto = "planta.webp")),
            listOf(
                registro("r1", "a", "REGA", "2026-12-02", foto = "registro.webp"),
                registro("r2", "a", "REGA", "2026-12-03"),
            ),
            ZoneOffset.UTC,
        )
        assertEquals(listOf("planta.webp", "registro.webp", "planta.webp"), feed.map { it.fotoCaminho })
    }

    @Test
    fun `ignora registro de planta que nao existe ou tipo desconhecido`() {
        val feed = Feed.montar(
            listOf(planta("a", "2026-12-01")),
            listOf(registro("r1", "sumiu", "REGA", "2026-12-02"), registro("r2", "a", "TIPO_FUTURO", "2026-12-02")),
            ZoneOffset.UTC,
        )
        assertEquals(listOf("planta-a"), feed.map { it.id })
    }

    @Test
    fun `planta que morreu ou ja tive nao recebe lembrete`() {
        assertTrue(planta("a", "2026-12-01").recebeLembrete)
        assertFalse(planta("a", "2026-12-01", morteAno = 2026).recebeLembrete)
        assertFalse(planta("a", "2026-12-01", vinculo = Vinculo.JA_TIVE).recebeLembrete)
    }
}
