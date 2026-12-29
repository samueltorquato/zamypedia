// Arquivo: app/src/main/java/br/com/zamypedia/dados/GuiaProblemas.kt
package br.com.zamypedia.dados

import java.text.Normalizer

/** Publicações usadas para escrever o guia. O endereço fica aqui para quem for revisar os textos. */
enum class FonteGuia(val referencia: String, val endereco: String) {
    UC_CASA(
        "Universidade da Califórnia (UC IPM), Houseplant Problems",
        "https://ipm.ucanr.edu/home-and-landscape/houseplant-problems/",
    ),
    UC_ROSA(
        "Universidade da Califórnia (UC IPM), Roses: Diseases and Abiotic Disorders",
        "https://ipm.ucanr.edu/home-and-landscape/roses-diseases-and-abiotic-disorders/",
    ),
    UMD(
        "Universidade de Maryland, Indoor Plant Problems",
        "https://extension.umd.edu/resources/yard-garden/indoor-plants/indoor-plant-problems-nonliving",
    ),
    SDSU(
        "Universidade Estadual da Dakota do Sul, Troubleshooting Common Problems",
        "https://extension.sdstate.edu/troubleshooting-common-problems-houseplant-how",
    ),
    EMBRAPA119(
        "Embrapa Hortaliças, Circular Técnica 119, 2013",
        "https://www.infoteca.cnptia.embrapa.br/infoteca/bitstream/doc/957535/1/ct119.pdf",
    ),
    BELEM(
        "Embrapa Amazônia Oriental, Doenças em hortaliças, 2017",
        "https://www.infoteca.cnptia.embrapa.br/infoteca/bitstream/doc/1068205/1/CartilhadoencahortalicasOnLine.pdf",
    ),
    MILHO(
        "Embrapa Milho e Sorgo, Fertilidade de Solos, 2000",
        "https://ainfo.cnptia.embrapa.br/digital/bitstream/item/27336/1/Fertilidade-de-solos-Diagnose.pdf",
    ),
    TOMATE(
        "Embrapa, Produção Integrada de Tomate Tutorado, cap. 7",
        "https://www.infoteca.cnptia.embrapa.br/infoteca/bitstream/doc/1149485/1/Producao-Integrada-Tomate-Tutorado-cap-7-102116.pdf",
    ),
    RJ(
        "Manual de Jardinagem da Cidade do Rio de Janeiro, 2020",
        "https://www.rj.gov.br/pesagro/sites/default/files/arquivos_paginas/Manual%20de%20jardinagem%20e%20propaga%C3%A7%C3%A3o%20de%20plantas%20ornamentais%20da%20Cidade%20do%20Rio%20de%20Janeiro.pdf",
    ),
}

/** A explicação de um sintoma: causas prováveis, cuidados e de onde veio a informação. */
data class ItemGuia(
    val sintoma: String,
    val causas: List<String>,
    val oQueFazer: List<String>,
    val fontes: List<FonteGuia>,
)

/**
 * Guia de problemas: um item para cada sintoma de Opcoes.SINTOMAS (o teste GuiaProblemasTest confere).
 *
 * Os textos resumem as fontes com palavras simples. Várias delas tratam de hortaliças, milho ou roseiras,
 * por isso o guia fala em causas "prováveis". Regra do projeto: não indicar agrotóxicos nem doses.
 */
object GuiaProblemas {
    const val AVISO = "O mesmo sinal pode ter mais de uma causa. Comece pelos cuidados mais simples e observe " +
        "a planta por alguns dias. Este guia não substitui a orientação de um profissional."

