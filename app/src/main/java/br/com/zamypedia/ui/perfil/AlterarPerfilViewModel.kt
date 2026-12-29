// Arquivo: app/src/main/java/br/com/zamypedia/ui/perfil/AlterarPerfilViewModel.kt
package br.com.zamypedia.ui.perfil

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.zamypedia.dados.FilaDeEnvio
import br.com.zamypedia.dados.local.DadosPerfil
import br.com.zamypedia.dados.local.EnvioPendente
import br.com.zamypedia.dados.local.PerfilLocal
import br.com.zamypedia.util.Fotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Controla a tela Alterar perfil: nome, minibio e foto. Vai para a cópia de segurança e, se a pessoa participa, para os Zamigos. */
class AlterarPerfilViewModel(
    private val perfil: PerfilLocal,
    private val usuarioId: String,
    private val fila: FilaDeEnvio,
) : ViewModel() {

    private val salvo = perfil.ler(usuarioId)

    var nome by mutableStateOf(salvo.nome)
    var minibio by mutableStateOf(salvo.minibio)
    var fotoCaminho by mutableStateOf(salvo.fotoCaminho)
        private set
    var processandoFoto by mutableStateOf(false)
        private set
    var mensagem by mutableStateOf<String?>(null)
        private set

    // Fotos novas que ainda não foram salvas. Se a pessoa desistir, elas são apagadas.
    private val fotosNaoSalvas = mutableListOf<String>()
    private var salvou = false

    fun aoMudarNome(texto: String) {
        nome = texto.take(PerfilLocal.NOME_MAXIMO)
    }

    fun aoMudarMinibio(texto: String) {
        minibio = texto.take(PerfilLocal.MINIBIO_MAXIMO)
    }

    /** Recebe a foto escolhida (câmera ou galeria) e comprime fora da tela principal. */
    fun aoEscolherFoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            processandoFoto = true
            try {
                val caminho = withContext(Dispatchers.IO) { Fotos.comprimirESalvar(context.applicationContext, uri) }
                fotoCaminho?.takeIf { it in fotosNaoSalvas }?.let { Fotos.apagar(it) }
                fotosNaoSalvas += caminho
                fotoCaminho = caminho
            } catch (e: Exception) {
                mensagem = "Não foi possível usar esta foto."
            } finally {
                processandoFoto = false
            }
        }
    }

    fun removerFoto() {
        fotoCaminho?.takeIf { it in fotosNaoSalvas }?.let { Fotos.apagar(it) }
        fotoCaminho = null
    }

    fun salvar(aoSalvar: () -> Unit) {
        // A foto antiga, se foi trocada ou removida, sai do celular
        if (salvo.fotoCaminho != null && salvo.fotoCaminho != fotoCaminho) Fotos.apagar(salvo.fotoCaminho)
        perfil.salvar(usuarioId, DadosPerfil(nome, minibio, fotoCaminho))
        salvou = true
        fila.copiarPerfil()
        viewModelScope.launch {
            if (perfil.participa(usuarioId)) fila.pedirEnvio(EnvioPendente.PERFIL)
            aoSalvar()
        }
    }

    override fun onCleared() {
        // Saiu sem salvar: apaga as fotos comprimidas que não serão usadas
        if (!salvou) fotosNaoSalvas.forEach { Fotos.apagar(it) }
        else fotosNaoSalvas.filter { it != fotoCaminho }.forEach { Fotos.apagar(it) }
    }
}
