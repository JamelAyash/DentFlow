package com.example.data.local

import android.content.Context
import android.util.Base64
import com.example.data.model.UserRole
import java.security.MessageDigest
import java.security.SecureRandom

data class PinConfigState(
    val isDoctorPinSet: Boolean = false,
    val isReceptionPinSet: Boolean = false,
    val lockOnLaunch: Boolean = true
)

class StaffPinManager(
    context: Context,
    private val clinicId: String
) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "clinic_staff_pin_prefs",
        Context.MODE_PRIVATE
    )

    private fun keyHash(role: UserRole): String = "pin_hash_${clinicId}_${role.key}"
    private fun keySalt(role: UserRole): String = "pin_salt_${clinicId}_${role.key}"
    private fun keyLockOnLaunch(): String = "pin_lock_launch_$clinicId"

    fun getConfig(): PinConfigState = PinConfigState(
        isDoctorPinSet = !prefs.getString(keyHash(UserRole.DOCTOR), null).isNullOrBlank(),
        isReceptionPinSet = !prefs.getString(keyHash(UserRole.RECEPTIONIST), null).isNullOrBlank(),
        lockOnLaunch = prefs.getBoolean(keyLockOnLaunch(), true)
    )

    fun isPinSet(role: UserRole): Boolean =
        !prefs.getString(keyHash(role), null).isNullOrBlank()

    fun setPin(role: UserRole, pin: String) {
        require(pin.length == 4 && pin.all(Char::isDigit)) { "يجب أن يتكون الرمز من 4 أرقام" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = computeHash(pin, salt)
        prefs.edit()
            .putString(keySalt(role), Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(keyHash(role), hash)
            .apply()
    }

    fun clearPin(role: UserRole) {
        prefs.edit()
            .remove(keySalt(role))
            .remove(keyHash(role))
            .apply()
    }

    fun setLockOnLaunch(enabled: Boolean) {
        prefs.edit().putBoolean(keyLockOnLaunch(), enabled).apply()
    }

    fun verifyPin(role: UserRole, candidatePin: String): Boolean {
        val storedHash = prefs.getString(keyHash(role), null) ?: return false
        val saltB64 = prefs.getString(keySalt(role), null) ?: return false
        val salt = try {
            Base64.decode(saltB64, Base64.NO_WRAP)
        } catch (_: Exception) {
            return false
        }
        val computed = computeHash(candidatePin, salt)
        return MessageDigest.isEqual(
            storedHash.toByteArray(Charsets.UTF_8),
            computed.toByteArray(Charsets.UTF_8)
        )
    }

    private fun computeHash(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(pin.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest.digest(), Base64.NO_WRAP)
    }
}
