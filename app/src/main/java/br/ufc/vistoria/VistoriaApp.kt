package br.ufc.vistoria

import android.app.Application
import br.ufc.vistoria.sync.SyncWorker

class VistoriaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Ao abrir o app, tenta enviar o que estiver pendente (espera ter internet).
        SyncWorker.agendar(this)
    }
}
