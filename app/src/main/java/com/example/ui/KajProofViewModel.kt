package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AppDatabase
import com.example.data.AppLanguage
import com.example.data.AppSettings
import com.example.data.SettingsPreferences
import com.example.data.WorkCategory
import com.example.data.WorkProofRepository
import com.example.data.WorkSubmissionEntity
import com.example.util.WhatsAppLaunchResult
import com.example.util.WhatsAppSender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class PendingFallbackShare(
    val files: List<File>,
    val caption: String,
    val bossPhone: String
)

data class SubmitUiState(
    val selectedPhotos: List<Uri> = emptyList(),
    val workerName: String = "",
    val selectedCategory: WorkCategory = WorkCategory.DELIVERY,
    val workNote: String = "",
    val isSubmitting: Boolean = false,
    val pendingFallback: PendingFallbackShare? = null,
    val snackbarMessage: String? = null
)

class KajProofViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WorkProofRepository

    val settings: StateFlow<AppSettings>
    val submissions: StateFlow<List<WorkSubmissionEntity>>

    private val _submitState = MutableStateFlow(SubmitUiState())
    val submitState: StateFlow<SubmitUiState> = _submitState.asStateFlow()

    private var workerNameInitialized = false

    init {
        val db = AppDatabase.getInstance(application)
        val prefs = SettingsPreferences(application)
        repository = WorkProofRepository(application, db.workSubmissionDao(), prefs)

        settings = repository.settingsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppSettings()
        )

        submissions = repository.submissionsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

        viewModelScope.launch {
            repository.settingsFlow.collect { loaded ->
                if (!workerNameInitialized && loaded.workerName.isNotBlank()) {
                    workerNameInitialized = true
                    _submitState.update { state ->
                        if (state.workerName.isBlank()) state.copy(workerName = loaded.workerName) else state
                    }
                }
            }
        }
    }

    fun addPhotos(newUris: List<Uri>) {
        if (newUris.isEmpty()) return
        _submitState.update { state ->
            val merged = (state.selectedPhotos + newUris).distinct().take(MAX_PHOTOS)
            state.copy(selectedPhotos = merged)
        }
    }

    fun removePhoto(uri: Uri) {
        _submitState.update { state ->
            state.copy(selectedPhotos = state.selectedPhotos.filterNot { it == uri })
        }
    }

    fun updateWorkerName(value: String) {
        _submitState.update { it.copy(workerName = value) }
    }

    fun selectCategory(category: WorkCategory) {
        _submitState.update { it.copy(selectedCategory = category) }
    }

    fun updateWorkNote(value: String) {
        _submitState.update { it.copy(workNote = value) }
    }

    fun clearForm() {
        _submitState.update { state ->
            state.copy(
                selectedPhotos = emptyList(),
                workNote = ""
            )
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (settings.value.language == AppLanguage.BANGLA) {
                AppLanguage.ENGLISH
            } else {
                AppLanguage.BANGLA
            }
            repository.setLanguage(next)
        }
    }

    fun saveSettings(updated: AppSettings) {
        viewModelScope.launch {
            repository.saveSettings(updated)
            if (updated.workerName.isNotBlank()) {
                _submitState.update { it.copy(workerName = updated.workerName.trim()) }
            }
            val ctx = getApplication<Application>()
            val msg = if (updated.language == AppLanguage.BANGLA) {
                ctx.getString(R.string.msg_settings_saved_bn)
            } else {
                ctx.getString(R.string.msg_settings_saved_en)
            }
            showSnackbar(msg)
        }
    }

    fun submitWorkProof(context: Context, onMissingBossNumber: () -> Unit) {
        val currentSettings = settings.value
        val currentForm = _submitState.value
        val lang = currentSettings.language

        if (!currentSettings.isBossConfigured) {
            showSnackbar(
                context.getString(
                    if (lang == AppLanguage.BANGLA) R.string.err_no_boss_number_bn
                    else R.string.err_no_boss_number_en
                )
            )
            onMissingBossNumber()
            return
        }

        if (currentForm.selectedPhotos.isEmpty()) {
            showSnackbar(
                context.getString(
                    if (lang == AppLanguage.BANGLA) R.string.err_no_photo_bn
                    else R.string.err_no_photo_en
                )
            )
            return
        }

        val workerName = currentForm.workerName.trim()
        if (workerName.isEmpty()) {
            showSnackbar(
                context.getString(
                    if (lang == AppLanguage.BANGLA) R.string.err_no_worker_name_bn
                    else R.string.err_no_worker_name_en
                )
            )
            return
        }

        viewModelScope.launch {
            _submitState.update { it.copy(isSubmitting = true) }

            // Remember worker name automatically for next submission
            if (currentSettings.workerName != workerName) {
                repository.updateWorkerName(workerName)
            }

            val savedFiles = repository.persistProofImages(currentForm.selectedPhotos)
            if (savedFiles.isEmpty()) {
                _submitState.update { it.copy(isSubmitting = false) }
                showSnackbar(
                    context.getString(
                        if (lang == AppLanguage.BANGLA) R.string.err_no_photo_bn
                        else R.string.err_no_photo_en
                    )
                )
                return@launch
            }

            val now = System.currentTimeMillis()
            val caption = WhatsAppSender.formatWorkProofCaption(
                context = context,
                language = lang,
                workerName = workerName,
                workerId = currentSettings.workerId,
                category = currentForm.selectedCategory,
                note = currentForm.workNote.trim(),
                timestampMillis = now
            )

            val result = WhatsAppSender.sendToWhatsApp(
                context = context,
                bossPhone = currentSettings.bossPhone,
                files = savedFiles,
                caption = caption,
                preference = currentSettings.whatsAppPreference
            )

            when (result) {
                is WhatsAppLaunchResult.Launched -> {
                    repository.recordSubmission(
                        workerName = workerName,
                        workerId = currentSettings.workerId,
                        category = currentForm.selectedCategory,
                        note = currentForm.workNote.trim(),
                        bossPhone = currentSettings.bossPhone,
                        savedFiles = savedFiles,
                        deliveryChannel = result.channel
                    )
                    _submitState.update {
                        it.copy(
                            selectedPhotos = emptyList(),
                            workNote = "",
                            isSubmitting = false,
                            snackbarMessage = context.getString(
                                if (lang == AppLanguage.BANGLA) R.string.msg_sent_success_bn
                                else R.string.msg_sent_success_en
                            )
                        )
                    }
                }

                WhatsAppLaunchResult.WhatsAppNotInstalled -> {
                    // Still log submission so the user has it in history and can share via fallback
                    repository.recordSubmission(
                        workerName = workerName,
                        workerId = currentSettings.workerId,
                        category = currentForm.selectedCategory,
                        note = currentForm.workNote.trim(),
                        bossPhone = currentSettings.bossPhone,
                        savedFiles = savedFiles,
                        deliveryChannel = "SHARE_SHEET"
                    )
                    _submitState.update {
                        it.copy(
                            selectedPhotos = emptyList(),
                            workNote = "",
                            isSubmitting = false,
                            pendingFallback = PendingFallbackShare(
                                files = savedFiles,
                                caption = caption,
                                bossPhone = currentSettings.bossPhone
                            )
                        )
                    }
                }

                is WhatsAppLaunchResult.Error -> {
                    _submitState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun resendSubmission(context: Context, submission: WorkSubmissionEntity) {
        val currentSettings = settings.value
        val lang = currentSettings.language
        val files = submission.parsedImagePaths().map { File(it) }.filter { it.exists() }
        if (files.isEmpty()) {
            showSnackbar(
                context.getString(
                    if (lang == AppLanguage.BANGLA) R.string.err_no_photo_bn
                    else R.string.err_no_photo_en
                )
            )
            return
        }

        val targetPhone = currentSettings.bossPhone.ifBlank { submission.bossPhone }
        val caption = WhatsAppSender.formatWorkProofCaption(
            context = context,
            language = lang,
            workerName = submission.workerName,
            workerId = submission.workerId,
            category = WorkCategory.fromKey(submission.categoryKey),
            note = submission.note,
            timestampMillis = submission.createdAtMillis
        )

        val result = WhatsAppSender.sendToWhatsApp(
            context = context,
            bossPhone = targetPhone,
            files = files,
            caption = caption,
            preference = currentSettings.whatsAppPreference
        )

        when (result) {
            is WhatsAppLaunchResult.Launched -> {
                showSnackbar(
                    context.getString(
                        if (lang == AppLanguage.BANGLA) R.string.msg_sent_success_bn
                        else R.string.msg_sent_success_en
                    )
                )
            }
            WhatsAppLaunchResult.WhatsAppNotInstalled -> {
                _submitState.update {
                    it.copy(
                        pendingFallback = PendingFallbackShare(
                            files = files,
                            caption = caption,
                            bossPhone = targetPhone
                        )
                    )
                }
            }
            is WhatsAppLaunchResult.Error -> {
                showSnackbar(result.message)
            }
        }
    }

    fun deleteSubmission(submission: WorkSubmissionEntity) {
        viewModelScope.launch {
            repository.deleteSubmission(submission)
        }
    }

    fun dismissFallbackDialog() {
        _submitState.update { it.copy(pendingFallback = null) }
    }

    fun showSnackbar(message: String) {
        _submitState.update { it.copy(snackbarMessage = message) }
    }

    fun consumeSnackbar() {
        _submitState.update { it.copy(snackbarMessage = null) }
    }

    companion object {
        const val MAX_PHOTOS = 5
    }
}
