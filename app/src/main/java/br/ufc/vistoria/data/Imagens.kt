package br.ufc.vistoria.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/** Guarda as fotos em armazenamento interno do app (não aparecem na galeria). */
object Imagens {
    private const val LADO_MAX = 1600
    private const val QUALIDADE = 80

    fun pasta(context: Context): File = File(context.filesDir, "fotos").apply { mkdirs() }

    fun novoArquivoTemporario(context: Context): File =
        File(pasta(context), "tmp_${UUID.randomUUID()}.jpg")

    /** Redimensiona, corrige a rotação e grava em JPEG. Retorna o arquivo final ou null. */
    fun processar(context: Context, origem: Uri): File? = try {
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
        val destino = File(pasta(context), "foto_${UUID.randomUUID()}.jpg")
        FileOutputStream(destino).use { bmp.compress(Bitmap.CompressFormat.JPEG, QUALIDADE, it) }
        if (bmp != bmp0) bmp0.recycle()
        bmp.recycle()
        destino
    } catch (e: Exception) {
        null
    }
}
