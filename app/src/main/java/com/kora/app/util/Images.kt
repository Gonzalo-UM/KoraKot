package com.kora.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File

// 600 px alcanza para las tarjetas y mantiene cada foto en ~100 KB (se guarda dentro del documento)
const val MAX_DIMENSION = 600

/** Crea un archivo temporal en caché y devuelve el Uri para sacar una foto con la cámara. */
fun createCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "images").apply { mkdirs() }
    val file = File(dir, "foto_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/** Cache de imágenes ya decodificadas para que el scroll no las vuelva a procesar. */
private val imageCache = LruCache<String, ImageBitmap>(32)

/** Decodifica una imagen guardada como data URL (base64) dentro del card. */
fun decodeDataUrl(dataUrl: String): ImageBitmap? {
    imageCache.get(dataUrl)?.let { return it }
    val base64 = dataUrl.substringAfter("base64,", "").ifBlank { return null }
    val bytes = try {
        Base64.decode(base64, Base64.DEFAULT)
    } catch (_: IllegalArgumentException) {
        return null
    }
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val image = bitmap.asImageBitmap()
    imageCache.put(dataUrl, image)
    return image
}

/** Lee la orientación EXIF de la imagen (la cámara suele guardar los píxeles sin girar). */
private fun readExifOrientation(context: Context, uri: Uri): Int = try {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        ExifInterface(stream).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )
    } ?: ExifInterface.ORIENTATION_NORMAL
} catch (_: Exception) {
    ExifInterface.ORIENTATION_NORMAL
}

/** Aplica la rotación/espejado que indica el EXIF para que la foto no quede de lado. */
private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
        else -> return bitmap
    }
    return try {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also { rotated ->
            if (rotated !== bitmap) bitmap.recycle()
        }
    } catch (_: Exception) {
        bitmap
    }
}

/** Convierte un Uri de imagen en un data URL JPEG comprimido (misma idea que la app web). */
fun uriToDataUrl(context: Context, uri: Uri): String? {
    val decoded = try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        }
    } catch (_: Exception) {
        null
    } ?: return null

    // Endereza la foto según su EXIF antes de escalarla/guardarla
    val original = applyExifOrientation(decoded, readExifOrientation(context, uri))

    val scale = minOf(1f, MAX_DIMENSION.toFloat() / maxOf(original.width, original.height))
    val width = maxOf(1, (original.width * scale).toInt())
    val height = maxOf(1, (original.height * scale).toInt())
    val scaled = Bitmap.createScaledBitmap(original, width, height, true)
    if (scaled !== original) original.recycle()

    for (quality in intArrayOf(72, 60, 48, 36, 25)) {
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        val bytes = out.toByteArray()
        if (bytes.size <= 180_000) {
            scaled.recycle()
            return "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }
    }
    scaled.recycle()
    return null
}
