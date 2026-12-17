package ir.ghaam.app.license

import android.content.Context
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

internal data class VerifiedGhaamLicense(
    val id: String,
    val durationDays: Int
)

internal class GhaamLicenseVerifier(
    private val publicKeyBase64: String = PUBLIC_KEY_BASE64
) {
    fun verify(rawCode: String): VerifiedGhaamLicense? {
        return try {
            val normalized = rawCode.filterNot(Char::isWhitespace)
            val parts = normalized.split('.')
            if (parts.size != 3 || parts[0] != TOKEN_PREFIX) return null

            val payload = Base64.getUrlDecoder().decode(parts[1])
            val signatureBytes = Base64.getUrlDecoder().decode(parts[2])
            if (payload.size != PAYLOAD_SIZE || signatureBytes.isEmpty()) return null

            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(
                KeyFactory.getInstance("EC").generatePublic(
                    X509EncodedKeySpec(Base64.getDecoder().decode(publicKeyBase64))
                )
            )
            verifier.update(payload)
            if (!verifier.verify(signatureBytes)) return null

            val buffer = ByteBuffer.wrap(payload)
            val magic = ByteArray(4)
            buffer.get(magic)
            if (!magic.contentEquals(MAGIC)) return null

            val schemaVersion = buffer.get().toInt() and 0xff
            val durationDays = buffer.get().toInt() and 0xff
            if (schemaVersion != PAYLOAD_VERSION || durationDays != REQUIRED_DURATION_DAYS) return null

            val serial = ByteArray(SERIAL_SIZE)
            buffer.get(serial)
            val id = serial.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
            VerifiedGhaamLicense(id = id, durationDays = durationDays)
        } catch (_: Exception) {
            null
        }
    }

    private companion object {
        const val TOKEN_PREFIX = "GHAAM1"
        const val PAYLOAD_SIZE = 14
        const val PAYLOAD_VERSION = 1
        const val REQUIRED_DURATION_DAYS = 90
        const val SERIAL_SIZE = 8
        val MAGIC = byteArrayOf('G'.code.toByte(), 'A'.code.toByte(), 'A'.code.toByte(), 'M'.code.toByte())
        const val PUBLIC_KEY_BASE64 = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEOcJOyLC2IyR2fYB7XutVtPrDGFnIPa6L1ErN/j/wc8r9vHY5nVBpQOztBQZg9kHHTbs2fNPRq1eL24APuF9DXg=="
    }
}

data class GhaamLicenseStatus(
    val isActive: Boolean,
    val expiresAtMillis: Long,
    val remainingDays: Long,
    val hasExpiredBefore: Boolean
)

sealed class GhaamLicenseActivationResult {
    data class Activated(val expiresAtMillis: Long) : GhaamLicenseActivationResult()
    object InvalidCode : GhaamLicenseActivationResult()
    object AlreadyUsedOnThisInstall : GhaamLicenseActivationResult()
    object SubscriptionStillActive : GhaamLicenseActivationResult()
    object CouldNotSave : GhaamLicenseActivationResult()
}

object GhaamLicenseManager {
    private const val PREFERENCES_NAME = "ghaam_license_state"
    private const val KEY_USED_IDS = "used_license_ids"
    private const val KEY_ACTIVATED_AT = "subscription_activated_at"
    private const val KEY_EXPIRES_AT = "subscription_expires_at"
    private const val KEY_ACTIVE_LICENSE_ID = "active_license_id"
    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

    private val verifier by lazy { GhaamLicenseVerifier() }

    fun status(context: Context): GhaamLicenseStatus {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val expiresAt = preferences.getLong(KEY_EXPIRES_AT, 0L)
        val now = System.currentTimeMillis()
        val active = expiresAt > now
        val remainingMillis = if (active) expiresAt - now else 0L
        val remainingDays = if (active) (remainingMillis + DAY_MILLIS - 1L) / DAY_MILLIS else 0L
        return GhaamLicenseStatus(
            isActive = active,
            expiresAtMillis = expiresAt,
            remainingDays = remainingDays,
            hasExpiredBefore = expiresAt > 0L && !active
        )
    }

    fun activate(context: Context, rawCode: String): GhaamLicenseActivationResult {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val currentExpiry = preferences.getLong(KEY_EXPIRES_AT, 0L)
        if (currentExpiry > now) return GhaamLicenseActivationResult.SubscriptionStillActive

        val license = verifier.verify(rawCode) ?: return GhaamLicenseActivationResult.InvalidCode
        val usedIds = preferences.getStringSet(KEY_USED_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (license.id in usedIds) return GhaamLicenseActivationResult.AlreadyUsedOnThisInstall

        usedIds += license.id
        val expiresAt = now + license.durationDays.toLong() * DAY_MILLIS
        val saved = preferences.edit()
            .putStringSet(KEY_USED_IDS, usedIds)
            .putLong(KEY_ACTIVATED_AT, now)
            .putLong(KEY_EXPIRES_AT, expiresAt)
            .putString(KEY_ACTIVE_LICENSE_ID, license.id)
            .commit()

        return if (saved) {
            GhaamLicenseActivationResult.Activated(expiresAt)
        } else {
            GhaamLicenseActivationResult.CouldNotSave
        }
    }
}
