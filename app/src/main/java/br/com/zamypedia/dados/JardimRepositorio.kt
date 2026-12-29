// Arquivo: app/src/main/java/br/com/zamypedia/dados/JardimRepositorio.kt
package br.com.zamypedia.dados

import br.com.zamypedia.dados.local.PlantaJardim
import br.com.zamypedia.dados.local.PlantaJardimDao
import br.com.zamypedia.dados.local.Vinculo
import br.com.zamypedia.util.Fotos
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * Único lugar que as telas usam para ler e gravar plantas do Meu Jardim.
 *
 * O jardim fica no aparelho. Cada mudança avisa a cópia de segurança e, se for o caso, os Zamigos.
 */
class JardimRepositorio(private val dao: PlantaJardimDao, private val fila: FilaDeEnvio) {

    fun plantasDoDono(donoId: String): Flow<List<PlantaJardim>> = dao.observarDoDono(donoId)

    fun planta(id: String): Flow<PlantaJardim?> = dao.observarPorId(id)

    suspend fun listarDoDono(donoId: String): List<PlantaJardim> = dao.listarDoDono(donoId)

    suspend fun buscar(id: String): PlantaJardim? = dao.buscarPorId(id)

    /** Cria uma planta nova (quando [idExistente] é nulo) ou atualiza uma existente. */
    suspend fun salvar(
        idExistente: String?,
        donoId: String,
        nomePopular: String,
        nomeCientifico: String?,
        vinculo: Vinculo,
        fotoCaminho: String?,
        compartilhado: Boolean = false,
    ) {
        val agora = System.currentTimeMillis()
        val anterior = idExistente?.let { dao.buscarPorId(it) }

        // Se a foto foi trocada, a antiga é apagada para não ocupar espaço
        if (anterior?.fotoCaminho != null && anterior.fotoCaminho != fotoCaminho) {
            Fotos.apagar(anterior.fotoCaminho)
        }

        // Na edição, copiamos a planta anterior para não perder os dados dos Blocos 01 e 02
        val planta = anterior?.copy(
            nomePopular = nomePopular.trim(),
            nomeCientifico = nomeCientifico?.trim()?.ifBlank { null },
            vinculo = vinculo.name,
            fotoCaminho = fotoCaminho,
            compartilhado = compartilhado,
            alteradoEm = agora,
            pendenteEnvio = true,
        ) ?: PlantaJardim(
            id = UUID.randomUUID().toString(),
            donoId = donoId,
            nomePopular = nomePopular.trim(),
            nomeCientifico = nomeCientifico?.trim()?.ifBlank { null },
            vinculo = vinculo.name,
            fotoCaminho = fotoCaminho,
            criadoEm = agora,
            alteradoEm = agora,
            compartilhado = compartilhado,
        )
        dao.salvar(planta)
        fila.copiarJardim()
        // Também avisa quando deixou de compartilhar, para a cópia sair da nuvem
        if (compartilhado || anterior?.compartilhado == true) fila.pedirEnvio(planta.id)
    }

    /** Aplica uma alteração a uma planta já existente e marca para a cópia de segurança. */
    suspend fun alterar(id: String, mudanca: (PlantaJardim) -> PlantaJardim) {
        val atual = dao.buscarPorId(id) ?: return
        dao.salvar(mudanca(atual).copy(alteradoEm = System.currentTimeMillis(), pendenteEnvio = true))
        fila.copiarJardim()
    }

    /**
     * Exclui uma planta. Ela é só marcada como apagada (não some do banco),
     * para que a cópia de segurança saiba que precisa apagá-la também.
     */
    suspend fun excluir(id: String) {
        val planta = dao.buscarPorId(id) ?: return
        Fotos.apagar(planta.fotoCaminho)
        dao.salvar(
            planta.copy(
                apagado = true,
                fotoCaminho = null,
                alteradoEm = System.currentTimeMillis(),
                pendenteEnvio = true,
            )
        )
        fila.copiarJardim()
        if (planta.compartilhado) fila.pedirEnvio(id)
    }
}
