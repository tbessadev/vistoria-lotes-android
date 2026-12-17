package br.ufc.vistoria.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.BackoffPolicy
import br.ufc.vistoria.data.AppDatabase
import br.ufc.vistoria.data.Dados
import br.ufc.vistoria.data.Form
import br.ufc.vistoria.data.Prefs
import br.ufc.vistoria.data.Status
import br.ufc.vistoria.pdf.PdfVistoria
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = Prefs(applicationContext)
        if (!prefs.configurado) return@withContext Result.success()
        val dao = AppDatabase.get(applicationContext).dao()
        val client = DriveClient(prefs.urlScript, prefs.token)
        var falhou = false

        for (v in dao.porStatus(Status.PENDENTE)) {
            try {
                val fotos = dao.fotos(v.id)
                fotos.forEachIndexed { i, f ->
                    if (!f.enviada && File(f.caminho).exists()) {
                        val url = client.enviarFoto(v, f, i + 1)
                        dao.marcarFotoEnviada(f.id, url)
                    }
                }
                val r = Dados.ler(v.dados)
                val pend = Form.pendencias(r, v.lat != null, fotos.groupBy({ it.categoria }, { it.legenda })).map { it.texto }
                // Ficha PDF (a mesma do botão Exportar PDF) vai para a pasta da parcela; falha aqui não impede o envio dos dados.
                val pdf = try {
                    val arq = PdfVistoria.gerar(applicationContext, v, fotos)
                    client.enviarPdf(v, arq).also { arq.delete() }
                } catch (e: Exception) { "" }
                client.enviarVistoria(v, fotos.size, pend, pdf)
                // Só marca como sincronizada se não foi editada durante o envio.
                dao.marcarSincronizada(v.id, v.atualizadoEm, Status.SINCRONIZADO, System.currentTimeMillis())
            } catch (e: Exception) {
                falhou = true
                dao.registrarErro(v.id, e.message ?: e.javaClass.simpleName)
            }
        }
        // Histórico de alterações
        try {
            var lote = dao.historicoPendente()
            while (lote.isNotEmpty()) {
                client.enviarHistorico(lote)
                dao.marcarHistoricoEnviado(lote.map { it.id })
                lote = dao.historicoPendente()
            }
        } catch (e: Exception) {
            falhou = true
        }
        if (falhou && runAttemptCount < 5) Result.retry() else Result.success()
    }

    companion object {
        private const val NOME = "sincronizar"

        fun agendar(context: Context) {
            val prefs = Prefs(context)
            val req = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(if (prefs.soWifi) NetworkType.UNMETERED else NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(NOME, ExistingWorkPolicy.APPEND_OR_REPLACE, req)
        }

        fun emAndamento(context: Context): Flow<Boolean> =
            WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(NOME).map { l ->
                l.any { it.state == WorkInfo.State.RUNNING }
            }
    }
}
