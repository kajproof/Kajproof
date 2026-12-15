package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class WorkProofRepository(
    private val context: Context,
    private val dao: WorkSubmissionDao,
    private val settingsPreferences: SettingsPreferences
) {
    val settingsFlow: Flow<AppSettings> = settingsPreferences.settingsFlow
    val submissionsFlow: Flow<List<WorkSubmissionEntity>> = dao.getAllSubmissions()

    suspend fun saveSettings(settings: AppSettings) {
        settingsPreferences.saveSettings(settings)
    }

    suspend fun setLanguage(language: AppLanguage) {
        settingsPreferences.setLanguage(language)
    }

    suspend fun updateWorkerName(workerName: String) {
        settingsPreferences.updateWorkerName(workerName)
    }

    /**
     * Copies a picked screenshot or captured camera URI into internal app storage (`files/proofs`)
     * so thumbnails persist in History and FileProvider can reliably grant read permission to WhatsApp.
     */
    suspend fun persistProofImages(uris: List<Uri>): List<File> = withContext(Dispatchers.IO) {
        val proofsDir = File(context.filesDir, "proofs").apply { mkdirs() }
        uris.mapNotNull { uri ->
            runCatching {
                val targetFile = File(proofsDir, "proof_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                }
                if (targetFile.exists() && targetFile.length() > 0L) targetFile else null
            }.getOrNull()
        }
    }

    suspend fun recordSubmission(
        workerName: String,
        workerId: String,
        category: WorkCategory,
        note: String,
        bossPhone: String,
        savedFiles: List<File>,
        deliveryChannel: String
    ): WorkSubmissionEntity {
        val entity = WorkSubmissionEntity(
            workerName = workerName.trim(),
            workerId = workerId.trim(),
            categoryKey = category.key,
            note = note.trim(),
            bossPhone = bossPhone.trim(),
            imagePaths = savedFiles.joinToString("|") { it.absolutePath },
            createdAtMillis = System.currentTimeMillis(),
            deliveryChannel = deliveryChannel
        )
        val rowId = dao.insertSubmission(entity)
        return entity.copy(id = rowId)
    }

    suspend fun deleteSubmission(submission: WorkSubmissionEntity) {
        dao.deleteById(submission.id)
        withContext(Dispatchers.IO) {
            submission.parsedImagePaths().forEach { path ->
                runCatching { File(path).delete() }
            }
        }
    }
}
