// Arquivo: app/src/test/java/br/com/zamypedia/dados/GuiaProblemasTest.kt
package br.com.zamypedia.dados

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Confere se o guia cobre todos os sintomas e se a busca funciona. */
class GuiaProblemasTest {

    @Test
    fun `cada sintoma da lista tem exatamente um item no guia`() {
        assertEquals(Opcoes.SINTOMAS, GuiaProblemas.ITENS.map { it.sintoma })
    }

    @Test
    fun `todo item tem causa, o que fazer e fonte`() {
        assertTrue(GuiaProblemas.ITENS.all { it.causas.isNotEmpty() && it.oQueFazer.isNotEmpty() && it.fontes.isNotEmpty() })
    }

    @Test
    fun `busca ignora acentos e maiusculas`() {
        assertTrue(GuiaProblemas.buscar("OIDIO").any { it.sintoma == "Bolor branco em folhas e caules" })
        assertEquals(GuiaProblemas.ITENS, GuiaProblemas.buscar("  "))
        assertTrue(GuiaProblemas.buscar("geladeira").isEmpty())
    }
}
