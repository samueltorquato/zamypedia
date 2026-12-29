// Arquivo: app/src/main/java/br/com/zamypedia/ui/zamigos/TelaLinhaDoTempo.kt
package br.com.zamypedia.ui.zamigos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import br.com.zamypedia.ZamypediaApp
import br.com.zamypedia.dados.Feed
import br.com.zamypedia.dados.local.PublicacaoRecebida
import br.com.zamypedia.dados.nuvem.PerfilZamigo
import br.com.zamypedia.ui.perfil.CartaoDoFeed
import br.com.zamypedia.ui.perfil.FotoPerfil
import br.com.zamypedia.ui.perfil.contar
import java.io.File
import java.time.LocalDate

/** Aba Linha do tempo: atualizações dos zamigos. Na primeira vez, explica o que é compartilhado e pede o aceite. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaLinhaDoTempo(
    vm: LinhaDoTempoViewModel,
    aoAbrirNotificacoes: () -> Unit,
    aoAbrirZamigos: () -> Unit,
    aoAbrirComentarios: (String) -> Unit,
) {
    val publicacoes by vm.publicacoes.collectAsState(initial = emptyList())
    // Busca novidades ao abrir a aba e ao voltar de outra tela
    LifecycleResumeEffect(Unit) {
        vm.atualizar()
        onPauseOrDispose { }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Linha do tempo") },
            actions = {
                if (vm.participa) {
                    TextButton(onClick = aoAbrirZamigos) { Text("Zamigos") }
                    TextButton(onClick = aoAbrirNotificacoes) {
                        BadgedBox(badge = { if (vm.temNotificacaoNova) Badge() }) { Text("🔔", fontSize = 20.sp) }
                    }
                }
            },
        )
    }) { margens ->
        Column(Modifier.padding(margens).fillMaxSize()) {
            if (vm.carregando) LinearProgressIndicator(Modifier.fillMaxWidth())
            vm.mensagem?.let { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }

            if (!vm.participa) {
                ConviteParaParticipar(podeTocar = !vm.carregando, aoParticipar = vm::participar)
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp)) {
                    if (publicacoes.isEmpty()) {
                        item {
                            Text(
                                "Nada por aqui ainda. Toque em Zamigos para seguir alguém pelo @.",
                                Modifier.padding(vertical = 24.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(publicacoes, key = { it.id }) { p ->
                        ItemDeZamigo(
                            p,
                            aoTocarNaPessoa = { vm.abrirPerfil(p.autorId) },
                            aoCurtir = { vm.curtir(p) },
                            aoComentar = { aoAbrirComentarios(p.id) },
                        )
                    }
                }
            }
        }
    }

    vm.perfilAberto?.let { CartaoDePerfil(it) { vm.perfilAberto = null } }
}

/** Texto de aceite (LGPD). Nada vai para a nuvem antes de a pessoa tocar no botão. */
@Composable
private fun ConviteParaParticipar(podeTocar: Boolean, aoParticipar: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("👥 Zamigos", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text("Siga outras pessoas do Zamiopédia para ver, curtir e comentar as atualizações dos jardins delas.")
        Titulo("O que vai para a nuvem")
        Text("• Seu perfil: @, nome, minibio e foto.")
        Text("• Só as plantas e os registros que você marcar com \"Compartilhar com zamigos\": ação, data, nome da planta e foto.")
        Titulo("Quem vê")
        Text("• Só quem você aceitar como seguidor. Dá para remover alguém quando quiser.")
        Text("• Quem recebe um pedido seu vê seu @ e seu nome.")
        Text("• Seu @ e seu nome aparecem nos comentários e curtidas que você fizer.")
        Text("• A equipe que administra o app tem acesso ao banco, no Supabase, para manutenção e para apagar conteúdo impróprio.")
        Titulo("Se mudar de ideia")
        Text("Em Configurações > Privacidade você deixa os Zamigos, e tudo o que compartilhou é apagado da nuvem.")
        Spacer(Modifier.height(20.dp))
        Button(onClick = aoParticipar, enabled = podeTocar, modifier = Modifier.fillMaxWidth()) {
            Text("Aceito participar")
        }
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, Modifier.padding(top = 16.dp, bottom = 4.dp), style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun ItemDeZamigo(p: PublicacaoRecebida, aoTocarNaPessoa: () -> Unit, aoCurtir: () -> Unit, aoComentar: () -> Unit) {
    val foto = fotoDaNuvem(p.foto)
    CartaoDoFeed(
        nome = p.autorNome ?: "@${p.autorArroba}",
        data = LocalDate.ofEpochDay(p.dataDia),
        acao = Feed.acaoDe(p.tipo),
        nomePlanta = p.nomePlanta,
        fotoPerfil = { FotoPerfil(fotoDaNuvem(p.autorFoto)?.path, Modifier.size(44.dp), tamanhoEmoji = 20) },
        foto = foto,
        aoTocarNaPessoa = aoTocarNaPessoa,
        rodape = {
            Row {
                TextButton(onClick = aoCurtir) {
                    Text((if (p.curti) "❤️ " else "🤍 ") + if (p.curtidas == 0) "curtir" else contar(p.curtidas, "curtida"))
                }
                TextButton(onClick = aoComentar) {
                    Text("💬 " + if (p.comentarios == 0) "comentar" else contar(p.comentarios, "comentário"))
                }
            }
        },
    )
}

/** Baixa a foto uma vez e guarda no celular. Enquanto não chega, ou sem internet, devolve null. */
@Composable
private fun fotoDaNuvem(caminho: String?): File? {
    val app = LocalContext.current.applicationContext as ZamypediaApp
    val arquivo by produceState<File?>(null, caminho) {
        value = null
        if (caminho != null) tentar { value = app.zamigos.foto(caminho) }
    }
    return arquivo
}

@Composable
private fun CartaoDePerfil(perfil: PerfilZamigo, aoFechar: () -> Unit) {
    AlertDialog(
        onDismissRequest = aoFechar,
        icon = { FotoPerfil(fotoDaNuvem(perfil.foto)?.path, Modifier.size(96.dp)) },
        title = { Text(perfil.nome ?: "@${perfil.arroba}") },
        text = {
            Column {
                Text("@${perfil.arroba}")
                perfil.minibio?.let { Text(it, Modifier.padding(top = 8.dp)) }
                Text("${perfil.seguidores} ${if (perfil.seguidores == 1) "seguidor" else "seguidores"} · ${perfil.seguindo} seguindo", Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = { TextButton(onClick = aoFechar) { Text("Fechar") } },
    )
}
