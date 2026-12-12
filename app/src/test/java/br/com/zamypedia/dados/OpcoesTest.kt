// Arquivo: app/src/test/java/br/com/zamypedia/dados/OpcoesTest.kt
package br.com.zamypedia.dados

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Testes das listas de opções e de como as escolhas são guardadas. Rodam no computador, sem celular. */
class OpcoesTest {

    @Test
    fun `juntar e separar devolvem as mesmas opcoes`() {
        val marcadas = listOf("Areia", "Perlita", "Turfa")
        assertEquals(marcadas, Opcoes.separar(Opcoes.juntar(marcadas)))
    }

    @Test
    fun `nenhuma opcao marcada vira null`() {
        assertNull(Opcoes.juntar(emptyList()))
        assertNull(Opcoes.juntar(listOf("  ")))
        assertEquals(emptyList<String>(), Opcoes.separar(null))
    }

    @Test
    fun `listas em ordem alfabetica do portugues`() {
        // "Água" vem antes de "Areia", e não no fim da lista por causa do acento
        assertEquals("Água", Opcoes.SOLO.first())
        assertEquals("Ácaros", Opcoes.PRAGAS.first())
    }

    @Test
    fun `formigas ficam so em pragas`() {
        assertFalse(Opcoes.SINTOMAS.any { "formiga" in it.lowercase() || "saúva" in it.lowercase() })
        assertTrue(Opcoes.PRAGAS.any { "formiga" in it.lowercase() })
    }

    @Test
    fun `nenhuma opcao contem o separador`() {
        val todas = Opcoes.LUZ + Opcoes.VASOS + Opcoes.SOLO + Opcoes.DRENAGEM + Opcoes.COBERTURA +
            Opcoes.REGA + Opcoes.NUTRIENTES + Opcoes.SINTOMAS + Opcoes.PRAGAS
        assertTrue(todas.none { "|" in it })
    }
}
