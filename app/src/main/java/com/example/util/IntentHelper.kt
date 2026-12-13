package com.example.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.File
import java.util.Locale

object IntentHelper {

    fun normalizeMeetingUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun openMeetingLink(context: Context, rawUrl: String): Boolean {
        val normalized = normalizeMeetingUrl(rawUrl)
        if (normalized.isEmpty()) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareOnWhatsApp(context: Context, message: String, chooserTitle: String = "Share via") {
        val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(whatsappIntent)
        } catch (_: ActivityNotFoundException) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(fallback, chooserTitle))
        }
    }

    fun dialPhone(context: Context, phoneNumber: String): Boolean {
        val cleaned = phoneNumber.trim()
        if (cleaned.isEmpty()) return false
        return try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(cleaned)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openWhatsAppChat(context: Context, phoneNumber: String, prefilledMessage: String = ""): Boolean {
        val digits = phoneNumber.filter { it.isDigit() }
        if (digits.isEmpty()) return false
        val encodedText = if (prefilledMessage.isNotBlank()) "?text=${Uri.encode(prefilledMessage)}" else ""
        val uri = Uri.parse("https://wa.me/$digits$encodedText")
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun sendEmail(context: Context, emailAddress: String, subject: String = "", body: String = ""): Boolean {
        val cleaned = emailAddress.trim()
        if (cleaned.isEmpty()) return false
        return try {
            val uri = Uri.parse(
                "mailto:${Uri.encode(cleaned)}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
            )
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openUpiPayment(
        context: Context,
        upiId: String,
        payeeName: String,
        amount: Double,
        transactionNote: String
    ): Boolean {
        val cleanUpi = upiId.trim()
        if (cleanUpi.isEmpty()) return false
        val amountStr = String.format(Locale.US, "%.2f", amount.coerceAtLeast(0.0))
        val uriBuilder = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", cleanUpi)
            .appendQueryParameter("pn", payeeName.ifBlank { "Bindu's Academy" })
            .appendQueryParameter("tn", transactionNote.ifBlank { "Tuition Fee" })
            .appendQueryParameter("cu", "INR")
        if (amount > 0.0) {
            uriBuilder.appendQueryParameter("am", amountStr)
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uriBuilder.build()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Pay via UPI App"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun saveBase64ImageToGallery(
        context: Context,
        base64: String,
        displayName: String = "academy_payment_qr"
    ): Boolean {
        if (base64.isBlank()) return false
        return try {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            val fileName = "${displayName}_${System.currentTimeMillis()}.webp"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/webp")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BinduAcademy")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(exportDir, fileName)
                file.writeBytes(bytes)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "image/*"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(share, "Save or Share QR Code"))
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun buildAcademyInviteUrl(academyCode: String): String {
        val clean = academyCode.trim().uppercase()
        return "https://bindusacademy.app/?code=${Uri.encode(clean)}"
    }

    fun buildAcademyInviteMessage(academyName: String, academyCode: String): String {
        val cleanName = academyName.ifBlank { "Bindu's Academy" }
        val cleanCode = academyCode.trim().uppercase()
        val url = buildAcademyInviteUrl(cleanCode)
        val deepLink = "bindusacademy://join?code=${Uri.encode(cleanCode)}"
        return buildString {
            appendLine("Welcome to $cleanName!")
            appendLine()
            appendLine("Academy Code: $cleanCode")
            appendLine("Tap to join in the app: $deepLink")
            appendLine("Invite Link: $url")
            appendLine()
            append("Open Bindu's Academy -> Student Mode, enter Code $cleanCode and your Name to see your live classes, attendance calendar, homework & fees.")
        }
    }

    fun shareCsvFile(context: Context, fileName: String, csvContent: String): Boolean {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, fileName)
            file.writeText(csvContent, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, fileName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Attendance CSV"))
            true
        } catch (_: Exception) {
            false
        }
    }
}
