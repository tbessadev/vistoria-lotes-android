package br.ufc.vistoria.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import br.ufc.vistoria.BuildConfig
import br.ufc.vistoria.R
import br.ufc.vistoria.data.Dados
import br.ufc.vistoria.data.Form
import br.ufc.vistoria.data.Fotos
import br.ufc.vistoria.data.Gps
import br.ufc.vistoria.data.Info
import br.ufc.vistoria.data.Foto
import br.ufc.vistoria.data.Vistoria
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Gera um relatório em PDF (A4) de uma vistoria, com dados e fotos. */
object PdfVistoria {
    private const val W = 595
    private const val H = 842
    private const val M = 40f
    private val VERDE = 0xFF636540.toInt()
    private val CINZA = 0xFF5F6368.toInt()
    private val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))

    fun gerar(context: Context, v: Vistoria, fotos: List<Foto>): File {
        val doc = PdfDocument()
        val e = Escritor(doc, v)

        e.logos(context)
        val r = Form.efetivas(Dados.ler(v.dados))
        val pend = Form.pendencias(Dados.ler(v.dados), v.lat != null, fotos.groupBy({ it.categoria }, { it.legenda }))
        e.titulo("Ficha de vistoria de parcela")
        e.linha("Parcela ${v.numeroLote}" + (if (v.nomeLote.isNotBlank()) " · ${v.nomeLote}" else ""), 14f, negrito = true)
        e.linha(listOf(r["assentamento"], r["municipio"], r["uf"]).filter { !it.isNullOrBlank() }.joinToString(" · "), 11f)
        e.linha(
            "Início: ${fmt.format(Date(v.criadoEm))}" + (v.terminoEm?.let { " · Término: ${fmt.format(Date(it))}" } ?: "") +
                " · Situação: " + (if (pend.isEmpty()) "completa" else "${pend.size} pendência(s)"),
            9f, cor = CINZA,
        )

        Form.ETAPAS.forEachIndexed { i, etapa ->
            e.secao("${i + 1}. ${etapa.titulo}")
            etapa.campos.forEach { c ->
                if (!c.se(r)) return@forEach
                when (c) {
                    is Gps -> if (v.lat != null && v.lon != null) {
                        e.campo("Coordenadas (lat, lon)", String.format(Locale.US, "%.6f, %.6f", v.lat, v.lon))
                        v.precisao?.let { e.campo("Precisão do GPS", "±${it.toInt()} m") }
                    } else e.campo("Coordenadas", "não registradas")
                    is Fotos -> {
                        val n = fotos.count { it.categoria == c.key }
                        if (n > 0) e.campo(c.rotulo, "$n foto(s) (ver anexo fotográfico)")
                    }
                    is Info -> {}
                    else -> {
                        val t = Form.valorTexto(c, r)
                        if (t.isNotBlank()) e.campo(c.rotulo, t)
                    }
                }
            }
        }

        if (pend.isNotEmpty()) {
            e.secao("Pendências")
            pend.forEach { e.paragrafo("• ${Form.ETAPAS[it.etapa].curto}: ${it.texto}") }
        }

        if (fotos.isNotEmpty()) {
            Form.FOTO_CATEGORIAS.forEach { (cat, rotulo) ->
                val lista = fotos.filter { it.categoria == cat }
                if (lista.isNotEmpty()) {
                    e.secao("Fotos · $rotulo")
                    e.fotos(lista)
                }
            }
            val outras = fotos.filter { it.categoria !in Form.FOTO_CATEGORIAS }
            if (outras.isNotEmpty()) { e.secao("Outras fotos"); e.fotos(outras) }
        }

        e.secao("Assinaturas")
        e.espaco(30f)
        e.assinaturas(r["ocu_nome"].orEmpty(), r["pesquisador"].orEmpty() + (r["vistoriador_id"]?.let { " · mat. $it" } ?: ""))

        e.fechar()
        val dir = File(context.cacheDir, "pdf").apply { mkdirs() }
        val nome = "Vistoria_Parcela_${v.numeroLote}_${v.assentamento}".replace(Regex("[^A-Za-z0-9À-ú_-]+"), "_").take(80) + ".pdf"
        val arq = File(dir, nome)
        FileOutputStream(arq).use { doc.writeTo(it) }
        doc.close()
        return arq
    }

    private class Escritor(val doc: PdfDocument, val v: Vistoria) {
        var pagina: PdfDocument.Page? = null
        lateinit var c: Canvas
        var y = 0f
        var n = 0
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val ph = Paint(Paint.ANTI_ALIAS_FLAG)

        init { novaPagina() }

        fun novaPagina() {
            pagina?.let { rodape(); doc.finishPage(it) }
            n++
            val pg = doc.startPage(PdfDocument.PageInfo.Builder(W, H, n).create())
            pagina = pg
            c = pg.canvas
            // Cabeçalho
            ph.reset(); ph.isAntiAlias = true
            ph.color = VERDE
            c.drawRect(0f, 0f, W.toFloat(), 28f, ph)
            ph.color = 0xFFFFFFFF.toInt(); ph.textSize = 10f; ph.typeface = Typeface.DEFAULT_BOLD
            c.drawText("Projeto Pertencer · TED INCRA/UFC · Departamento de Geografia", M, 18f, ph)
            val dir = "Lote ${v.numeroLote}"
            c.drawText(dir, W - M - ph.measureText(dir), 18f, ph)
            y = 56f
        }

        fun rodape() {
            ph.reset(); ph.isAntiAlias = true
            ph.color = CINZA; ph.textSize = 8f
            c.drawText("Gerado pelo app Diagnóstico Ocupacional v${BuildConfig.VERSION_NAME} em ${fmt.format(Date())}", M, H - 20f, ph)
            val t = "Página $n"
            c.drawText(t, W - M - ph.measureText(t), H - 20f, ph)
        }

        /** Logos da UFC, do Projeto Pertencer e do INCRA no topo da primeira página. */
        fun logos(context: Context) {
            val topo = y - 14f
            fun desenhar(res: Int, alt: Float, posicao: Int): Float {
                val b = BitmapFactory.decodeResource(context.resources, res) ?: return 0f
                val w = alt * b.width / b.height
                val x = when (posicao) {
                    0 -> M
                    1 -> (W - w) / 2
                    else -> W - M - w
                }
                ph.reset(); ph.isAntiAlias = true; ph.isFilterBitmap = true
                c.drawBitmap(b, null, RectF(x, topo, x + w, topo + alt), ph)
                b.recycle()
                return alt
            }
            desenhar(R.drawable.logo_ufc, 40f, 0)
            val altP = desenhar(R.drawable.logo_pertencer, 62f, 1)
            desenhar(R.drawable.logo_incra, 40f, 2)
            ph.reset(); ph.isAntiAlias = true
            ph.color = VERDE; ph.textSize = 8.5f; ph.typeface = Typeface.DEFAULT_BOLD
            c.drawText("Departamento de Geografia", M, topo + 52f, ph)
            y = topo + maxOf(altP, 56f) + 8f
            ph.color = 0xFFDDDDDD.toInt(); ph.strokeWidth = 0.8f
            c.drawLine(M, y, W - M, y, ph)
            y += 8f
        }

        fun garantir(alt: Float) { if (y + alt > H - 40f) novaPagina() }

        fun espaco(h: Float) { y += h }

        fun titulo(t: String) {
            linha(t, 18f, negrito = true, cor = VERDE)
            espaco(2f)
        }

        fun linha(t: String, tam: Float, negrito: Boolean = false, cor: Int = 0xFF202124.toInt()) {
            p.reset(); p.isAntiAlias = true
            p.textSize = tam; p.color = cor
            p.typeface = if (negrito) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            quebrar(t, W - 2 * M).forEach { l ->
                garantir(tam * 1.4f)
                y += tam
                c.drawText(l, M, y, p)
                y += tam * 0.4f
            }
        }

        fun secao(t: String) {
            garantir(40f)
            y += 10f
            linha(t.uppercase(Locale("pt", "BR")), 11f, negrito = true, cor = VERDE)
            p.color = VERDE; p.strokeWidth = 0.8f
            c.drawLine(M, y, W - M, y, p)
            y += 6f
        }

        /** Rótulo à esquerda (quebra dentro da coluna) e valor em negrito à direita, sem sobreposição. */
        fun campo(rotulo: String, valor: String) {
            val tam = 10.5f
            val col = 170f
            val passo = tam * 1.45f
            p.reset(); p.isAntiAlias = true; p.textSize = tam
            val rotulos = quebrar(rotulo, col - 10f)
            p.typeface = Typeface.DEFAULT_BOLD
            val linhas = quebrar(valor.ifBlank { "—" }, W - 2 * M - col)
            val n = maxOf(rotulos.size, linhas.size)
            garantir(n * passo)
            p.color = CINZA; p.typeface = Typeface.DEFAULT
            rotulos.forEachIndexed { i, l -> c.drawText(l, M, y + tam + i * passo, p) }
            p.color = 0xFF202124.toInt(); p.typeface = Typeface.DEFAULT_BOLD
            linhas.forEachIndexed { i, l -> c.drawText(l, M + col, y + tam + i * passo, p) }
            y += n * passo
        }

        fun assinaturas(entrevistado: String, vistoriador: String) {
            garantir(60f)
            val w = (W - 2 * M - 30f) / 2
            listOf(entrevistado.ifBlank { "Entrevistado(a)" } to "Entrevistado(a)", vistoriador.ifBlank { "Vistoriador(a)" } to "Vistoriador(a)")
                .forEachIndexed { i, (nome, papel) ->
                    val x = M + i * (w + 30f)
                    p.reset(); p.isAntiAlias = true; p.color = 0xFF202124.toInt(); p.strokeWidth = 0.8f
                    c.drawLine(x, y, x + w, y, p)
                    p.textSize = 9f; p.typeface = Typeface.DEFAULT_BOLD
                    c.drawText(quebrar(nome, w).first(), x, y + 12f, p)
                    p.typeface = Typeface.DEFAULT; p.color = CINZA; p.textSize = 8f
                    c.drawText(papel, x, y + 23f, p)
                }
            y += 34f
        }

        fun paragrafo(t: String) = t.split("\n").forEach { linha(it, 10.5f) }

        fun fotos(fotos: List<Foto>) {
            val gap = 12f
            val lw = (W - 2 * M - gap) / 2
            val lh = lw * 0.75f
            fotos.chunked(2).forEachIndexed { r, par ->
                garantir(lh + 34f)
                par.forEachIndexed { i, f ->
                    val x = M + i * (lw + gap)
                    val ordem = r * 2 + i + 1
                    desenharFoto(f.caminho, RectF(x, y, x + lw, y + lh))
                    p.reset(); p.isAntiAlias = true; p.textSize = 9f; p.color = 0xFF202124.toInt()
                    p.typeface = Typeface.DEFAULT_BOLD
                    val leg = "Foto $ordem" + if (f.legenda.isNotBlank()) ": ${f.legenda}" else ""
                    c.drawText(quebrar(leg, lw).first(), x, y + lh + 12f, p)
                    p.typeface = Typeface.DEFAULT; p.color = CINZA; p.textSize = 8f
                    val info = fmt.format(Date(f.tiradaEm)) +
                        if (f.lat != null && f.lon != null) String.format(Locale.US, " · %.5f, %.5f", f.lat, f.lon) else ""
                    c.drawText(info, x, y + lh + 23f, p)
                }
                y += lh + 34f
            }
        }

        private fun desenharFoto(caminho: String, r: RectF) {
            val arq = File(caminho)
            val bmp: Bitmap? = if (arq.exists()) {
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(caminho, o)
                var s = 1
                while (o.outWidth / (s * 2) >= 800) s *= 2
                BitmapFactory.decodeFile(caminho, BitmapFactory.Options().apply { inSampleSize = s })
            } else null
            p.reset(); p.isAntiAlias = true
            if (bmp == null) {
                p.color = 0xFFE0E0E0.toInt(); c.drawRect(r, p)
                return
            }
            // Ajusta a foto dentro do quadro mantendo a proporção.
            val esc = minOf(r.width() / bmp.width, r.height() / bmp.height)
            val w = bmp.width * esc
            val h = bmp.height * esc
            val dst = RectF(r.left + (r.width() - w) / 2, r.top + (r.height() - h) / 2, 0f, 0f)
            dst.right = dst.left + w; dst.bottom = dst.top + h
            p.isFilterBitmap = true
            c.drawBitmap(bmp, null, dst, p)
            bmp.recycle()
        }

        fun quebrar(t: String, largura: Float): List<String> {
            if (t.isEmpty()) return listOf("")
            val out = mutableListOf<String>()
            var atual = ""
            for (palavra in t.split(" ")) {
                val teste = if (atual.isEmpty()) palavra else "$atual $palavra"
                if (p.measureText(teste) <= largura) atual = teste
                else {
                    if (atual.isNotEmpty()) out.add(atual)
                    atual = palavra
                }
            }
            if (atual.isNotEmpty()) out.add(atual)
            return out
        }

        fun fechar() {
            pagina?.let { rodape(); doc.finishPage(it) }
            pagina = null
        }
    }
}
