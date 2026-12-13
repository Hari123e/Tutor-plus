package com.example.data.auth

import android.content.Context

data class TutorAcademySettings(
    val academyName: String = "Bindu's Academy",
    val tutorName: String = "Bindu",
    val phone: String = "",
    val whatsapp: String = "",
    val email: String = "",
    val callingHours: String = "",
    val upiId: String = "",
    val paymentQrBase64: String = "",
    val systemAlertsEnabled: Boolean = true
)

class TutorAcademySettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "bindu_academy_settings",
        Context.MODE_PRIVATE
    )

    fun load(): TutorAcademySettings {
        return TutorAcademySettings(
            academyName = prefs.getString("academy_name", null)?.takeIf { it.isNotBlank() } ?: "Bindu's Academy",
            tutorName = prefs.getString("tutor_name", null)?.takeIf { it.isNotBlank() } ?: "Bindu",
            phone = prefs.getString("tutor_phone", "") ?: "",
            whatsapp = prefs.getString("tutor_whatsapp", "") ?: "",
            email = prefs.getString("tutor_email", "") ?: "",
            callingHours = prefs.getString("calling_hours", "") ?: "",
            upiId = prefs.getString("upi_id", "") ?: "",
            paymentQrBase64 = prefs.getString("payment_qr_base64", "") ?: "",
            systemAlertsEnabled = prefs.getBoolean("system_alerts_enabled", true)
        )
    }

    fun save(settings: TutorAcademySettings) {
        prefs.edit()
            .putString("academy_name", settings.academyName.trim().ifEmpty { "Bindu's Academy" })
            .putString("tutor_name", settings.tutorName.trim().ifEmpty { "Bindu" })
            .putString("tutor_phone", settings.phone.trim())
            .putString("tutor_whatsapp", settings.whatsapp.trim())
            .putString("tutor_email", settings.email.trim())
            .putString("calling_hours", settings.callingHours.trim())
            .putString("upi_id", settings.upiId.trim())
            .putString("payment_qr_base64", settings.paymentQrBase64)
            .putBoolean("system_alerts_enabled", settings.systemAlertsEnabled)
            .apply()
    }

    fun setSystemAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("system_alerts_enabled", enabled).apply()
    }
}
