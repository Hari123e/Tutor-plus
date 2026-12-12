package com.example.data.auth

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

class TutorAuthStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isConfigured(): Boolean {
        val id = prefs.getString(KEY_TUTOR_ID, null)
        val hash = prefs.getString(KEY_PASSWORD_HASH, null)
        return !id.isNullOrBlank() && !hash.isNullOrBlank()
    }

    fun getConfiguredTutorId(): String? {
        return prefs.getString(KEY_TUTOR_ID, null)?.takeIf { it.isNotBlank() }
    }

    fun saveCredentials(tutorId: String, password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hash = hashPassword(password, salt)
        prefs.edit()
            .putString(KEY_TUTOR_ID, tutorId.trim())
            .putString(KEY_PASSWORD_SALT, saltB64)
            .putString(KEY_PASSWORD_HASH, hash)
            .apply()
    }

    fun verifyCredentials(tutorId: String, password: String): Boolean {
        val storedId = prefs.getString(KEY_TUTOR_ID, null) ?: return false
        val storedSalt = prefs.getString(KEY_PASSWORD_SALT, null) ?: return false
        val storedHash = prefs.getString(KEY_PASSWORD_HASH, null) ?: return false
        if (!storedId.equals(tutorId.trim(), ignoreCase = false)) return false
        val saltBytes = try {
            Base64.decode(storedSalt, Base64.NO_WRAP)
        } catch (_: Exception) {
            return false
        }
        val computed = hashPassword(password, saltBytes)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun hashPassword(password: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(password.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest.digest(), Base64.NO_WRAP)
    }

    companion object {
        private const val PREFS_NAME = "bindu_tutor_auth"
        private const val KEY_TUTOR_ID = "tutor_id"
        private const val KEY_PASSWORD_SALT = "password_salt"
        private const val KEY_PASSWORD_HASH = "password_hash"
    }
}
