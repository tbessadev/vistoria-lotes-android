package br.ufc.vistoria

import android.app.Application
import br.ufc.vistoria.data.AppDatabase
import br.ufc.vistoria.data.Dados
import br.ufc.vistoria.data.Form
import br.ufc.vistoria.sync.SyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VistoriaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Converte vistorias criadas na versão anterior para o novo formulário (uma única vez).
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val dao = AppDatabase.get(this@VistoriaApp).dao()
            dao.semDados().forEach { v ->
                val r = Dados.daVersao1(v)
                val fotos = dao.fotos(v.id).groupBy({ it.categoria }, { it.legenda })
                val n = Form.pendencias(r, v.lat != null, fotos).size
                dao.atualizar(Dados.resumir(v, r, n))
            }
            // Ao abrir o app, tenta enviar o que estiver pendente (espera ter internet).
            SyncWorker.agendar(this@VistoriaApp)
        }
    }
}
