// Arquivo: app/src/main/java/br/com/zamypedia/dados/Novidades.kt
package br.com.zamypedia.dados

/** As novidades de uma versão, mostradas em Configurações > Avisos. */
data class Novidade(val versao: String, val itens: List<String>)

/**
 * Textos da tela de Avisos. Ficam dentro do app: não há aviso no celular nem serviço extra.
 * A cada entrega, acrescente a versão nova no começo da lista.
 */
object Novidades {
    val LISTA = listOf(
        Novidade(
            "0.5.0",
            listOf(
                "Cópia de segurança: seu jardim inteiro, com as fotos, é guardado na nuvem automaticamente.",
                "Celular novo: entre na sua conta e restaure tudo.",
                "Em Configurações > Cópia de segurança você vê a última cópia, escolhe usar só o Wi-Fi ou desliga.",
            ),
        ),
        Novidade(
            "0.4.0",
            listOf(
                "Zamigos: siga outras pessoas, veja as atualizações delas na Linha do tempo, curta e comente.",
                "Você escolhe o que compartilhar, item por item, e quem pode ver.",
                "Perfil: suas atualizações aparecem embaixo do plantômetro.",
                "Guia de problemas: causas prováveis e o que fazer para cada sintoma.",
                "Como tratei: escolha o título na lista de doenças e pragas.",
                "Floração: nova opção \"Está florindo\".",
                "Plantas que morreram não geram mais lembretes.",
                "Configurações organizadas em seções, com avisos e privacidade.",
            ),
        ),
        Novidade(
            "0.3.0",
            listOf(
                "O app passou a se chamar Zamiopédia e ganhou um ícone novo.",
                "Ficha da planta com listas de opções para luz, vaso, solo e outros campos.",
                "Registros com foto, e novos registros de doença, praga e tratamento.",
                "Perfil com foto, minibio e plantômetro.",
            ),
        ),
        Novidade(
            "0.2.0",
            listOf(
                "Ficha da planta com Informações, História e Cuidados.",
                "Lembretes que aprendem o ritmo de cada planta.",
            ),
        ),
    )
}
