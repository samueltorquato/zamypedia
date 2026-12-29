// Arquivo: app/src/main/java/br/com/zamypedia/ui/zamigos/ZamigosViewModels.kt
package br.com.zamypedia.ui.zamigos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.zamypedia.ZamypediaApp
import br.com.zamypedia.dados.local.PublicacaoRecebida
import br.com.zamypedia.dados.nuvem.Comentario
import br.com.zamypedia.dados.nuvem.Notificacao
import br.com.zamypedia.dados.nuvem.PerfilZamigo
import br.com.zamypedia.dados.nuvem.Relacao
import br.com.zamypedia.dados.nuvem.mensagemDeErro
import br.com.zamypedia.dados.nuvem.millisDe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Roda [acao] e devolve a mensagem de erro em português, ou null se deu certo. */
suspend fun tentar(acao: suspend () -> Unit): String? = try {
    acao()
    null
} catch (e: CancellationException) {
    throw e // a tela foi fechada, não é erro
} catch (e: Exception) {
    mensagemDeErro(e)
}

/** O que as telas dos Zamigos têm em comum: um aviso e a marca de "carregando". */
abstract class TelaNuvemViewModel : ViewModel() {
    var carregando by mutableStateOf(false)
        private set
    var mensagem by mutableStateOf<String?>(null)
        protected set

    /** Roda uma ação da nuvem. Enquanto uma roda, toques repetidos são ignorados. */
    protected fun executar(acao: suspend () -> Unit) {
        if (carregando) return
        carregando = true
        mensagem = null
        viewModelScope.launch {
            try {
                tentar(acao)?.let { mensagem = it }
            } finally {
                carregando = false
            }
        }
    }
}

/** Linha do tempo: publicações dos zamigos, guardadas no celular para ler sem internet. */
class LinhaDoTempoViewModel(private val app: ZamypediaApp, private val usuarioId: String) : TelaNuvemViewModel() {

    var participa by mutableStateOf(app.perfil.participa(usuarioId))
        private set
    var temNotificacaoNova by mutableStateOf(false)
        private set
    /** Cartão de perfil aberto ao tocar no nome de um zamigo. */
    var perfilAberto by mutableStateOf<PerfilZamigo?>(null)

    val publicacoes: Flow<List<PublicacaoRecebida>> = app.linhaDoTempo(usuarioId)

    fun atualizar() = executar {
        // Conferido no banco, porque a pessoa pode ter ativado em outro celular
        participa = app.zamigos.conferirParticipacao()
        if (participa) {
            app.zamigos.atualizarLinhaDoTempo()
            val maisNova = app.zamigos.notificacoes().maxOfOrNull { millisDe(it.criadoEm) } ?: 0
            temNotificacaoNova = maisNova > app.perfil.ultimaNotificacaoVista(usuarioId)
        }
    }

    fun participar() = executar {
        app.zamigos.participar()
        participa = true
    }

    fun curtir(p: PublicacaoRecebida) = executar { app.zamigos.curtir(p.id, !p.curti) }

    fun abrirPerfil(pessoaId: String) = executar { perfilAberto = app.zamigos.perfilDe(pessoaId) }
}

class NotificacoesViewModel(private val app: ZamypediaApp, private val usuarioId: String) : TelaNuvemViewModel() {
    var lista by mutableStateOf<List<Notificacao>>(emptyList())
        private set
    var carregou by mutableStateOf(false)
        private set

    init {
        executar { carregar() }
    }

    private suspend fun carregar() {
        lista = app.zamigos.notificacoes()
        carregou = true
        lista.maxOfOrNull { millisDe(it.criadoEm) }?.let { app.perfil.definirUltimaNotificacaoVista(usuarioId, it) }
    }

    fun aceitar(pessoaId: String) = executar {
        app.zamigos.aceitar(pessoaId)
        carregar()
    }

    fun recusar(pessoaId: String) = executar {
        app.zamigos.desfazer(pessoaId, meSegue = true)
        carregar()
    }
}

/** Encontrar pelo @, pedidos, seguidores e seguindo. */
class ZamigosViewModel(private val app: ZamypediaApp) : TelaNuvemViewModel() {
    var arroba by mutableStateOf("")
    val relacoes: StateFlow<List<Relacao>?> get() = app.zamigos.relacoes

    init {
        executar { app.zamigos.atualizarRelacoes() }
    }

    fun pedir() {
        if (arroba.isBlank()) return
        executar {
            mensagem = app.zamigos.pedirParaSeguir(arroba)
            arroba = ""
        }
    }

    fun aceitar(r: Relacao) = executar { app.zamigos.aceitar(r.id) }

    fun desfazer(r: Relacao) = executar { app.zamigos.desfazer(r.id, r.meSegue) }
}

class ComentariosViewModel(private val app: ZamypediaApp, private val publicacaoId: String) : TelaNuvemViewModel() {
    var lista by mutableStateOf<List<Comentario>>(emptyList())
        private set
    var carregou by mutableStateOf(false)
        private set
    var texto by mutableStateOf("")
        private set

    init {
        executar { carregar() }
    }

    private suspend fun carregar() {
        lista = app.zamigos.comentarios(publicacaoId)
        carregou = true
    }

    fun aoMudarTexto(novo: String) {
        texto = novo.take(500)
    }

    fun enviar() {
        if (texto.isBlank()) return
        executar {
            app.zamigos.comentar(publicacaoId, texto)
            texto = ""
            carregar()
        }
    }

    fun apagar(id: String) = executar {
        app.zamigos.apagarComentario(id)
        carregar()
    }
}
