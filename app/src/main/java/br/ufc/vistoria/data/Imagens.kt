package br.ufc.vistoria.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.LocaleOutputStream
import java.util.UUID

/** Guarda as fotos em armazenamento interno do app (não aparecem na galeria). */
object Imagens {
    private const val LADO_MAX = 1600
    private const val QUALIDADE = 80

    fun pasta(context: Context): File = File(context.filesDir, "fotos").apply { mkdirs() }

    fun novoArquivoTemporario(context: Context): File =
        File(pasta(context), "tmp_${UUID.randomUUID()}.jpg")

    /** Dados gravados sobre a foto. */
    data class Carimbo(
        val lat: Double?,
        val lon: Double?,
        val precisao: Float?,
        val quando: Long,
        val fonte: String,
        val lote: String,
        val assentamento: String,
    )

    /** Coordenada e data já gravadas na própria foto (fotos da galeria), se houver. */
    fun lerExif(context: Context, origem: Uri): Triple<Double, Double, Long?>? = try {
        context.contentResolver.openInputStream(origem)?.use { st ->
            val ex = ExifInterface(st)
            val ll = ex.latLong ?: return@use null
            val data = ex.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)?.let {
                try { java.text.SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).parse(it)?.time } catch (e: Exception) { null }
            }
            Triple(ll[0], ll[1], data)
        }
    } catch (e: Exception) {
        null
    }

    /** Redimensiona, corrige a rotação, carimba as coordenadas e grava em JPEG com GPS no EXIF. */
    fun processar(context: Context, origem: Uri, carimbo: Carimbo? = null): File? = try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(origem)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var amostra = 1
        while (opts.outWidth / (amostra * 2) >= LADO_MAX || opts.outHeight / (amostra * 2) >= LADO_MAX) amostra *= 2
        val bmp0 = context.contentResolver.openInputStream(origem)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = amostra })
        } ?: return null
        val rotacao = context.contentResolver.openInputStream(origem)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        val escala = minOf(1f, LADO_MAX.toFloat() / maxOf(bmp0.width, bmp0.height))
        val m = Matrix().apply { postScale(escala, escala); postRotate(rotacao) }
        val bmp = Bitmap.createBitmap(bmp0, 0, 0, bmp0.width, bmp0.height, m, true)
            .let { if (it.isMutable) it else it.copy(Bitmap.Config.ARGB_8888, true) }
        if (carimbo != null) carimbar(bmp, carimbo)
        val destino = File(pasta(context), "foto_${UUID.randomUUID()}.jpg")
        FileOutputStream(destino).use { bmp.compress(Bitmap.CompressFormat.JPEG, QUALIDADE, it) }
        if (bmp != bmp0) bmp0.recycle()
        bmp.recycle()
        if (carimbo != null) gravarExif(destino, carimbo)
        destino
    } catch (e: Exception) {
        null
    }

    private fun linhas(c: Carimbo): List<String> {
        val data = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("pt", "BR")).format(Date(c.quando))
        val coord = if (c.lat != null && c.lon != null) {
            String.format(Locale.US, "Lat %.6f   Lon %.6f", c.lat, c.lon) +
                (c.precisao?.let { "   (±${it.toInt()} m)" } ?: "")
        } else "Sem coordenadas GPS"
        val lote = listOf(
            if (c.lote.isNotBlank()) "Lote ${c.lote}" else "",
            c.assentamento,
        ).filter { it.isNotBlank() }.joinToString(" · ")
        return listOfNotNull(
            coord,
            "$data · ${c.fonte}",
            lote.ifBlank { null },
        )
    }

    /** Desenha uma faixa no rodapé da foto com coordenadas, data e lote. */
    private fun carimbar(bmp: Bitmap, c: Carimbo) {
        val canvas = Canvas(bmp)
        val tam = maxOf(14f, bmp.width / 40f)
        val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = tam
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(2f, 1f, 1f, Color.BLACK)
        }
        val ls = linhas(c)
        val pad = tam * 0.6f
        val alt = ls.size * tam * 1.3f + pad * 2
        val fundo = Paint().apply { color = Color.argb(150, 0, 0, 0) }
        canvas.drawRect(0f, bmp.height - alt, bmp.width.toFloat(), bmp.height.toFloat(), fundo)
        var y = bmp.height - alt + pad + tam
        ls.forEach { l ->
            canvas.drawText(l, pad, y, texto)
            y += tam * 1.3f
        }
    }

    private fun gravarExif(arq: File, c: Carimbo) {
        try {
            val ex = ExifInterface(arq.absolutePath)
            if (c.lat != null && c.lon != null) ex.setLatLong(c.lat, c.lon)
            val d = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).format(Date(c.quando))
            ex.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, d)
            ex.setAttribute(ExifInterface.TAG_DATETIME, d)
            ex.setAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION, linhas(c).joinToString(" | "))
            ex.setAttribute(ExifInterface.TAG_SOFTWARE, "Vistoria de Lotes")
            ex.saveAttributes()
        } catch (e: Exception) {
            // Metadados são um extra; a foto já está salva.
        }
    }
}
