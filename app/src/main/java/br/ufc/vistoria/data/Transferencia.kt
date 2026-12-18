package br.ufc.vistoria.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Exporta uma vistoria (respostas, GPS e fotos) para um arquivo .zip que pode ser enviado a outro
 * vistoriador (WhatsApp, e-mail, Drive...) e importado em outro aparelho para continuar o preenchimento.
 * O identificador (uuid) é mantido, então a planilha continua com uma única linha para a vistoria.
 */
object Transferencia {
    private const val FORMATO = "diagnostico-ocupacional/vistoria"
    private const val VERSAO = 1

    data class Resultado(val vistoriaId: Long, val parcela: String, val atualizada: Boolean, val nFotos: Int)

    fun exportar(context: Context, v: Vistoria, fotos: List<Foto>, usuario: String): File {
        val dir = File(context.cacheDir, "exportar").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val nome = ("Rascunho_Parcela_${v.numeroLote}_${v.assentamento}").replace(Regex("[^A-Za-z0-9À-ú_-]+"), "_").take(80) + ".zip"
        val arq = File(dir, nome)
        val jv = JSONObject()
            .put("formato", FORMATO).put("versao", VERSAO)
            .put("exportado_em", System.currentTimeMillis()).put("exportado_por", usuario)
            .put("uuid", v.uuid).put("dados", JSONObject(v.dados.ifBlank { "{}" }))
            .put("lat", v.lat ?: JSONObject.NULL).put("lon", v.lon ?: JSONObject.NULL)
            .put("precisao", v.precisao?.toDouble() ?: JSONObject.NULL)
            .put("criado_em", v.criadoEm).put("atualizado_em", v.atualizadoEm)
            .put("termino_em", v.terminoEm ?: JSONObject.NULL)
        val jf = JSONArray()
        ZipOutputStream(arq.outputStream().buffered()).use { zip ->
            fotos.filter { File(it.caminho).exists() }.forEach { f ->
                val entrada = "fotos/${f.uuid}.jpg"
                jf.put(
                    JSONObject().put("uuid", f.uuid).put("arquivo", entrada).put("legenda", f.legenda)
                        .put("categoria", f.categoria).put("lat", f.lat ?: JSONObject.NULL).put("lon", f.lon ?: JSONObject.NULL)
                        .put("tirada_em", f.tiradaEm),
                )
                zip.putNextEntry(ZipEntry(entrada))
                File(f.caminho).inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
            jv.put("fotos", jf)
            zip.putNextEntry(ZipEntry("vistoria.json"))
            zip.write(jv.toString(2).toByteArray())
            zip.closeEntry()
        }
        return arq
    }

    /** Importa o arquivo. Se a vistoria já existir neste aparelho (mesmo uuid), ela é substituída pela versão importada. */
    suspend fun importar(context: Context, uri: Uri, usuario: String): Resultado {
        val dao = AppDatabase.get(context).dao()
        val tmp = File(context.cacheDir, "importar_${UUID.randomUUID()}").apply { mkdirs() }
        try {
            var json: JSONObject? = null
            val extraidos = HashMap<String, File>()
            val entrada = context.contentResolver.openInputStream(uri) ?: error("Não foi possível abrir o arquivo")
            ZipInputStream(entrada.buffered()).use { zip ->
                var e = zip.nextEntry
                while (e != null) {
                    val nome = e.name
                    if (nome == "vistoria.json") json = JSONObject(zip.readBytes().decodeToString())
                    else if (nome.startsWith("fotos/") && nome.endsWith(".jpg") && !nome.contains("..")) {
                        val f = File(tmp, "f_${extraidos.size}.jpg")
                        f.outputStream().use { zip.copyTo(it) }
                        extraidos[nome] = f
                    }
                    e = zip.nextEntry
                }
            }
            val j = json ?: error("Arquivo inválido: não é uma vistoria exportada pelo app")
            if (j.optString("formato") != FORMATO) error("Arquivo inválido: não é uma vistoria exportada pelo app")
            val uuid = j.getString("uuid")
            val dados = j.optJSONObject("dados") ?: JSONObject()
            val resp = LinkedHashMap<String, String>().apply { dados.keys().forEach { k -> put(k, dados.optString(k, "")) } }
            fun dbl(k: String) = if (j.isNull(k)) null else j.optDouble(k).takeIf { !it.isNaN() }
            val existente = dao.porUuid(uuid)
            val agora = System.currentTimeMillis()
            val base = (existente ?: Vistoria(uuid = uuid, criadoEm = j.optLong("criado_em", agora))).copy(
                lat = dbl("lat"), lon = dbl("lon"), precisao = dbl("precisao")?.toFloat(),
                atualizadoEm = agora, status = Status.RASCUNHO, erroSync = null,
                terminoEm = if (j.isNull("termino_em")) null else j.optLong("termino_em"),
            )
            val v = Dados.resumir(base, resp, existente?.pendencias ?: 0)
            val vid = if (existente == null) dao.inserir(v) else { dao.atualizar(v); v.id }
            // Fotos: substitui as do aparelho pelas do arquivo.
            if (existente != null) dao.fotos(vid).forEach { f -> dao.excluirFoto(f); File(f.caminho).delete() }
            val jf = j.optJSONArray("fotos") ?: JSONArray()
            var n = 0
            for (i in 0 until jf.length()) {
                val o = jf.getJSONObject(i)
                val origem = extraidos[o.optString("arquivo")] ?: continue
                val destino = File(Imagens.pasta(context), "foto_${UUID.randomUUID()}.jpg")
                origem.copyTo(destino, overwrite = true)
                dao.inserirFoto(
                    Foto(
                        vistoriaId = vid, uuid = o.optString("uuid", UUID.randomUUID().toString()), caminho = destino.absolutePath,
                        legenda = o.optString("legenda"), lat = if (o.isNull("lat")) null else o.optDouble("lat"),
                        lon = if (o.isNull("lon")) null else o.optDouble("lon"), tiradaEm = o.optLong("tirada_em", agora),
                        categoria = o.optString("categoria", "foto_entrada"),
                    ),
                )
                n++
            }
            val porCategoria = dao.fotos(vid).groupBy({ it.categoria }, { it.legenda })
            val nPend = Form.pendencias(resp, v.lat != null, porCategoria).size
            dao.vistoria(vid)?.let { dao.atualizar(it.copy(pendencias = nPend)) }
            val de = j.optString("exportado_por").ifBlank { "outro aparelho" }
            dao.inserirHistorico(listOf(Historico(vistoriaId = vid, uuidVistoria = uuid, campo = "(importação)", anterior = "", novo = "importada de $de para continuar o preenchimento", usuario = usuario, quando = agora)))
            return Resultado(vid, resp["parcela"].orEmpty(), existente != null, n)
        } finally {
            tmp.deleteRecursively()
        }
    }
}
