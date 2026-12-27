package app.homelibrary.data.contents

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

/** Распознаёт текст на фотографии содержания книги. */
class ContentsOcr(private val context: Context) {
    /** Читает текст со снимка и возвращает его как есть. */
    fun read(photo: File): String {
        val bitmap = decode(photo)?.let(::shrink) ?: return ""
        ensureTessData()
        val tess = TessBaseAPI()
        return try {
            val dataPath = File(context.filesDir, "tesseract").absolutePath
            if (!tess.init(dataPath, "rus+eng")) return ""
            tess.setImage(bitmap)
            tess.getUTF8Text().orEmpty()
        } finally {
            tess.recycle()
            bitmap.recycle()
        }
    }

    /** Копирует языковые файлы Tesseract во внутреннюю папку приложения. */
    private fun ensureTessData() {
        val dir = File(context.filesDir, "tesseract/tessdata").apply { mkdirs() }
        listOf("rus.traineddata", "eng.traineddata").forEach { name ->
            val target = File(dir, name)
            if (target.exists() && target.length() > 0L) return@forEach
            context.assets.open("tessdata/$name").use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
        }
    }

    /** Открывает снимок и поворачивает его по данным камеры. */
    private fun decode(photo: File): Bitmap? {
        val bitmap = BitmapFactory.decodeFile(photo.absolutePath) ?: return null
        val rotation = when (ExifInterface(photo).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (rotation == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    /** Уменьшает слишком большой снимок, чтобы распознавание не обрывалось. */
    private fun shrink(bitmap: Bitmap): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= 2000) return bitmap
        val scale = 2000f / longest
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
        if (scaled != bitmap) bitmap.recycle()
        return scaled
    }
}
