package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.AppLanguage
import com.example.data.WhatsAppPreference
import com.example.data.WorkCategory
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface WhatsAppLaunchResult {
    data class Launched(val channel: String) : WhatsAppLaunchResult
    data object WhatsAppNotInstalled : WhatsAppLaunchResult
    data class Error(val message: String) : WhatsAppLaunchResult
}

object WhatsAppSender {

    private const val PKG_WHATSAPP = "com.whatsapp"
    private const val PKG_WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    fun fileProviderAuthority(): String = "${BuildConfig.APPLICATION_ID}.fileprovider"

    fun createCameraCaptureFile(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val photoFile = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, fileProviderAuthority(), photoFile)
        return photoFile to uri
    }

    fun getContentUrisForFiles(context: Context, files: List<File>): ArrayList<Uri> {
        val authority = fileProviderAuthority()
        val uris = ArrayList<Uri>()
        files.filter { it.exists() }.forEach { file ->
            uris.add(FileProvider.getUriForFile(context, authority, file))
        }
        return uris
    }

    fun normalizePhoneDigits(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        // Convenience helper for Bangladesh 11-digit local mobile numbers (01XXXXXXXXX -> 8801XXXXXXXXX)
        return if (digits.length == 11 && digits.startsWith("01")) {
            "88$digits"
        } else {
            digits
        }
    }

    fun formatWorkProofCaption(
        context: Context,
        language: AppLanguage,
        workerName: String,
        workerId: String,
        category: WorkCategory,
        note: String,
        timestampMillis: Long
    ): String {
        val dateText = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
            .format(Date(timestampMillis))
        val categoryLabel = context.getString(category.labelRes(language))

        return buildString {
            if (language == AppLanguage.BANGLA) {
                append("✅ কাজের রিপোর্ট (Trust Agency Work Submit)\n")
                append("👤 কর্মীর নাম: $workerName")
                if (workerId.isNotBlank()) append(" ($workerId)")
                append("\n")
                append("🏷️ কাজের ধরন: $categoryLabel\n")
                append("🕒 সময়: $dateText")
                if (note.isNotBlank()) {
                    append("\n📝 বিবরণ: $note")
                }
            } else {
                append("✅ Work Proof Report (Trust Agency Work Submit)\n")
                append("👤 Worker: $workerName")
                if (workerId.isNotBlank()) append(" ($workerId)")
                append("\n")
                append("🏷️ Category: $categoryLabel\n")
                append("🕒 Time: $dateText")
                if (note.isNotBlank()) {
                    append("\n📝 Note: $note")
                }
            }
        }
    }

    fun sendToWhatsApp(
        context: Context,
        bossPhone: String,
        files: List<File>,
        caption: String,
        preference: WhatsAppPreference
    ): WhatsAppLaunchResult {
        val contentUris = getContentUrisForFiles(context, files)
        if (contentUris.isEmpty()) {
            return WhatsAppLaunchResult.Error("No valid image files to share.")
        }

        val targetPackage = resolveWhatsAppPackage(context, preference)
            ?: return WhatsAppLaunchResult.WhatsAppNotInstalled

        val cleanDigits = normalizePhoneDigits(bossPhone)
        val jid = "$cleanDigits@s.whatsapp.net"

        val intent = if (contentUris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, contentUris.first())
                clipData = ClipData.newRawUri("WorkProof", contentUris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, contentUris)
                val clip = ClipData.newRawUri("WorkProof", contentUris.first())
                contentUris.drop(1).forEach { uri -> clip.addItem(ClipData.Item(uri)) }
                clipData = clip
            }
        }.apply {
            setPackage(targetPackage)
            putExtra("jid", jid)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(intent)
            val channel = if (targetPackage == PKG_WHATSAPP_BUSINESS) "WHATSAPP_BUSINESS" else "WHATSAPP"
            WhatsAppLaunchResult.Launched(channel)
        }.getOrElse { throwable ->
            WhatsAppLaunchResult.Error(throwable.localizedMessage ?: "Failed to open WhatsApp")
        }
    }

    fun launchSystemShareFallback(
        context: Context,
        files: List<File>,
        caption: String,
        chooserTitle: String
    ): Boolean {
        val contentUris = getContentUrisForFiles(context, files)
        if (contentUris.isEmpty()) return false

        val shareIntent = if (contentUris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, contentUris.first())
                clipData = ClipData.newRawUri("WorkProof", contentUris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, contentUris)
                val clip = ClipData.newRawUri("WorkProof", contentUris.first())
                contentUris.drop(1).forEach { uri -> clip.addItem(ClipData.Item(uri)) }
                clipData = clip
            }
        }.apply {
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun launchWhatsAppWebFallback(
        context: Context,
        bossPhone: String,
        caption: String
    ): Boolean {
        val cleanDigits = normalizePhoneDigits(bossPhone)
        val encodedText = URLEncoder.encode(caption, "UTF-8")
        val uri = Uri.parse("https://wa.me/$cleanDigits?text=$encodedText")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun resolveWhatsAppPackage(context: Context, preference: WhatsAppPreference): String? {
        val hasPersonal = isPackageInstalled(context, PKG_WHATSAPP)
        val hasBusiness = isPackageInstalled(context, PKG_WHATSAPP_BUSINESS)
        return when (preference) {
            WhatsAppPreference.PERSONAL -> if (hasPersonal) PKG_WHATSAPP else if (hasBusiness) PKG_WHATSAPP_BUSINESS else null
            WhatsAppPreference.BUSINESS -> if (hasBusiness) PKG_WHATSAPP_BUSINESS else if (hasPersonal) PKG_WHATSAPP else null
            WhatsAppPreference.AUTO -> if (hasPersonal) PKG_WHATSAPP else if (hasBusiness) PKG_WHATSAPP_BUSINESS else null
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }
}
