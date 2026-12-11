package com.example.domain

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

private val Context.securityDataStore by preferencesDataStore(name = "prisma_security_prefs")

data class ReportSeal(
    val sealCode: String,
    val sha256Prefix: String,
    val issuedDate: String,
    val canonicalSummary: String,
)

data class LicenseVerification(
    val valid: Boolean,
    val reason: String = "",
    val tier: String = "",
    val expiresYmd: String = "",
    val maxSeats: Int = 0,
)

class SecurityEngine(private val context: Context) {

    companion object {
        private val KEY_HMAC_SECRET = stringPreferencesKey("hmac_secret_b64")
        private val KEY_PASS_SALT = stringPreferencesKey("tech_pass_salt")
        private val KEY_PASS_HASH = stringPreferencesKey("tech_pass_hash")
        private val DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE
        private val COMPACT_DATE_FMT = DateTimeFormatter.BASIC_ISO_DATE
    }

    private suspend fun getOrCreateHmacSecret(): ByteArray {
        val existing = context.securityDataStore.data.map { it[KEY_HMAC_SECRET] }.first()
        if (!existing.isNullOrBlank()) {
            return Base64.getDecoder().decode(existing)
        }
        val fresh = ByteArray(32)
        SecureRandom().nextBytes(fresh)
        val encoded = Base64.getEncoder().encodeToString(fresh)
        context.securityDataStore.edit { it[KEY_HMAC_SECRET] = encoded }
        return fresh
    }

    suspend fun hasCustomPassword(): Boolean {
        val hash = context.securityDataStore.data.map { it[KEY_PASS_HASH] }.first()
        return !hash.isNullOrBlank()
    }

    suspend fun setCustomPassword(newPassword: String) {
        require(newPassword.length >= 8) { "La contraseña debe tener al menos 8 caracteres." }
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val salt = Base64.getEncoder().encodeToString(saltBytes)
        val hash = sha256Hex("$salt:$newPassword")
        context.securityDataStore.edit {
            it[KEY_PASS_SALT] = salt
            it[KEY_PASS_HASH] = hash
        }
    }

    suspend fun clearCustomPassword() {
        context.securityDataStore.edit {
            it.remove(KEY_PASS_SALT)
            it.remove(KEY_PASS_HASH)
        }
    }

    suspend fun verifyPassword(password: String): Boolean {
        val prefs = context.securityDataStore.data.first()
        val salt = prefs[KEY_PASS_SALT] ?: return false
        val expectedHash = prefs[KEY_PASS_HASH] ?: return false
        val actualHash = sha256Hex("$salt:$password")
        return MessageDigest.isEqual(
            actualHash.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8),
        )
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun hmacSha256Hex(secret: ByteArray, data: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret, "HmacSHA256"))
        val bytes = mac.doFinal(data.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.uppercase(Locale.US)
    }

    private fun normAlnum(text: String): String =
        text.uppercase(Locale.US).filter { it.isLetterOrDigit() }

    suspend fun generateLicenseKey(
        orgName: String,
        planTier: String = "PRO",
        maxSeats: Int = 3,
        expiresYmd: String = "2027-12-31",
    ): String {
        val secret = getOrCreateHmacSecret()
        val tier = normAlnum(planTier).take(4).ifEmpty { "PRO" }
        val ymd = expiresYmd.replace("-", "").take(8)
        val seats = maxSeats.coerceIn(1, 999)
        val orgNorm = normAlnum(orgName).take(24)
        val payload = "$tier|$ymd|${"%03d".format(Locale.US, seats)}|$orgNorm"
        val sig = hmacSha256Hex(secret, payload).take(16)
        return "PRISMA-$tier-$ymd-${"%03d".format(Locale.US, seats)}S-$sig"
    }

    suspend fun verifyLicenseKey(licenseKey: String, orgName: String): LicenseVerification {
        val secret = getOrCreateHmacSecret()
        val parts = licenseKey.trim().uppercase(Locale.US).split("-")
        if (parts.size != 5 || parts[0] != "PRISMA" || !parts[3].endsWith("S")) {
            return LicenseVerification(valid = false, reason = "Formato de clave inválido")
        }
        val tier = parts[1]
        val ymd = parts[2]
        val seats = parts[3].dropLast(1).toIntOrNull()
            ?: return LicenseVerification(valid = false, reason = "Número de puestos inválido")
        val sigGiven = parts[4]
        val orgNorm = normAlnum(orgName).take(24)
        val payload = "$tier|$ymd|${"%03d".format(Locale.US, seats)}|$orgNorm"
        val expectedSig = hmacSha256Hex(secret, payload).take(16)
        if (!MessageDigest.isEqual(sigGiven.toByteArray(), expectedSig.toByteArray())) {
            return LicenseVerification(valid = false, reason = "Firma criptográfica HMAC inválida")
        }
        val todayCompact = LocalDate.now().format(COMPACT_DATE_FMT)
        if (ymd < todayCompact) {
            return LicenseVerification(valid = false, reason = "Licencia expirada")
        }
        val formattedDate = if (ymd.length == 8) "${ymd.substring(0, 4)}-${ymd.substring(4, 6)}-${ymd.substring(6, 8)}" else ymd
        return LicenseVerification(valid = true, tier = tier, expiresYmd = formattedDate, maxSeats = seats)
    }

    suspend fun generateCanaryFingerprint(licenseKey: String, orgName: String): String {
        val secret = getOrCreateHmacSecret()
        val digest = hmacSha256Hex(secret, "CANARY|$licenseKey|$orgName").take(12)
        return "WM-${digest.substring(0, 4)}-${digest.substring(4, 8)}-${digest.substring(8, 12)}"
    }

    suspend fun signReportDocument(
        companyName: String,
        cohortCode: String,
        icpeScore: Double,
        licenseRef: String,
    ): ReportSeal {
        val secret = getOrCreateHmacSecret()
        val dayStamp = LocalDate.now().format(DATE_FMT)
        val canonical = "${companyName.trim()}|${cohortCode.trim()}|${"%.1f".format(Locale.US, icpeScore)}|${licenseRef.trim()}|$dayStamp"
        val sealHash = hmacSha256Hex(secret, canonical)
        val shortSeal = "SEAL-${sealHash.substring(0, 6)}-${sealHash.substring(6, 12)}-${sealHash.substring(12, 18)}"
        return ReportSeal(
            sealCode = shortSeal,
            sha256Prefix = sealHash.take(32),
            issuedDate = dayStamp,
            canonicalSummary = canonical,
        )
    }

    suspend fun verifyReportSeal(
        companyName: String,
        cohortCode: String,
        icpeScore: Double,
        licenseRef: String,
        issuedDate: String,
        sealCode: String,
    ): Boolean {
        val secret = getOrCreateHmacSecret()
        val canonical = "${companyName.trim()}|${cohortCode.trim()}|${"%.1f".format(Locale.US, icpeScore)}|${licenseRef.trim()}|${issuedDate.trim()}"
        val sealHash = hmacSha256Hex(secret, canonical)
        val expected = "SEAL-${sealHash.substring(0, 6)}-${sealHash.substring(6, 12)}-${sealHash.substring(12, 18)}"
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            sealCode.trim().uppercase(Locale.US).toByteArray(Charsets.UTF_8),
        )
    }

    fun generateSurveyToken(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rnd = SecureRandom()
        val suffix = (1..8).map { chars[rnd.nextInt(chars.length)] }.joinToString("")
        return "PRISMA-$suffix"
    }
}
