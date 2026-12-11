package br.ufc.vistoria.sync

import android.util.Base64
import br.ufc.vistoria.data.Foto
import br.ufc.vistoria.data.Vistoria
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Envia os dados para o Google Apps Script publicado na conta Google do projeto.
 * O script grava cada vistoria como uma linha da planilha e as fotos numa pasta por lote no Drive.
 */
class DriveClient(private val url: String, private val token: String) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private fun post(body: JSONObject): JSONObject {
        body.put("token", token)
        val req = Request.Builder()
            .url(url)
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        http.newCall(req).execute().use { resp ->
            val texto = resp.body?.string().orEmpty()
            if (resp.code == 401 || resp.code == 403) throw IOException(
                "HTTP ${resp.code}: o Google pediu login. Publique o script como App da Web com " +
                    "\"Executar como: Eu\" e \"Quem pode acessar: Qualquer pessoa\" e use o URL que termina em /exec (não /dev)."
            )
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            val json = try {
                JSONObject(texto)
            } catch (e: Exception) {
                throw IOException("Resposta inesperada do servidor. Confira a URL do script e se ele foi publicado com acesso \"Qualquer pessoa\".")
            }
            if (!json.optBoolean("ok")) throw IOException(json.optString("erro", "Erro desconhecido no script"))
            return json
        }
    }

    fun ping(): String = post(JSONObject().put("acao", "ping")).optString("planilha", "")

    fun enviarVistoria(v: Vistoria, nFotos: Int) {
        val d = JSONObject()
            .put("uuid", v.uuid)
            .put("assentamento", v.assentamento)
            .put("lote", v.numeroLote)
            .put("nome_lote", v.nomeLote)
            .put("latitude", v.lat ?: JSONObject.NULL)
            .put("longitude", v.lon ?: JSONObject.NULL)
            .put("precisao_m", v.precisao?.toDouble() ?: JSONObject.NULL)
            .put("proprietario", v.proprietario)
            .put("beneficiario_original", v.beneficiarioOriginal)
            .put("cpf", v.cpf)
            .put("rg", v.rg)
            .put("documentos", v.documentos)
            .put("numeros_documentos", v.numerosDocumentos)
            .put("situacao", v.situacao)
            .put("usos", v.usos)
            .put("casas", v.casas)
            .put("cisternas", v.cisternas)
            .put("pocos_cacimbas", v.pocos)
            .put("currais_apriscos", v.currais)
            .put("galpoes_depositos", v.galpoes)
            .put("outras_construcoes", v.outrasConstrucoes)
            .put("n_fotos", nFotos)
            .put("observacoes", v.observacoes)
            .put("tecnico", v.tecnico)
            .put("criado_em", iso(v.criadoEm))
            .put("atualizado_em", iso(v.atualizadoEm))
        post(JSONObject().put("acao", "vistoria").put("dados", d))
    }

    /** Retorna o link da foto no Drive. */
    fun enviarFoto(v: Vistoria, f: Foto, ordem: Int): String {
        val bytes = File(f.caminho).readBytes()
        val d = JSONObject()
            .put("uuid_vistoria", v.uuid)
            .put("uuid_foto", f.uuid)
            .put("assentamento", v.assentamento)
            .put("lote", v.numeroLote)
            .put("nome_lote", v.nomeLote)
            .put("ordem", ordem)
            .put("legenda", f.legenda)
            .put("latitude", f.lat ?: JSONObject.NULL)
            .put("longitude", f.lon ?: JSONObject.NULL)
            .put("tirada_em", iso(f.tiradaEm))
            .put("mime", "image/jpeg")
            .put("base64", Base64.encodeToString(bytes, Base64.NO_WRAP))
        return post(JSONObject().put("acao", "foto").put("dados", d)).optString("url", "")
    }

    companion object {
        fun iso(t: Long): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(t))
    }
}
