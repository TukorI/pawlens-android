package com.example.data.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class VisionProvider(
    val labelDe: String,
    val labelEn: String,
    val defaultEndpoint: String,
    val defaultModel: String,
    val requiresApiKey: Boolean,
    val supportsLocalHttp: Boolean,
    val helperHintDe: String,
    val helperHintEn: String
) {
    NONE(
        labelDe = "Aus (nur lokal)",
        labelEn = "Off (local only)",
        defaultEndpoint = "",
        defaultModel = "",
        requiresApiKey = false,
        supportsLocalHttp = false,
        helperHintDe = "Es werden keine Fotos an externe Dienste gesendet.",
        helperHintEn = "No photos are sent to external services."
    ),
    OLLAMA(
        labelDe = "Ollama (selbst gehostet)",
        labelEn = "Ollama (self-hosted)",
        defaultEndpoint = "http://127.0.0.1:11434/api/chat",
        defaultModel = "qwen2.5vl",
        requiresApiKey = false,
        supportsLocalHttp = true,
        helperHintDe = "Für lokalen Betrieb (z. B. LLaVA oder Qwen2.5-VL). Für Zugriff über das Internet bitte HTTPS (z. B. Reverse Proxy oder Tailscale) nutzen.",
        helperHintEn = "For local operation (e.g. LLaVA or Qwen2.5-VL). Use HTTPS (e.g. reverse proxy or Tailscale) for internet access."
    ),
    OPENROUTER(
        labelDe = "OpenRouter",
        labelEn = "OpenRouter",
        defaultEndpoint = "https://openrouter.ai/api/v1/chat/completions",
        defaultModel = "qwen/qwen2.5-vl-32b-instruct:free",
        requiresApiKey = true,
        supportsLocalHttp = false,
        helperHintDe = "Eigener OpenRouter-Schlüssel erforderlich. Fotos gehen direkt an OpenRouter und den dort gewählten Modellanbieter.",
        helperHintEn = "Your own OpenRouter key is required. Photos are sent directly to OpenRouter and the selected model provider."
    ),
    MISTRAL(
        labelDe = "Mistral Pixtral",
        labelEn = "Mistral Pixtral",
        defaultEndpoint = "https://api.mistral.ai/v1/chat/completions",
        defaultModel = "pixtral-12b-2409",
        requiresApiKey = true,
        supportsLocalHttp = false,
        helperHintDe = "Eigener Mistral-Schlüssel erforderlich. Modell aus Europa (Pixtral).",
        helperHintEn = "Your own Mistral key is required. European vision model (Pixtral)."
    ),
    HUGGINGFACE(
        labelDe = "Hugging Face",
        labelEn = "Hugging Face",
        defaultEndpoint = "https://router.huggingface.co/v1/chat/completions",
        defaultModel = "Qwen/Qwen2.5-VL-7B-Instruct",
        requiresApiKey = true,
        supportsLocalHttp = false,
        helperHintDe = "Eigener Hugging-Face-Token erforderlich (OpenAI-kompatibler Inference-Router).",
        helperHintEn = "Your own Hugging Face token is required (OpenAI-compatible inference router)."
    ),
    CUSTOM(
        labelDe = "Eigener Endpunkt",
        labelEn = "Custom endpoint",
        defaultEndpoint = "https://",
        defaultModel = "",
        requiresApiKey = false,
        supportsLocalHttp = true,
        helperHintDe = "Für OpenAI-kompatible Dienste wie LM Studio, vLLM, LocalAI oder llama.cpp.",
        helperHintEn = "For OpenAI-compatible services such as LM Studio, vLLM, LocalAI, or llama.cpp."
    );

    fun label(isGerman: Boolean): String = if (isGerman) labelDe else labelEn
    fun helperHint(isGerman: Boolean): String = if (isGerman) helperHintDe else helperHintEn
}

data class VisionConfig(
    val remoteEnabled: Boolean = false,
    val provider: VisionProvider = VisionProvider.NONE,
    val endpointUrl: String = "",
    val modelName: String = "",
    val allowLocalHttp: Boolean = false,
    val hasApiKey: Boolean = false,
    val storedKeyProvider: VisionProvider? = null
) {
    val isReadyForRemoteAnalysis: Boolean
        get() = remoteEnabled &&
            provider != VisionProvider.NONE &&
            endpointUrl.isNotBlank() &&
            modelName.isNotBlank() &&
            (!provider.requiresApiKey || hasApiKeyFor(provider))

    fun hasApiKeyFor(targetProvider: VisionProvider): Boolean {
        return hasApiKey && storedKeyProvider == targetProvider
    }
}

class VisionSettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun loadConfig(): VisionConfig {
        val providerName = preferences.getString(KEY_PROVIDER, VisionProvider.NONE.name)
        val provider = VisionProvider.entries.firstOrNull { it.name == providerName } ?: VisionProvider.NONE
        val keyProvider = getStoredKeyProvider()
        val hasKey = keyProvider != null && hasEncryptedKeyMaterial() && loadApiKeyFor(keyProvider).isNotBlank()
        return VisionConfig(
            remoteEnabled = preferences.getBoolean(KEY_REMOTE_ENABLED, false),
            provider = provider,
            endpointUrl = preferences.getString(KEY_ENDPOINT_URL, provider.defaultEndpoint).orEmpty(),
            modelName = preferences.getString(KEY_MODEL_NAME, provider.defaultModel).orEmpty(),
            allowLocalHttp = preferences.getBoolean(KEY_ALLOW_LOCAL_HTTP, false),
            hasApiKey = hasKey,
            storedKeyProvider = if (hasKey) keyProvider else null
        )
    }

    /**
     * Saves vision configuration and optionally encrypts a new API key bound to [provider].
     * Returns false if encrypting the provided API key failed.
     */
    fun saveConfig(
        remoteEnabled: Boolean,
        provider: VisionProvider,
        endpointUrl: String,
        modelName: String,
        allowLocalHttp: Boolean,
        newApiKey: String? = null
    ): Boolean {
        preferences.edit()
            .putBoolean(KEY_REMOTE_ENABLED, remoteEnabled && provider != VisionProvider.NONE)
            .putString(KEY_PROVIDER, provider.name)
            .putString(KEY_ENDPOINT_URL, endpointUrl.trim())
            .putString(KEY_MODEL_NAME, modelName.trim())
            .putBoolean(KEY_ALLOW_LOCAL_HTTP, allowLocalHttp)
            .apply()

        if (!newApiKey.isNullOrBlank()) {
            if (provider == VisionProvider.NONE) return false
            return saveApiKey(newApiKey.trim(), provider)
        }
        return true
    }

    fun saveApiKey(apiKey: String, provider: VisionProvider): Boolean {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            clearApiKey()
            return true
        }
        if (provider == VisionProvider.NONE) return false
        val encrypted = encryptValue(trimmed) ?: return false
        preferences.edit()
            .putString(KEY_API_KEY_CIPHERTEXT, encrypted.first)
            .putString(KEY_API_KEY_IV, encrypted.second)
            .putString(KEY_API_KEY_PROVIDER, provider.name)
            .apply()
        return true
    }

    /**
     * Returns the decrypted API key only if it was saved for [provider].
     * Prevents accidentally leaking one provider's key to a different endpoint.
     */
    fun loadApiKeyFor(provider: VisionProvider): String {
        if (provider == VisionProvider.NONE) return ""
        val storedProvider = getStoredKeyProvider() ?: return ""
        if (storedProvider != provider) return ""
        val cipherBase64 = preferences.getString(KEY_API_KEY_CIPHERTEXT, null) ?: return ""
        val ivBase64 = preferences.getString(KEY_API_KEY_IV, null) ?: return ""
        return decryptValue(cipherBase64, ivBase64).orEmpty()
    }

    fun getStoredKeyProvider(): VisionProvider? {
        val raw = preferences.getString(KEY_API_KEY_PROVIDER, null) ?: return null
        return VisionProvider.entries.firstOrNull { it.name == raw && it != VisionProvider.NONE }
    }

    fun hasApiKeyFor(provider: VisionProvider): Boolean {
        return getStoredKeyProvider() == provider && hasEncryptedKeyMaterial() && loadApiKeyFor(provider).isNotBlank()
    }

    private fun hasEncryptedKeyMaterial(): Boolean {
        return !preferences.getString(KEY_API_KEY_CIPHERTEXT, null).isNullOrBlank() &&
            !preferences.getString(KEY_API_KEY_IV, null).isNullOrBlank()
    }

    fun clearApiKey() {
        preferences.edit()
            .remove(KEY_API_KEY_CIPHERTEXT)
            .remove(KEY_API_KEY_IV)
            .remove(KEY_API_KEY_PROVIDER)
            .apply()
    }

    fun clearAll() {
        preferences.edit().clear().apply()
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(KEYSTORE_ALIAS)) {
                keyStore.deleteEntry(KEYSTORE_ALIAS)
            }
        }
    }

    fun saveImportedModelMeta(displayName: String, labelsFileName: String?) {
        preferences.edit()
            .putString(KEY_IMPORTED_MODEL_NAME, displayName)
            .putString(KEY_IMPORTED_LABELS_NAME, labelsFileName)
            .apply()
    }

    fun getImportedModelName(): String? = preferences.getString(KEY_IMPORTED_MODEL_NAME, null)

    fun clearImportedModelMeta() {
        preferences.edit()
            .remove(KEY_IMPORTED_MODEL_NAME)
            .remove(KEY_IMPORTED_LABELS_NAME)
            .apply()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingKey = keyStore.getEntry(KEYSTORE_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existingKey != null) return existingKey.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptValue(plainText: String): Pair<String, String>? {
        return runCatching {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val encryptedBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val cipherB64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
            val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            cipherB64 to ivB64
        }.getOrNull()
    }

    private fun decryptValue(cipherBase64: String, ivBase64: String): String? {
        return runCatching {
            val cipherBytes = Base64.decode(cipherBase64, Base64.NO_WRAP)
            val ivBytes = Base64.decode(ivBase64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, ivBytes)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec)
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrNull()
    }

    companion object {
        private const val PREFS_NAME = "pawlens_vision_settings"
        private const val KEY_REMOTE_ENABLED = "remote_enabled"
        private const val KEY_PROVIDER = "provider"
        private const val KEY_ENDPOINT_URL = "endpoint_url"
        private const val KEY_MODEL_NAME = "model_name"
        private const val KEY_ALLOW_LOCAL_HTTP = "allow_local_http"
        private const val KEY_API_KEY_CIPHERTEXT = "api_key_ciphertext"
        private const val KEY_API_KEY_IV = "api_key_iv"
        private const val KEY_API_KEY_PROVIDER = "api_key_provider"
        private const val KEY_IMPORTED_MODEL_NAME = "imported_model_name"
        private const val KEY_IMPORTED_LABELS_NAME = "imported_labels_name"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "pawlens_vision_key_v1"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
    }
}