    val ITENS: List<ItemGuia> = listOf(
        ItemGuia(
            "Manchas escuras com bordas amarelas",
            causas = listOf(
                "Fungos que mancham as folhas",
                "Bactérias, quando a mancha parece molhada ou gordurosa",
            ),
            oQueFazer = listOf(
                "Retire as folhas manchadas e jogue no lixo",
                "Regue a terra, sem molhar as folhas",
                "Deixe espaço entre os vasos para o ar circular",
            ),
            fontes = listOf(FonteGuia.UC_CASA, FonteGuia.BELEM),
        ),
        ItemGuia(
            "Folhas mais velhas secam e caem",
            causas = listOf(
                "Falta de nitrogênio ou de potássio",
                "Raízes apertadas no vaso",
                "Pouca luz",
            ),
            oQueFazer = listOf(
                "Veja se as raízes já ocupam o vaso todo e, se for o caso, passe para um maior",
                "Adube seguindo o rótulo do adubo",
                "Leve para um lugar mais claro",
            ),
            fontes = listOf(FonteGuia.MILHO, FonteGuia.UC_CASA),
        ),
        ItemGuia(
            "Folhas amareladas com nervuras verdes",
            causas = listOf(
                "Falta de ferro ou manganês, quando começa nas folhas novas",
                "Falta de magnésio, quando começa nas folhas velhas",
                "Excesso de água ou acidez errada do solo, que atrapalham a planta a usar esses nutrientes",
            ),
            oQueFazer = listOf(
                "Espere a terra começar a secar antes de regar",
                "Use um adubo com micronutrientes, seguindo o rótulo",
            ),
            fontes = listOf(FonteGuia.MILHO, FonteGuia.UC_CASA),
        ),
        ItemGuia(
            "Folhas esbranquiçadas",
            causas = listOf(
                "Sol ou calor forte demais",
                "Oídio, um fungo que parece pó branco",
                "Ácaros, que deixam a folha prateada",
            ),
            oQueFazer = listOf(
                "Passe o dedo na folha. Se sair pó, veja \"Bolor branco em folhas e caules\"",
                "Se não sair pó, proteja do sol forte",
                "Olhe embaixo da folha. Se houver teias finas, lave as folhas com água",
            ),
            fontes = listOf(FonteGuia.UMD, FonteGuia.SDSU, FonteGuia.UC_CASA, FonteGuia.EMBRAPA119),
        ),
        ItemGuia(
            "Manchas enferrujadas",
            causas = listOf(
                "Ferrugem, um fungo que forma pó alaranjado embaixo da folha",
            ),
            oQueFazer = listOf(
                "Retire e jogue no lixo as folhas atacadas, inclusive as caídas",
                "Regue a terra, sem molhar as folhas",
                "Afaste a planta das outras",
            ),
            fontes = listOf(FonteGuia.BELEM, FonteGuia.UC_ROSA),
        ),
        ItemGuia(
            "Folhas verdes, mas com áreas secas",
            causas = listOf(
                "Queimadura de sol, comum depois de mudar a planta de lugar",
                "Falta de água",
                "Excesso de adubo",
            ),
            oQueFazer = listOf(
                "Proteja do sol forte e acostume a planta aos poucos",
                "Confira a umidade da terra com o dedo",
                "Se adubou muito, pause o adubo e regue até a água sair pelos furos",
            ),
            fontes = listOf(FonteGuia.UC_CASA, FonteGuia.SDSU),
        ),
        ItemGuia(
            "Folhas amarelaram do dia pra noite",
            causas = listOf(
                "Mudança brusca de luz, temperatura ou umidade",
                "Excesso de água, com raízes sofrendo",
            ),
            oQueFazer = listOf(
                "Lembre o que mudou nos últimos dias e, se puder, desfaça",
                "Confira se a terra está encharcada e se há água no pratinho",
                "Se a terra estiver molhada e a planta murcha, examine as raízes",
            ),
            fontes = listOf(FonteGuia.UC_CASA, FonteGuia.UMD),
        ),
        ItemGuia(
            "Folhas mais novas amarelam",
            causas = listOf(
                "Excesso de água ou acidez errada do solo",
                "Falta de ferro, enxofre ou outros micronutrientes",
            ),
            oQueFazer = listOf(
                "Espere a terra começar a secar antes de regar",
                "Use um adubo com micronutrientes, seguindo o rótulo",
            ),
            fontes = listOf(FonteGuia.UC_CASA, FonteGuia.MILHO),
        ),
        ItemGuia(
            "Folhas torcidas, encrespadas ou defeituosas",
            causas = listOf(
                "Pulgões, tripes ou ácaros sugando as folhas novas",
                "Vírus, quando também há desenhos claros e escuros na folha",
            ),
            oQueFazer = listOf(
                "Procure insetos nos brotos e embaixo das folhas",
                "Lave a planta com água e retire as partes mais atacadas",
                "Se suspeitar de vírus, separe das outras plantas. Não há cura, e o melhor é descartar",
            ),
            fontes = listOf(FonteGuia.UC_CASA, FonteGuia.BELEM),
        ),
        ItemGuia(
            "Folhas arroxeadas e escuras",
            causas = listOf(
                "Falta de fósforo, que começa nas folhas mais velhas",
            ),
            oQueFazer = listOf(
                "Use um adubo que tenha fósforo (P), seguindo o rótulo",
                "Confira se a cor não é natural da espécie",
            ),
            fontes = listOf(FonteGuia.MILHO),
        ),
        ItemGuia(
            "Folhas amareladas",
            causas = listOf(
                "Excesso de água, a causa mais comum em vasos",
                "Pouca luz",
                "Falta de nitrogênio",
                "Insetos que sugam a planta",
            ),
            oQueFazer = listOf(
                "Espere a terra começar a secar antes de regar e esvazie o pratinho",
                "Leve para um lugar mais claro",
                "Procure insetos embaixo das folhas",
                "Se nada disso explicar, adube seguindo o rótulo",
            ),
            fontes = listOf(FonteGuia.UMD, FonteGuia.UC_CASA, FonteGuia.SDSU),
        ),
        ItemGuia(
            "Pintinhas pretas nas folhas e pétalas",
            causas = listOf(
                "Pinta-preta, um fungo comum em roseiras",
                "Mofo-cinzento, quando mancha as pétalas",
                "Tripes, que deixam pontinhos pretos e manchas prateadas",
            ),
            oQueFazer = listOf(
                "Retire folhas e flores manchadas, inclusive as caídas",
                "Regue a terra, de manhã, sem molhar as folhas",
                "Deixe o ar circular entre os vasos",
                "Se houver insetos pequenos e finos, lave a planta com água",
            ),
            fontes = listOf(FonteGuia.UC_ROSA, FonteGuia.UC_CASA),
        ),
        ItemGuia(
            "Bolor branco em folhas e caules",
            causas = listOf(
                "Oídio, um fungo que parece pó branco",
                "Cochonilhas, quando parece algodão",
            ),
            oQueFazer = listOf(
                "Se for pó, retire as folhas mais atacadas e leve para um lugar claro e arejado",
                "Se parecer algodão, tire com um cotonete umedecido em álcool 70%. Teste antes em uma folha e fique longe do fogo",
            ),
            fontes = listOf(FonteGuia.UC_CASA),
        ),
        ItemGuia(
            "Manchas esbranquiçadas e grudentas",
            causas = listOf(
                "Cochonilhas, pulgões ou moscas-brancas, que soltam um líquido açucarado",
            ),
            oQueFazer = listOf(
                "Lave a planta com água e raspe as cochonilhas",
                "Em poucos focos, use um cotonete umedecido em álcool 70%. Teste antes em uma folha e fique longe do fogo",
                "Afaste as formigas, que protegem esses insetos",
            ),
            fontes = listOf(FonteGuia.UC_CASA),
        ),
        ItemGuia(
            "Mordidas nas bordas",
            causas = listOf(
                "Lagartas",
                "Formigas cortadeiras e saúvas",
                "Lesmas e caracóis, que deixam rastro brilhante",
            ),
            oQueFazer = listOf(
                "Procure à noite, quando lagartas e lesmas comem, e retire com a mão, usando luva",
                "Siga a trilha das formigas para achar o ninho",
            ),
            fontes = listOf(FonteGuia.EMBRAPA119, FonteGuia.RJ),
        ),
        ItemGuia(
            "Furos nas folhas",
            causas = listOf(
                "Lagartas",
                "Lesmas e caracóis, que deixam rastro brilhante",
                "Antracnose, um fungo cujas manchas viram buracos",
            ),
            oQueFazer = listOf(
                "Procure lagartas e lesmas à noite e retire com a mão, usando luva",
                "Se houver manchas com anéis escuros em volta dos furos, retire as folhas e regue só a terra",
            ),
            fontes = listOf(FonteGuia.EMBRAPA119, FonteGuia.RJ),
        ),
        ItemGuia(
            "Folhas murchas ou enrugadas",
            causas = listOf(
                "Falta de água, quando a terra está seca e o vaso leve",
                "Raízes podres, quando a terra está molhada",
                "Sol forte demais",
            ),
            oQueFazer = listOf(
                "Toque a terra antes de regar. Molhada e com a planta murcha, não regue",
                "Se a terra estiver seca, regue até a água sair pelos furos",
                "Se estiver molhada, veja \"Folhas e raízes moles e com cheiro ruim\"",
            ),
            fontes = listOf(FonteGuia.SDSU, FonteGuia.UC_CASA),
        ),
        ItemGuia(
            "Folhas secam a partir das pontas",
            causas = listOf(
                "Pouca água",
                "Excesso de adubo ou de sais, que deixam uma crosta branca na terra",
                "Ar seco",
                "Raízes apertadas no vaso",
            ),
            oQueFazer = listOf(
                "Confira a umidade da terra e regue com regularidade",
                "Se houver crosta branca, pause o adubo e regue até a água sair pelos furos",
                "Afaste de janelas quentes e correntes de ar",
            ),
            fontes = listOf(FonteGuia.UC_CASA, FonteGuia.UMD, FonteGuia.SDSU),
        ),
        ItemGuia(
            "Folhas e raízes moles e com cheiro ruim",
            causas = listOf(
                "Podridão das raízes, causada por excesso de água ou vaso que não escoa",
                "Podridão-mole, causada por bactérias",
            ),
            oQueFazer = listOf(
                "Tire do vaso e corte as raízes escuras e moles com tesoura limpa",
                "Se sobrarem raízes firmes, replante em terra nova e vaso com furos",
                "Regue menos e esvazie o pratinho",
                "Se a planta toda estiver mole, descarte com a terra",
            ),
            fontes = listOf(FonteGuia.SDSU, FonteGuia.UC_CASA, FonteGuia.BELEM),
        ),
        ItemGuia(
            "Planta mirrada que não cresce",
            causas = listOf(
                "Pouca luz",
                "Falta de nutrientes",
                "Raízes apertadas no vaso",
                "Cochonilhas",
            ),
            oQueFazer = listOf(
                "Leve para um lugar mais claro",
                "Veja se as raízes já ocupam o vaso todo",
                "Procure cochonilhas nas folhas e no caule",
                "Adube seguindo o rótulo",
            ),
            fontes = listOf(FonteGuia.SDSU, FonteGuia.RJ, FonteGuia.UC_CASA),
        ),
        ItemGuia(
            "Planta que não dá flor",
            causas = listOf(
                "Pouca luz",
                "Noites quentes ou frias demais para a espécie",
                "Excesso de adubo",
            ),
            oQueFazer = listOf(
                "Aumente a luz aos poucos",
                "Reduza o adubo por um tempo",
                "Confira a época de floração da espécie",
            ),
            fontes = listOf(FonteGuia.UMD, FonteGuia.UC_CASA, FonteGuia.SDSU),
        ),
        ItemGuia(
            "Galhos frágeis e quebradiços",
            causas = listOf(
                "Pouca luz, que deixa os galhos finos e compridos",
                "Cancro, um fungo que causa manchas marrons no caule e entra por cortes",
            ),
            oQueFazer = listOf(
                "Leve para um lugar mais claro, aos poucos",
                "Corte os galhos doentes com tesoura limpa, até a parte sadia",
                "Evite machucar o caule",
            ),
            fontes = listOf(FonteGuia.UMD, FonteGuia.RJ, FonteGuia.UC_ROSA),
        ),
        ItemGuia(
            "Pouco enraizamento",
            causas = listOf(
                "Excesso de água ou terra compactada",
                "Nematoides, vermes microscópicos que formam caroços nas raízes",
            ),
            oQueFazer = listOf(
                "Use terra solta e vaso com furos",
                "Espere a terra começar a secar antes de regar",
                "Se houver caroços nas raízes, separe a planta e não reaproveite a terra",
            ),
            fontes = listOf(FonteGuia.UC_CASA, FonteGuia.BELEM),
        ),
        ItemGuia(
            "Frutos caem ainda pequenos",
            causas = listOf(
                "Falta de água enquanto os frutos se formam",
                "Percevejos",
                "Falta de boro, que prejudica a polinização",
            ),
            oQueFazer = listOf(
                "Mantenha a rega regular durante a frutificação",
                "Procure percevejos e retire com a mão, usando luva",
                "Use um adubo com micronutrientes, seguindo o rótulo",
            ),
            fontes = listOf(FonteGuia.TOMATE, FonteGuia.RJ, FonteGuia.MILHO),
        ),
        ItemGuia(
            "Frutos racham no pé",
            causas = listOf(
                "Rega irregular, com a terra muito seca e depois muito molhada",
            ),
            oQueFazer = listOf(
                "Regue com regularidade, sem deixar a terra secar por completo",
                "Em chuva forte, proteja o vaso",
            ),
            fontes = listOf(FonteGuia.TOMATE),
        ),
        ItemGuia(
            "Flor cai ainda em botão",
            causas = listOf(
                "Excesso de água durante a floração",
                "Percevejos",
                "Mofo-cinzento, quando o botão apodrece sem abrir",
            ),
            oQueFazer = listOf(
                "Evite encharcar a terra durante a floração",
                "Procure insetos nos botões e retire com a mão, usando luva",
                "Retire botões mofados e deixe o ar circular",
            ),
            fontes = listOf(FonteGuia.TOMATE, FonteGuia.RJ, FonteGuia.UC_ROSA),
        ),
        ItemGuia(
            "Mancha estrelada ou em zigue-zague",
            causas = listOf(
                "Larva-minadora, que cava túneis dentro da folha e forma o zigue-zague",
                "Pinta-preta, quando a mancha escura tem bordas franjadas",
                "Vírus, quando há linhas ou anéis claros",
            ),
            oQueFazer = listOf(
                "Retire as folhas com túneis ou manchas e jogue no lixo",
                "Use placas amarelas adesivas para reduzir as moscas da larva-minadora",
                "Se suspeitar de vírus, separe das outras plantas",
            ),
            fontes = listOf(FonteGuia.EMBRAPA119, FonteGuia.UC_ROSA),
        ),
        ItemGuia(
            "Pintinhas pequenas em toda a folha",
            causas = listOf(
                "Ácaros, que deixam pontinhos claros e às vezes teias finas",
                "Tripes, que deixam manchas prateadas",
            ),
            oQueFazer = listOf(
                "Olhe embaixo das folhas",
                "Lave as folhas com água, várias vezes por semana",
                "Retire as folhas mais atacadas e afaste das outras plantas",
            ),
            fontes = listOf(FonteGuia.UC_CASA, FonteGuia.EMBRAPA119),
        ),
        ItemGuia(
            "Manchas amarronzadas",
            causas = listOf(
                "Fungos que mancham as folhas",
                "Queimadura de sol",
                "Frio",
            ),
            oQueFazer = listOf(
                "Retire as folhas manchadas e regue só a terra",
                "Proteja do sol forte e do vento frio",
            ),
            fontes = listOf(FonteGuia.UC_CASA),
        ),
        ItemGuia(
            "Camada aveludada, branca ou acinzentada nas folhas e flores",
            causas = listOf(
                "Mofo-cinzento, comum em flores velhas e lugares úmidos",
                "Oídio, quando parece pó branco",
            ),
            oQueFazer = listOf(
                "Retire flores velhas e partes mofadas",
                "Melhore a circulação de ar e regue de manhã",
                "Não molhe folhas e flores",
            ),
            fontes = listOf(FonteGuia.UC_CASA),
        ),
        ItemGuia(
            "Base podre",
            causas = listOf(
                "Excesso de água ou vaso que não escoa",
                "Podridão-mole, causada por bactérias",
                "Tombamento, comum em mudas novas",
            ),
            oQueFazer = listOf(
                "Pare de regar e confira se o vaso tem furos",
                "Se ainda houver uma parte firme e sadia, tente fazer uma muda com ela",
                "Descarte a parte podre e a terra",
                "Lave a tesoura e o vaso",
            ),
            fontes = listOf(FonteGuia.UC_CASA, FonteGuia.BELEM, FonteGuia.RJ),
        ),
    ).let { itens ->
        // Mesma ordem alfabética da lista de sintomas
        itens.sortedBy { Opcoes.SINTOMAS.indexOf(it.sintoma) }
    }

    /** O item de um sintoma, ou null se ele não estiver no guia (por exemplo, um sintoma de versão antiga). */
    fun de(sintoma: String): ItemGuia? = ITENS.firstOrNull { it.sintoma == sintoma }

    /** Procura no sintoma e nas causas, sem diferenciar acentos nem maiúsculas. Busca vazia devolve tudo. */
    fun buscar(texto: String): List<ItemGuia> {
        val palavras = simplificar(texto).split(" ").filter { it.isNotBlank() }
        return ITENS.filter { item ->
            val conteudo = simplificar(item.sintoma + " " + item.causas.joinToString(" "))
            palavras.all { it in conteudo }
        }
    }

    private fun simplificar(texto: String): String =
        Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
}
