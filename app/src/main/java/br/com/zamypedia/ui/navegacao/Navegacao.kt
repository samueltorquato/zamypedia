// Arquivo: app/src/main/java/br/com/zamypedia/ui/navegacao/Navegacao.kt
package br.com.zamypedia.ui.navegacao

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.com.zamypedia.ZamypediaApp
import br.com.zamypedia.dados.Feed
import br.com.zamypedia.ui.comum.TelaEmBreve
import br.com.zamypedia.ui.conta.ContaViewModel
import br.com.zamypedia.ui.conta.TelaCriarConta
import br.com.zamypedia.ui.conta.TelaEntrar
import br.com.zamypedia.ui.configuracoes.TelaAvisos
import br.com.zamypedia.ui.configuracoes.TelaConfiguracoes
import br.com.zamypedia.ui.configuracoes.PrivacidadeViewModel
import br.com.zamypedia.ui.configuracoes.TelaLembretes
import br.com.zamypedia.ui.configuracoes.TelaPrivacidade
import br.com.zamypedia.ui.copia.CopiaViewModel
import br.com.zamypedia.ui.copia.InicioDaCopia
import br.com.zamypedia.ui.copia.InicioDaCopiaViewModel
import br.com.zamypedia.ui.copia.TelaCopia
import br.com.zamypedia.ui.guia.TelaGuia
import br.com.zamypedia.ui.jardim.EdicaoPlantaViewModel
import br.com.zamypedia.ui.jardim.FichaViewModel
import br.com.zamypedia.ui.jardim.JardimViewModel
import br.com.zamypedia.ui.jardim.TelaAdicionarPlanta
import br.com.zamypedia.ui.jardim.TelaMeuJardim
import br.com.zamypedia.ui.jardim.TelaPlanta
import br.com.zamypedia.ui.perfil.AlterarPerfilViewModel
import br.com.zamypedia.ui.perfil.TelaAlterarPerfil
import br.com.zamypedia.ui.perfil.TelaPerfil
import br.com.zamypedia.ui.zamigos.ComentariosViewModel
import br.com.zamypedia.ui.zamigos.LinhaDoTempoViewModel
import br.com.zamypedia.ui.zamigos.NotificacoesViewModel
import br.com.zamypedia.ui.zamigos.TelaComentarios
import br.com.zamypedia.ui.zamigos.TelaLinhaDoTempo
import br.com.zamypedia.ui.zamigos.TelaNotificacoes
import br.com.zamypedia.ui.zamigos.TelaZamigos
import br.com.zamypedia.ui.zamigos.ZamigosViewModel
import br.com.zamypedia.ui.zamigos.tentar
import kotlinx.coroutines.launch

/** Nomes das telas (rotas). */
private object Rotas {
    const val ENTRAR = "entrar"
    const val CRIAR_CONTA = "criar_conta"
    const val PERFIL = "perfil"
    const val JARDIM = "jardim"
    const val LINHA_DO_TEMPO = "linha_do_tempo"
    const val OS_JARDINS = "os_jardins"
    const val ADICIONAR = "adicionar"
    const val EDITAR = "editar/{id}"
    const val PLANTA = "planta/{id}"
    const val CONFIGURACOES = "configuracoes"
    const val ALTERAR_PERFIL = "alterar_perfil"
    const val LEMBRETES = "lembretes"
    const val AVISOS = "avisos"
    const val GUIA = "guia"
    const val PRIVACIDADE = "privacidade"
    const val COPIA = "copia"
    const val NOTIFICACOES = "notificacoes"
    const val ZAMIGOS = "zamigos"
    const val COMENTARIOS = "comentarios/{id}"
}

/** As quatro abas da barra inferior, com os emojis pedidos no documento de requisitos. */
private enum class Aba(val rota: String, val emoji: String, val rotulo: String) {
    PERFIL(Rotas.PERFIL, "🏠", "Perfil"),
    JARDIM(Rotas.JARDIM, "🪴", "Meu Jardim"),
    LINHA(Rotas.LINHA_DO_TEMPO, "📋", "Linha do tempo"),
    OS_JARDINS(Rotas.OS_JARDINS, "🌱", "Os Jardins"),
}

