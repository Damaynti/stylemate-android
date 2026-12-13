package app.stylemate.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlin.math.max
import kotlin.math.min

/**
 * Средний цвет фотографии: нужен эвристике распознавания цвета.
 * Картинка уменьшается до 24×24, чтобы не держать в памяти полноразмерный снимок.
 */
object ImageAverager {

    fun averageColor(context: Context, uriString: String): Int? {
        return try {
            val uri = Uri.parse(uriString)
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
            // если файл не прочитался как картинка — размеры будут отрицательными
            if (options.outWidth <= 0 || options.outHeight <= 0) {
                null
            } else {
                val scale = max(1, min(options.outWidth, options.outHeight) / 24)
                val bitmap = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = scale })
                }
                bitmap?.let { average(it) }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun average(bitmap: Bitmap): Int {
        var r = 0L
        var g = 0L
        var b = 0L
        var count = 0L
        val step = max(1, bitmap.width / 24)
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                r += (pixel shr 16) and 0xFF
                g += (pixel shr 8) and 0xFF
                b += pixel and 0xFF
                count++
                x += step
            }
            y += step
        }
        if (count == 0L) return 0xFFFFFF
        return ((r / count).toInt() shl 16) or ((g / count).toInt() shl 8) or (b / count).toInt()
    }
}
