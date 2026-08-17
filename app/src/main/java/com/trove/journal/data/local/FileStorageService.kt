package com.trove.journal.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

class FileStorageService(private val context: Context) {

    val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    val rootDir: File by lazy {
        File(context.filesDir, "trove-data").apply {
            if (!exists()) mkdirs()
        }
    }

    val entriesDir: File by lazy {
        File(rootDir, "entries").apply {
            if (!exists()) mkdirs()
        }
    }

    val mediaDir: File by lazy {
        File(rootDir, "media").apply {
            if (!exists()) mkdirs()
        }
    }

    val audioDir: File by lazy {
        File(rootDir, "audio").apply {
            if (!exists()) mkdirs()
        }
    }

    val moodsDir: File by lazy {
        File(rootDir, "moods").apply {
            if (!exists()) mkdirs()
        }
    }

    val tagsDir: File by lazy {
        File(rootDir, "tags").apply {
            if (!exists()) mkdirs()
        }
    }

    val indexDir: File by lazy {
        File(rootDir, "index").apply {
            if (!exists()) mkdirs()
        }
    }

    val metadataDir: File by lazy {
        File(rootDir, "metadata").apply {
            if (!exists()) mkdirs()
        }
    }

    suspend fun atomicWrite(targetFile: File, content: String): Boolean = withContext(Dispatchers.IO) {
        val parent = targetFile.parentFile ?: rootDir
        if (!parent.exists()) parent.mkdirs()

        val tempFile = File(parent, "${targetFile.name}.${UUID.randomUUID()}.tmp")
        try {
            tempFile.outputStream().use { fos ->
                fos.write(content.toByteArray(Charsets.UTF_8))
                fos.flush()
                fos.fd.sync()
            }
            if (targetFile.exists()) {
                targetFile.delete()
            }
            tempFile.renameTo(targetFile)
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            e.printStackTrace()
            false
        }
    }

    suspend fun readFile(file: File): String? = withContext(Dispatchers.IO) {
        if (!file.exists() || !file.canRead()) return@withContext null
        try {
            file.readText(Charsets.UTF_8)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun deleteFile(file: File): Boolean = withContext(Dispatchers.IO) {
        if (file.exists()) file.delete() else true
    }

    suspend fun saveMediaFile(entryId: String, inputUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val entryMediaFolder = File(mediaDir, entryId).apply { if (!exists()) mkdirs() }
            val fileName = "image-${System.currentTimeMillis()}.jpg"
            val destFile = File(entryMediaFolder, fileName)

            context.contentResolver.openInputStream(inputUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            }
            "media/$entryId/$fileName"
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun getMediaFile(relativePath: String): File {
        return File(rootDir, relativePath)
    }

    suspend fun createAudioRecordingFile(entryId: String): File = withContext(Dispatchers.IO) {
        val entryAudioFolder = File(audioDir, entryId).apply { if (!exists()) mkdirs() }
        File(entryAudioFolder, "audio-${System.currentTimeMillis()}.m4a")
    }

    suspend fun getAudioFile(relativePath: String): File {
        return File(rootDir, relativePath)
    }
}
