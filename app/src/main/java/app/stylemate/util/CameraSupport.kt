package app.stylemate.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

/**
 * Работа с системной камерой.
 *
 * Особенности, из-за которых приложение падало:
 * 1. authority в манифесте и в getUriForFile должны совпадать буквально.
 * 2. Файл должен существовать до запуска камеры, иначе MediaStore пишет в null.
 * 3. На Android 11+ без <queries> камера не видит наш FileProvider — добавлен в манифест.
 * 4. Камера может быть отключена или отсутствовать — это надо проверять, а не падать.
 */
object CameraSupport {

    /** Authority должен совпадать с `${applicationId}.fileprovider` из манифеста,
     *  поэтому берём его из packageName, а не хардкодим строку. */
    private fun authority(context: Context) = "${context.packageName}.fileprovider"

    /** Есть ли на устройстве приложение, которое умеет делать снимок. */
    fun isAvailable(context: Context): Boolean {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        return context.packageManager.resolveActivity(intent, 0) != null
    }

    /** Создаёт пустой файл во временной папке и возвращает URI для камеры. */
    fun createImageTarget(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "photo_${System.currentTimeMillis()}.jpg")
        file.createNewFile()
        val uri = FileProvider.getUriForFile(context, authority(context), file)
        return file to uri
    }
}
