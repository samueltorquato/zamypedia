// Arquivo: app/src/main/java/br/com/zamypedia/dados/RegistrosRepositorio.kt
package br.com.zamypedia.dados

import br.com.zamypedia.dados.local.Registro
import br.com.zamypedia.dados.local.RegistroDao
import br.com.zamypedia.dados.local.TipoRegistro
import br.com.zamypedia.util.Fotos
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/** Gravar, apagar e listar os registros da aba Cuidados. Cada mudança avisa a cópia de segurança. */
class RegistrosRepositorio(private val dao: RegistroDao, private val fila: FilaDeEnvio) {

    fun daPlanta(plantaId: String): Flow<List<Registro>> = dao.observarDaPlanta(plantaId)

    /** Registros de todas as plantas da pessoa, para o feed do perfil. */
    fun observarDoDono(donoId: String): Flow<List<Registro>> = dao.observarDoDono(donoId)

    suspend fun todosDoDono(donoId: String): List<Registro> = dao.listarDoDono(donoId)

    /**
     * Grava um registro novo. Só [plantaId], [tipo] e [data] são obrigatórios.
     * [opcoes] são as opções marcadas (tipo de rega, nutrientes, sintomas...).
     */
    suspend fun registrar(
        plantaId: String,
        tipo: TipoRegistro,
        data: LocalDate,
        opcoes: Collection<String> = emptyList(),
        titulo: String? = null,
        texto: String? = null,
        fotoCaminho: String? = null,
        compartilhado: Boolean = false,
    ) {
        val agora = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.salvar(
            Registro(
                id = id,
                plantaId = plantaId,
                tipo = tipo.name,
                dataDia = data.toEpochDay(),
                criadoEm = agora,
                alteradoEm = agora,
                fotoCaminho = fotoCaminho,
                opcoes = Opcoes.juntar(opcoes),
                titulo = titulo?.trim()?.ifBlank { null },
                texto = texto?.trim()?.ifBlank { null },
                compartilhado = compartilhado,
            )
        )
        fila.copiarJardim()
        if (compartilhado) fila.pedirEnvio(id)
    }

    /** Passa a compartilhar um registro com os zamigos, ou tira a cópia dele da nuvem. */
    suspend fun compartilhar(id: String, valor: Boolean) {
        val registro = dao.buscarPorId(id) ?: return
        dao.salvar(registro.copy(compartilhado = valor, alteradoEm = System.currentTimeMillis(), pendenteEnvio = true))
        fila.copiarJardim()
        fila.pedirEnvio(id)
    }

    /**
     * Apaga um registro feito por engano. O registro só é marcado como apagado (para a cópia de segurança),
     * mas a foto dele sai do celular na hora, para não ocupar espaço.
     */
    suspend fun apagar(id: String) {
        val registro = dao.buscarPorId(id) ?: return
        Fotos.apagar(registro.fotoCaminho)
        dao.salvar(
            registro.copy(apagado = true, fotoCaminho = null, alteradoEm = System.currentTimeMillis(), pendenteEnvio = true)
        )
        fila.copiarJardim()
        if (registro.compartilhado) fila.pedirEnvio(id)
    }

    /**
     * Quando a planta é excluída, apaga as fotos dos registros dela e tira da nuvem os que foram compartilhados.
     * Chame depois de excluir a planta: o envio confere se ela ainda existe.
     */
    suspend fun limparDaPlantaExcluida(plantaId: String) {
        dao.listarDaPlanta(plantaId).filter { it.compartilhado }.forEach { fila.pedirEnvio(it.id) }
        dao.listarDaPlanta(plantaId).filter { it.fotoCaminho != null }.forEach { r ->
            Fotos.apagar(r.fotoCaminho)
            dao.salvar(r.copy(fotoCaminho = null, alteradoEm = System.currentTimeMillis(), pendenteEnvio = true))
        }
    }
}