@Composable
fun Navegacao(app: ZamypediaApp) {
    val nav = rememberNavController()
    val entradaAtual by nav.currentBackStackEntryAsState()
    val rotaAtual = entradaAtual?.destination?.route
    // A barra inferior só aparece nas quatro abas principais
    val mostrarBarra = Aba.entries.any { it.rota == rotaAtual }

    // Se já houve login neste aparelho, abre direto no Meu Jardim (funciona sem internet)
    // "remember" fixa a escolha: a tela inicial não deve mudar depois que o app já abriu
    val inicio = remember { if (app.sessao.estaLogado) Rotas.JARDIM else Rotas.ENTRAR }

    // As margens do topo (barra de status) ficam a cargo de cada tela, por isso zeramos aqui
    Scaffold(
        bottomBar = { if (mostrarBarra) BarraInferior(nav, rotaAtual) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { margens ->
        NavHost(nav, startDestination = inicio, modifier = Modifier.padding(margens)) {

            composable(Rotas.ENTRAR) {
                val vm: ContaViewModel = viewModel(factory = viewModelFactory { initializer { ContaViewModel(app) } })
                TelaEntrar(vm, aoEntrar = { irParaJardimLimpandoHistorico(nav) }, aoCriarConta = { nav.navigate(Rotas.CRIAR_CONTA) })
            }

            composable(Rotas.CRIAR_CONTA) {
                // Reaproveita o mesmo ViewModel da tela Entrar, para o e-mail digitado não se perder
                val entradaEntrar = remember(it) { nav.getBackStackEntry(Rotas.ENTRAR) }
                val vm: ContaViewModel = viewModel(
                    viewModelStoreOwner = entradaEntrar,
                    factory = viewModelFactory { initializer { ContaViewModel(app) } },
                )
                TelaCriarConta(vm, aoEntrar = { irParaJardimLimpandoHistorico(nav) }, aoVoltar = { nav.popBackStack() })
            }

            composable(Rotas.JARDIM) {
                val donoId = app.sessao.usuarioId ?: return@composable
                val vm: JardimViewModel = viewModel(factory = viewModelFactory { initializer { JardimViewModel(app.jardim, donoId, app.preferenciasJardim) } })
                PedirPermissaoDeAvisoUmaVez(app)
                val inicioCopia: InicioDaCopiaViewModel = viewModel(
                    key = "copia-$donoId",
                    factory = viewModelFactory { initializer { InicioDaCopiaViewModel(app, donoId) } },
                )
                InicioDaCopia(inicioCopia, aoAbrirCopia = { nav.navigate(Rotas.COPIA) })
                val espera by remember(donoId) { app.copia.observarEspera(donoId) }.collectAsState(initial = null)
                TelaMeuJardim(
                    vm,
                    aoAdicionar = { nav.navigate(Rotas.ADICIONAR) },
                    aoAbrirPlanta = { id -> nav.navigate("planta/$id") },
                    alertaDaCopia = app.copia.alerta(donoId, espera),
                    aoAbrirCopia = { nav.navigate(Rotas.COPIA) },
                )
            }

            composable(Rotas.ADICIONAR) {
                val donoId = app.sessao.usuarioId ?: return@composable
                val vm: EdicaoPlantaViewModel = viewModel(
                    factory = viewModelFactory { initializer { EdicaoPlantaViewModel(app.jardim, donoId, null, app.perfil.participa(donoId)) } },
                )
                TelaAdicionarPlanta(vm, aoTerminar = { nav.popBackStack() })
            }

            composable(Rotas.EDITAR, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entrada ->
                val donoId = app.sessao.usuarioId ?: return@composable
                val id = entrada.arguments?.getString("id") ?: return@composable
                val vm: EdicaoPlantaViewModel = viewModel(
                    factory = viewModelFactory { initializer { EdicaoPlantaViewModel(app.jardim, donoId, id, app.perfil.participa(donoId)) } },
                )
                TelaAdicionarPlanta(vm, aoTerminar = { nav.popBackStack() })
            }

            composable(Rotas.PLANTA, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entrada ->
                val id = entrada.arguments?.getString("id") ?: return@composable
                val vm: FichaViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            FichaViewModel(app.jardim, app.registros, id, app.sessao.usuarioId?.let(app.perfil::participa) == true)
                        }
                    },
                )
                TelaPlanta(
                    vm,
                    aoVoltar = { nav.popBackStack() },
                    aoEditar = { nav.navigate("editar/$it") },
                    aoAbrirGuia = { nav.navigate(Rotas.GUIA) },
                )
            }

            composable(Rotas.PERFIL) {
                val donoId = app.sessao.usuarioId ?: return@composable
                // O plantômetro conta as plantas do Meu Jardim e se atualiza sozinho
                val plantas by remember(donoId) { app.jardim.plantasDoDono(donoId) }.collectAsState(initial = emptyList())
                val registros by remember(donoId) { app.registros.observarDoDono(donoId) }.collectAsState(initial = emptyList())
                val feed = remember(plantas, registros) { Feed.montar(plantas, registros) }
                // Lido de novo cada vez que a aba aparece, por exemplo ao voltar de Alterar perfil
                val dados = remember(donoId) { app.perfil.ler(donoId) }
                val participa = remember(donoId) { app.perfil.participa(donoId) }
                val relacoes = if (participa) app.zamigos.relacoes.collectAsState().value else null
                val minhas = if (participa) app.zamigos.minhas.collectAsState().value else emptyMap()
                // Sem internet, o perfil aparece normalmente, só sem os números da nuvem
                LaunchedEffect(donoId) { if (participa) tentar { app.zamigos.atualizarPerfil() } }
                TelaPerfil(
                    dados,
                    app.sessao.arroba.orEmpty(),
                    plantas,
                    feed,
                    participa,
                    relacoes,
                    minhas,
                    aoAbrirZamigos = { nav.navigate(Rotas.ZAMIGOS) },
                    aoAbrirComentarios = { id -> nav.navigate("comentarios/$id") },
                    aoAbrirConfiguracoes = { nav.navigate(Rotas.CONFIGURACOES) },
                    aoAbrirPlanta = { id -> nav.navigate("planta/$id") },
                )
            }

            composable(Rotas.ALTERAR_PERFIL) {
                val donoId = app.sessao.usuarioId ?: return@composable
                val vm: AlterarPerfilViewModel = viewModel(
                    factory = viewModelFactory { initializer { AlterarPerfilViewModel(app.perfil, donoId, app.fila) } },
                )
                TelaAlterarPerfil(vm, app.sessao.arroba.orEmpty(), aoTerminar = { nav.popBackStack() })
            }

            composable(Rotas.CONFIGURACOES) {
                val escopo = rememberCoroutineScope()
                TelaConfiguracoes(
                    aoVoltar = { nav.popBackStack() },
                    aoAlterarPerfil = { nav.navigate(Rotas.ALTERAR_PERFIL) },
                    aoAbrirLembretes = { nav.navigate(Rotas.LEMBRETES) },
                    aoAbrirAvisos = { nav.navigate(Rotas.AVISOS) },
                    aoAbrirCopia = { nav.navigate(Rotas.COPIA) },
                    aoAbrirPrivacidade = { nav.navigate(Rotas.PRIVACIDADE) },
                    aoSair = {
                        escopo.launch {
                            // As publicações dos zamigos não ficam no celular depois de sair
                            app.sessao.usuarioId?.let { id -> tentar { app.zamigos.esquecerZamigos(id) } }
                            app.conta.sair()
                            nav.navigate(Rotas.ENTRAR) { popUpTo(nav.graph.id) { inclusive = true } }
                        }
                    },
                )
            }

            composable(Rotas.LEMBRETES) {
                TelaLembretes(app.preferenciasLembretes, aoMudar = app.fila::copiarPerfil, aoVoltar = { nav.popBackStack() })
            }

            composable(Rotas.COPIA) {
                val donoId = app.sessao.usuarioId ?: return@composable
                val vm: CopiaViewModel = viewModel(factory = viewModelFactory { initializer { CopiaViewModel(app, donoId) } })
                TelaCopia(vm, aoVoltar = { nav.popBackStack() })
            }

            composable(Rotas.AVISOS) { TelaAvisos(aoVoltar = { nav.popBackStack() }) }

            composable(Rotas.GUIA) { TelaGuia(aoVoltar = { nav.popBackStack() }) }

            composable(Rotas.LINHA_DO_TEMPO) {
                val donoId = app.sessao.usuarioId ?: return@composable
                val vm: LinhaDoTempoViewModel = viewModel(
                    factory = viewModelFactory { initializer { LinhaDoTempoViewModel(app, donoId) } },
                )
                TelaLinhaDoTempo(
                    vm,
                    aoAbrirNotificacoes = { nav.navigate(Rotas.NOTIFICACOES) },
                    aoAbrirZamigos = { nav.navigate(Rotas.ZAMIGOS) },
                    aoAbrirComentarios = { id -> nav.navigate("comentarios/$id") },
                )
            }

            composable(Rotas.NOTIFICACOES) {
                val donoId = app.sessao.usuarioId ?: return@composable
                val vm: NotificacoesViewModel = viewModel(
                    factory = viewModelFactory { initializer { NotificacoesViewModel(app, donoId) } },
                )
                TelaNotificacoes(vm, aoVoltar = { nav.popBackStack() }, aoAbrirComentarios = { id -> nav.navigate("comentarios/$id") })
            }

            composable(Rotas.ZAMIGOS) {
                val vm: ZamigosViewModel = viewModel(factory = viewModelFactory { initializer { ZamigosViewModel(app) } })
                TelaZamigos(vm, aoVoltar = { nav.popBackStack() })
            }

            composable(Rotas.COMENTARIOS, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entrada ->
                val id = entrada.arguments?.getString("id") ?: return@composable
                val vm: ComentariosViewModel = viewModel(factory = viewModelFactory { initializer { ComentariosViewModel(app, id) } })
                TelaComentarios(vm, aoVoltar = { nav.popBackStack() })
            }

            composable(Rotas.PRIVACIDADE) {
                val donoId = app.sessao.usuarioId ?: return@composable
                val vm: PrivacidadeViewModel = viewModel(
                    factory = viewModelFactory { initializer { PrivacidadeViewModel(app, donoId) } },
                )
                TelaPrivacidade(
                    vm,
                    aoVoltar = { nav.popBackStack() },
                    aoApagarConta = { nav.navigate(Rotas.ENTRAR) { popUpTo(nav.graph.id) { inclusive = true } } },
                )
            }

            composable(Rotas.OS_JARDINS) {
                TelaEmBreve("🌱", "Os Jardins", "O catálogo com fichas oficiais e anotações compartilhadas chega numa próxima entrega.")
            }
        }
    }
}

