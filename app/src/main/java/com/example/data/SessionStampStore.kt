package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Strictly device-local Session Stamp metadata & photo store.
 * Photos live under filesDir/stamps/ and are NEVER auto-uploaded to Firebase.
 */
class SessionStampStore(private val context: Context) {
    private val stampsDir: File by lazy {
        File(context.filesDir, "stamps").apply { if (!exists()) mkdirs() }
    }
    private val indexFile: File by lazy { File(stampsDir, "stamps_index.json") }

    private val _stamps = MutableStateFlow<List<SessionStampRecord>>(emptyList())
    val stamps: StateFlow<List<SessionStampRecord>> = _stamps.asStateFlow()

    suspend fun load() = withContext(Dispatchers.IO) {
        _stamps.value = readIndex()
    }

    suspend fun saveStamp(record: SessionStampRecord) = withContext(Dispatchers.IO) {
        val current = readIndex().toMutableList()
        current.removeAll { it.stampCode == record.stampCode }
        current.add(0, record)
        val trimmed = current.take(120)
        writeIndex(trimmed)
        _stamps.value = trimmed
    }

    suspend fun deleteStampPhoto(stampCode: String) = withContext(Dispatchers.IO) {
        val current = readIndex().map { rec ->
            if (rec.stampCode == stampCode) {
                rec.photoPath?.let { path -> runCatching { File(path).delete() } }
                rec.exportedCardPath?.let { path -> runCatching { File(path).delete() } }
                deleteExportVariants(stampCode)
                rec.copy(photoPath = null, exportedCardPath = null)
            } else rec
        }
        writeIndex(current)
        _stamps.value = current
    }

    suspend fun deleteStamp(stampCode: String) = withContext(Dispatchers.IO) {
        val current = readIndex()
        current.firstOrNull { it.stampCode == stampCode }?.let { rec ->
            rec.photoPath?.let { path -> runCatching { File(path).delete() } }
            rec.exportedCardPath?.let { path -> runCatching { File(path).delete() } }
            deleteExportVariants(stampCode)
        }
        val remaining = current.filterNot { it.stampCode == stampCode }
        writeIndex(remaining)
        _stamps.value = remaining
    }

    suspend fun deleteAllPhotos() = withContext(Dispatchers.IO) {
        val current = readIndex().map { rec ->
            rec.photoPath?.let { path -> runCatching { File(path).delete() } }
            rec.exportedCardPath?.let { path -> runCatching { File(path).delete() } }
            rec.copy(photoPath = null, exportedCardPath = null)
        }
        writeIndex(current)
        _stamps.value = current
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        runCatching { stampsDir.listFiles()?.forEach { it.delete() } }
        _stamps.value = emptyList()
    }

    suspend fun copyPickerPhotoToLocal(sourceUri: Uri, stampCode: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dest = File(stampsDir, "${stampCode}_photo.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            dest.absolutePath
        }.getOrNull()
    }

    fun newCameraPhotoFile(stampCode: String): File = File(stampsDir, "${stampCode}_photo.jpg")

    fun newExportedCardFile(stampCode: String, suffix: String = ""): File {
        val safeSuffix = suffix.trim().replace(Regex("[^a-zA-Z0-9_-]"), "")
        val fileName = if (safeSuffix.isEmpty()) "${stampCode}_card.png" else "${stampCode}_${safeSuffix}.png"
        return File(stampsDir, fileName)
    }

    private fun deleteExportVariants(stampCode: String) {
        if (stampCode.isBlank()) return
        runCatching {
            stampsDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("${stampCode}_") && file.name.endsWith(".png")) {
                    file.delete()
                }
            }
        }
    }

    private fun readIndex(): List<SessionStampRecord> = runCatching {
        if (!indexFile.exists()) return emptyList()
        val arr = JSONArray(indexFile.readText())
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    SessionStampRecord(
                        stampCode = obj.optString("stampCode"),
                        dateKey = obj.optString("dateKey"),
                        activityCategory = obj.optString("activityCategory", "Study"),
                        description = obj.optString("description"),
                        durationMinutes = obj.optInt("durationMinutes", 0),
                        completedAtEpochMs = obj.optLong("completedAtEpochMs", 0L),
                        photoPath = obj.optString("photoPath").takeIf { it.isNotBlank() },
                        exportedCardPath = obj.optString("exportedCardPath").takeIf { it.isNotBlank() },
                        streakDays = obj.optInt("streakDays", 0),
                        xpEarned = obj.optInt("xpEarned", 0),
                        urgesResisted = obj.optInt("urgesResisted", 0),
                        templateStyle = StampTemplateStyle.safeParse(obj.optString("templateStyle", "")).name,
                        aspectFormat = StampAspectFormat.safeParse(obj.optString("aspectFormat", "")).name
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun writeIndex(records: List<SessionStampRecord>) {
        runCatching {
            val arr = JSONArray()
            records.forEach { rec ->
                arr.put(
                    JSONObject().apply {
                        put("stampCode", rec.stampCode)
                        put("dateKey", rec.dateKey)
                        put("activityCategory", rec.activityCategory)
                        put("description", rec.description)
                        put("durationMinutes", rec.durationMinutes)
                        put("completedAtEpochMs", rec.completedAtEpochMs)
                        put("photoPath", rec.photoPath.orEmpty())
                        put("exportedCardPath", rec.exportedCardPath.orEmpty())
                        put("streakDays", rec.streakDays)
                        put("xpEarned", rec.xpEarned)
                        put("urgesResisted", rec.urgesResisted)
                        put("templateStyle", StampTemplateStyle.safeParse(rec.templateStyle).name)
                        put("aspectFormat", StampAspectFormat.safeParse(rec.aspectFormat).name)
                    }
                )
            }
            indexFile.writeText(arr.toString())
        }
    }
}
