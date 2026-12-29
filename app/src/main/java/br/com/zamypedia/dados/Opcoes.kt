// Arquivo: app/src/main/java/br/com/zamypedia/dados/Opcoes.kt
package br.com.zamypedia.dados

import java.text.Collator
import java.util.Locale

/**
 * Listas de opções pedidas pela usuária de teste (documento "App Plantas 2", dezembro de 2026).
 * No lugar de caixas de texto livres, a pessoa marca uma ou mais opções destas listas.
 *
 * O texto de cada opção é o que fica guardado no banco. Por isso, ao corrigir a grafia
 * de uma opção, as plantas já marcadas com a grafia antiga deixam de aparecer marcadas.
 */
object Opcoes {

    // Compara textos do jeito do português: "Água" fica junto de "Areia", sem diferenciar maiúsculas
    private val comparadorPtBr = Collator.getInstance(Locale("pt", "BR")).apply { strength = Collator.PRIMARY }

    /** Devolve a lista em ordem alfabética do português. */
    fun emOrdemAlfabetica(lista: List<String>): List<String> = lista.sortedWith(comparadorPtBr)

    /** Hierarquia taxonômica, do mais amplo ao mais específico. */
    val TAXONOMIA = listOf("Reino", "Divisão/Filo", "Classe", "Ordem", "Família", "Subfamília", "Gênero", "Espécie")

    /** Luz: marca só uma. Mantida na ordem de mais sol para menos sol. */
    val LUZ = listOf("Sol pleno", "Meia sombra", "Sombra")

    /** Tipo de vaso: marca só um. Usado na ficha e no registro "Troquei de vaso". */
    val VASOS = emOrdemAlfabetica(
        listOf("Barro", "Concreto", "Esmaltado", "Feltro", "Fibra de coco", "Garrafa PET", "Plástico", "Vidro", "Metal", "Autoirrigável")
    )

    /** Solo (substrato): marca uma ou mais. "Serra pilheira" do documento foi escrita como "Serapilheira". */
    val SOLO = emOrdemAlfabetica(
        listOf(
            "Água", "Terra vegetal", "Húmus de minhoca", "Fibra de coco", "Casca de pinus", "Turfa", "Musgo esfagno",
            "Areia", "Perlita", "Vermiculita", "Casca de arroz carbonizada", "Casca de coco", "Carvão", "Seixo de rio",
            "Argila expandida", "Brita", "Argila", "Serapilheira", "Madeira",
        )
    )

    /** Camada de drenagem: marca só uma. */
    val DRENAGEM = emOrdemAlfabetica(
        listOf("Argila expandida", "Britas", "Cacos de vaso quebrado", "Cascalhos", "Isopor", "Rolhas de vinho")
    )

    /** Camada de cobertura: marca uma ou mais. */
    val COBERTURA = emOrdemAlfabetica(
        listOf("Aparas de grama", "Bagaço de cana", "Casca de pinus", "Palha de arroz carbonizado")
    )

    /** Tipo de rega, no registro "Reguei": marca só um. */
    val REGA = listOf(
        "Rega direta no substrato", "Rega por imersão (no pratinho)", "Gotejamento", "Microaspersão", "Aspersão",
    )

    /** Nutrientes, no registro "Adubei": marca um ou mais. Outros nutrientes vão num campo de texto. */
    val NUTRIENTES = listOf(
        "Carbono (C)", "Nitrogênio (N)", "Fósforo (P)", "Potássio (K)", "Boro (B)", "Cálcio (Ca)", "Magnésio (Mg)", "Enxofre (S)",
    )

    /**
     * Sintomas do registro "Identifiquei uma doença": marca um ou mais.
     * Cada sintoma tem uma explicação em GuiaProblemas.kt. Ao mudar um texto aqui, mude lá também.
     * "Manchas pretas com borda amarela" saiu em 29/12/2026, por repetir "Manchas escuras com bordas amarelas".
     * Formigas e saúvas saíram desta lista e ficam só em Pragas (decidido por Samuel em 12/12/2026).
     */
    val SINTOMAS = emOrdemAlfabetica(
        listOf(
            "Manchas escuras com bordas amarelas",
            "Folhas mais velhas secam e caem",
            "Folhas amareladas com nervuras verdes",
            "Folhas esbranquiçadas",
            "Manchas enferrujadas",
            "Folhas verdes, mas com áreas secas",
            "Folhas amarelaram do dia pra noite",
            "Folhas mais novas amarelam",
            "Folhas torcidas, encrespadas ou defeituosas",
            "Folhas arroxeadas e escuras",
            "Folhas amareladas",
            "Pintinhas pretas nas folhas e pétalas",
            "Bolor branco em folhas e caules",
            "Manchas esbranquiçadas e grudentas",
            "Mordidas nas bordas",
            "Furos nas folhas",
            "Folhas murchas ou enrugadas",
            "Folhas secam a partir das pontas",
            "Folhas e raízes moles e com cheiro ruim",
            "Planta mirrada que não cresce",
            "Planta que não dá flor",
            "Galhos frágeis e quebradiços",
            "Pouco enraizamento",
            "Frutos caem ainda pequenos",
            "Frutos racham no pé",
            "Flor cai ainda em botão",
            "Mancha estrelada ou em zigue-zague",
            "Pintinhas pequenas em toda a folha",
            "Manchas amarronzadas",
            "Camada aveludada, branca ou acinzentada nas folhas e flores",
            "Base podre",
        )
    )

    /** Pragas, no registro "Identifiquei uma praga": marca uma ou mais. */
    val PRAGAS = emOrdemAlfabetica(
        listOf(
            "Ácaros", "Cochonilhas", "Cupins", "Formigas comuns", "Saúvas e formigas cortadeiras",
            "Grilos, paquinhas e besouros", "Lagartas", "Lesmas e caracóis", "Larvas-minadoras",
            "Marias-fedidas ou percevejos", "Moscas-brancas", "Moscas-das-frutas", "Pulgões",
        )
    )

    /** Títulos prontos do registro "Como tratei": todas as doenças e pragas, em ordem alfabética. */
    val TITULOS_TRATAMENTO = emOrdemAlfabetica(SINTOMAS + PRAGAS)

    // ----- Como as escolhas são guardadas no banco -----
    // Várias opções viram um único texto separado por " | ", por exemplo "Areia | Perlita".

    private const val SEPARADOR = " | "

    /** Junta as opções marcadas num texto para o banco. Nenhuma opção marcada vira null. */
    fun juntar(opcoes: Collection<String>): String? =
        opcoes.map { it.trim() }.filter { it.isNotEmpty() }.distinct().takeIf { it.isNotEmpty() }?.joinToString(SEPARADOR)

    /** Faz o caminho inverso de [juntar]. */
    fun separar(texto: String?): List<String> =
        texto?.split(SEPARADOR)?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
}