@Composable
private fun BarraInferior(nav: NavHostController, rotaAtual: String?) {
    NavigationBar {
        Aba.entries.forEach { aba ->
            NavigationBarItem(
                selected = rotaAtual == aba.rota,
                onClick = {
                    nav.navigate(aba.rota) {
                        // Evita acumular várias cópias da mesma aba ao trocar de aba
                        popUpTo(Rotas.JARDIM) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Text(aba.emoji, fontSize = 22.sp) },
                label = { Text(aba.rotulo, fontSize = 11.sp) },
            )
        }
    }
}

/** Depois de entrar, o Meu Jardim vira a primeira tela e o botão Voltar não leva de novo ao login. */
private fun irParaJardimLimpandoHistorico(nav: NavHostController) {
    nav.navigate(Rotas.JARDIM) { popUpTo(nav.graph.id) { inclusive = true } }
}

/**
 * No Android 13 ou mais novo, avisos precisam de autorização.
 * Pedimos uma única vez, ao abrir o Meu Jardim. Depois, só pela tela de Configurações.
 */
@Composable
private fun PedirPermissaoDeAvisoUmaVez(app: ZamypediaApp) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (!app.preferenciasLembretes.jaPediuPermissao) {
            app.preferenciasLembretes.jaPediuPermissao = true
            pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
