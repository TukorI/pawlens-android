package com.example.data.pro

import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

enum class LicenseInvalidReason {
    EMPTY,
    MALFORMED,
    INVALID_PAYLOAD,
    KEY_NOT_CONFIGURED,
    INVALID_SIGNATURE
}

sealed interface LicenseVerificationResult {
    data class Valid(val label: String) : LicenseVerificationResult
    data class Invalid(val reason: LicenseInvalidReason) : LicenseVerificationResult
}

/**
 * Offline ECDSA (SHA256withECDSA) license verifier for PawLens Pro.
 *
 * Token format:
 *   PAWLENS1.<base64UrlPayload>.<base64UrlSignature>
 *
 * Payload JSON example:
 *   {"v":1,"tier":"pro","label":"Supporter #104"}
 *
 * The private signing key must NEVER be stored in this repository.
 * Replace [DEFAULT_PUBLIC_KEY_BASE64] with your X.509 SubjectPublicKeyInfo EC P-256 public key
 * (Base64 without PEM headers) before distributing signed Pro license keys.
 */
object OfflineLicenseVerifier {

    const val TOKEN_PREFIX = "PAWLENS1"
    const val SUPPORTED_VERSION = 1
    const val REQUIRED_TIER = "pro"
    const val DEFAULT_LABEL = "Einmal-Freischaltung"

    // Base64-encoded X.509 SubjectPublicKeyInfo for your EC P-256 (prime256v1) public key.
    // Leave blank until your signing keypair is provisioned outside the repository.
    const val DEFAULT_PUBLIC_KEY_BASE64 = ""

    fun normalizeToken(rawToken: String): String =
        rawToken.trim().replace(Regex("\\s+"), "")

    fun verify(
        rawToken: String,
        publicKeyBase64: String = DEFAULT_PUBLIC_KEY_BASE64
    ): LicenseVerificationResult {
        val normalized = normalizeToken(rawToken)
        if (normalized.isEmpty()) {
            return LicenseVerificationResult.Invalid(LicenseInvalidReason.EMPTY)
        }

        val parts = normalized.split('.')
        if (parts.size != 3 || parts[0] != TOKEN_PREFIX || parts[1].isBlank() || parts[2].isBlank()) {
            return LicenseVerificationResult.Invalid(LicenseInvalidReason.MALFORMED)
        }

        val payloadPart = parts[1]
        val signaturePart = parts[2]

        val payloadLabel = parseAndValidatePayload(payloadPart)
            ?: return LicenseVerificationResult.Invalid(LicenseInvalidReason.INVALID_PAYLOAD)

        val publicKey = decodePublicKey(publicKeyBase64)
            ?: return LicenseVerificationResult.Invalid(
                if (publicKeyBase64.isBlank()) {
                    LicenseInvalidReason.KEY_NOT_CONFIGURED
                } else {
                    LicenseInvalidReason.INVALID_SIGNATURE
                }
            )

        val signatureBytes = decodeBase64Url(signaturePart)
            ?: return LicenseVerificationResult.Invalid(LicenseInvalidReason.MALFORMED)

        val signedMessage = "$TOKEN_PREFIX.$payloadPart".toByteArray(StandardCharsets.UTF_8)
        val verified = runCatching {
            Signature.getInstance("SHA256withECDSA").run {
                initVerify(publicKey)
                update(signedMessage)
                verify(signatureBytes)
            }
        }.getOrDefault(false)

        return if (verified) {
            LicenseVerificationResult.Valid(label = payloadLabel)
        } else {
            LicenseVerificationResult.Invalid(LicenseInvalidReason.INVALID_SIGNATURE)
        }
    }

    private fun parseAndValidatePayload(payloadPart: String): String? {
        val payloadBytes = decodeBase64Url(payloadPart) ?: return null
        val json = runCatching {
            JSONObject(String(payloadBytes, StandardCharsets.UTF_8))
        }.getOrNull() ?: return null

        val version = json.optInt("v", -1)
        val tier = json.optString("tier", "").trim().lowercase()
        if (version != SUPPORTED_VERSION || tier != REQUIRED_TIER) {
            return null
        }

        val rawLabel = json.optString("label", "").trim()
        return rawLabel
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .take(48)
            .ifBlank { DEFAULT_LABEL }
    }

    private fun decodePublicKey(base64Key: String): PublicKey? {
        val cleaned = base64Key
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace(Regex("\\s+"), "")
        if (cleaned.isEmpty()) return null
        return runCatching {
            val keyBytes = Base64.decode(cleaned, Base64.DEFAULT)
            KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(keyBytes))
        }.getOrNull()
    }

    private fun decodeBase64Url(encoded: String): ByteArray? {
        return runCatching {
            Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        }.getOrNull()
    }
}
