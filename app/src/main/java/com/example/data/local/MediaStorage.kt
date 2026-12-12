package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val MAX_UPLOAD_BYTES = 8 * 1024 * 1024 // 8 MB safety limit
private val ALLOWED_DOC_MIME_TYPES = setOf(
    "application/pdf",
    "text/plain",
    "text/markdown",
    "text/csv",
    "application/json",
    "text/html"
)

data class ValidatedUploadFile(
    val displayName: String,
    val mimeType: String,
    val bytes: ByteArray
)

class MediaStorage(private val context: Context) {
    private val mediaDir: File = File(context.applicationContext.filesDir, "darkgpt_media").apply {
        if (!exists()) mkdirs()
    }

    suspend fun saveBitmap(fileName: String, bitmap: Bitmap): File = withContext(Dispatchers.IO) {
        require(!bitmap.isRecycled) { "Cannot save recycled image." }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
        val file = File(mediaDir, safeName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        file
    }

    suspend fun saveTextArtifact(fileName: String, content: String): File = withContext(Dispatchers.IO) {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
        val file = File(mediaDir, safeName)
        file.writeText(content, Charsets.UTF_8)
        file
    }

    suspend fun loadTextArtifact(fileName: String): String? = withContext(Dispatchers.IO) {
        val target = resolveSafeFile(fileName) ?: return@withContext null
        if (!target.exists() || !target.isFile) return@withContext null
        target.readText(Charsets.UTF_8)
    }

    suspend fun saveVideoFrames(
        folderPrefix: String,
        frames: List<Bitmap>
    ): List<String> = withContext(Dispatchers.IO) {
        val safePrefix = folderPrefix.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val subDir = File(mediaDir, safePrefix).apply {
            if (!exists()) mkdirs()
        }
        frames.mapIndexedNotNull { index, bitmap ->
            if (bitmap.isRecycled) return@mapIndexedNotNull null
            val name = "$safePrefix/scene_${index + 1}.png"
            val outFile = File(subDir, "scene_${index + 1}.png")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            name
        }
    }

    // Low-RAM (3GB) friendly sampled decoding
    suspend fun loadBitmap(relativePath: String, maxDimension: Int = 720): Bitmap? = withContext(Dispatchers.IO) {
        val target = resolveSafeFile(relativePath) ?: return@withContext null
        if (!target.exists() || !target.isFile) return@withContext null
        decodeSampledBitmapFromFile(target.absolutePath, maxDimension)
    }

    suspend fun decodePickedImageLowRam(uri: Uri, maxDimension: Int = 1024): Bitmap = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        require(mime.isBlank() || mime.startsWith("image/")) {
            "Unsupported image file type."
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: throw IllegalStateException("Could not open selected photo.")

        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension, maxDimension)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        try {
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: OutOfMemoryError) {
            val lowRamOpts = BitmapFactory.Options().apply {
                inSampleSize = (sample * 2).coerceAtLeast(2)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, lowRamOpts)
            }
        } ?: throw IllegalStateException("Could not decode selected photo.")
    }

    suspend fun readAndValidateDocument(uri: Uri): ValidatedUploadFile = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty().ifBlank { "text/plain" }
        require(mime in ALLOWED_DOC_MIME_TYPES || mime.startsWith("text/")) {
            "Unsupported document format ($mime). Upload PDF, TXT, MD, CSV, or JSON."
        }

        var fileName = "document"
        var declaredSize = -1L
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) fileName = cursor.getString(nameIdx) ?: fileName
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) declaredSize = cursor.getLong(sizeIdx)
            }
        }
        require(declaredSize <= MAX_UPLOAD_BYTES) {
            "File is too large. Maximum supported size is 8 MB."
        }

        val bytes = resolver.openInputStream(uri)?.use { input ->
            val data = input.readBytes()
            require(data.isNotEmpty()) { "Selected document is empty." }
            require(data.size <= MAX_UPLOAD_BYTES) { "File exceeds 8 MB safety limit." }
            data
        } ?: throw IllegalStateException("Could not read selected document.")

        ValidatedUploadFile(
            displayName = fileName.take(80),
            mimeType = mime,
            bytes = bytes
        )
    }

    suspend fun saveBitmapToDeviceGallery(bitmap: Bitmap, title: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            require(!bitmap.isRecycled) { "Image is no longer available in memory." }
            val safeTitle = title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "DarkGPT" }
            val displayName = "${safeTitle}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/DarkGPT")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore gallery entry.")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            } ?: throw IllegalStateException("Could not write image to gallery.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success("Saved to Pictures/DarkGPT/$displayName")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loadVideoFrames(folderPrefix: String): List<Bitmap> = withContext(Dispatchers.IO) {
        val dir = resolveSafeFile(folderPrefix) ?: return@withContext emptyList()
        if (!dir.exists() || !dir.isDirectory) return@withContext emptyList()
        val files = dir.listFiles { file -> file.extension.equals("png", ignoreCase = true) }
            ?.sortedBy { it.name }
            .orEmpty()
        files.mapNotNull { decodeSampledBitmapFromFile(it.absolutePath, 960) }
    }

    suspend fun deleteCreationFiles(relativePath: String) = withContext(Dispatchers.IO) {
        val target = resolveSafeFile(relativePath) ?: return@withContext
        if (target.isDirectory) {
            target.deleteRecursively()
        } else if (target.exists()) {
            target.delete()
        }
    }

    suspend fun clearAllLocalMedia() = withContext(Dispatchers.IO) {
        mediaDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    suspend fun compressPaymentScreenshotToBase64(uri: Uri): String = withContext(Dispatchers.IO) {
        val raw = decodePickedImageLowRam(uri, maxDimension = 540)
        var scaled: Bitmap = raw
        try {
            val maxDim = 540
            if (raw.width > maxDim || raw.height > maxDim) {
                val ratio = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height)
                val targetW = (raw.width * ratio).toInt().coerceAtLeast(1)
                val targetH = (raw.height * ratio).toInt().coerceAtLeast(1)
                scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
            }
            val stream = java.io.ByteArrayOutputStream()
            var compressedBytes = ByteArray(0)
            for (quality in listOf(72, 60, 48, 36)) {
                stream.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, stream)
                compressedBytes = stream.toByteArray()
                if (compressedBytes.size <= 210_000) break
            }
            require(compressedBytes.isNotEmpty()) { "Could not read payment screenshot." }
            require(compressedBytes.size <= 250_000) { "Screenshot is too large. Please pick a smaller image." }
            android.util.Base64.encodeToString(compressedBytes, android.util.Base64.NO_WRAP)
        } finally {
            if (scaled !== raw && !scaled.isRecycled) {
                scaled.recycle()
            }
            if (!raw.isRecycled) {
                raw.recycle()
            }
        }
    }

    private fun decodeSampledBitmapFromFile(path: String, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim, maxDim)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeFile(path, opts)
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun resolveSafeFile(relativePath: String): File? {
        val clean = relativePath.trimStart('/')
        if (clean.contains("..")) return null
        val candidate = File(mediaDir, clean)
        return if (candidate.canonicalPath.startsWith(mediaDir.canonicalPath)) candidate else null
    }

    companion object {
        fun scaleDownSafely(bitmap: Bitmap, maxDimension: Int = 1024): Bitmap {
            require(!bitmap.isRecycled) { "Selected photo is no longer available. Please pick it again." }
            if (bitmap.width <= maxDimension && bitmap.height <= maxDimension) {
                return bitmap
            }
            val ratio = minOf(
                maxDimension.toFloat() / bitmap.width.coerceAtLeast(1),
                maxDimension.toFloat() / bitmap.height.coerceAtLeast(1)
            )
            val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        }

        fun decodeBase64BitmapLowRam(base64: String, maxDim: Int = 540): Bitmap? {
            if (base64.isBlank()) return null
            return try {
                val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
                var sample = 1
                while ((bounds.outHeight / 2) / sample >= maxDim && (bounds.outWidth / 2) / sample >= maxDim) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            } catch (_: Exception) {
                null
            } catch (_: OutOfMemoryError) {
                null
            }
        }
    }
}
