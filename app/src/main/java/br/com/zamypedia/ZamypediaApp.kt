// Arquivo: app/src/main/java/br/com/zamypedia/ZamypediaApp.kt
package br.com.zamypedia

import android.app.Application
import br.com.zamypedia.dados.JardimRepositorio
import br.com.zamypedia.dados.RegistrosRepositorio
import br.com.zamypedia.dados.local.BancoLocal
import br.com.zamypedia.dados.local.PerfilLocal
import br.com.zamypedia.dados.local.PreferenciasJardim
import br.com.zamypedia.dados.local.SessaoLocal
import br.com.zamypedia.dados.nuvem.ContaRepositorio
import br.com.zamypedia.dados.nuvem.Supabase
import br.com.zamypedia.lembretes.AvisoDiarioWorker
import br.com.zamypedia.lembretes.PreferenciasLembretes

/**
 * Criado uma única vez quando o app abre. Guarda as peças compartilhadas por todas as telas
 * (banco, sessão, preferências, conexão com o Supabase), para não criar várias cópias delas.
 */
class ZamypediaApp : Application() {
    lateinit var sessao: SessaoLocal
        private set
    // Criada só quando a primeira tela de conta precisar. Se o local.properties não tiver
    // o endereço do Supabase, o erro aparece na tela de login em vez de fechar o app.
    val conta: ContaRepositorio by lazy { ContaRepositorio(Supabase.criarCliente(), sessao) }
    lateinit var jardim: JardimRepositorio
        private set
    lateinit var registros: RegistrosRepositorio
        private set
    lateinit var preferenciasLembretes: PreferenciasLembretes
        private set
    lateinit var preferenciasJardim: PreferenciasJardim
        private set
    lateinit var perfil: PerfilLocal
        private set

    override fun onCreate() {
        super.onCreate()
        sessao = SessaoLocal(this)
        // Um único banco para o app inteiro
        val banco = BancoLocal.criar(this)
        jardim = JardimRepositorio(banco.plantaJardimDao())
        registros = RegistrosRepositorio(banco.registroDao())
        preferenciasLembretes = PreferenciasLembretes(this)
        preferenciasJardim = PreferenciasJardim(this)
        perfil = PerfilLocal(this)

        // Garante que o aviso diário esteja agendado. Se já estiver, nada muda.
        AvisoDiarioWorker.criarCanal(this)
        AvisoDiarioWorker.agendar(this, preferenciasLembretes.hora)
    }
}
