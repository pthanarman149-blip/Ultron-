package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.model.ApiProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class ApiKeyVault(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val rotationIndices = ConcurrentHashMap<ApiProvider, Int>()

    private val _connectedProviders = MutableStateFlow(computeConnectedSet())
    val connectedProviders: StateFlow<Set<ApiProvider>> = _connectedProviders.asStateFlow()

    fun saveKeys(provider: ApiProvider, rawMultiLineInput: String) {
        val cleanedKeys = rawMultiLineInput
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()

        if (cleanedKeys.isEmpty()) return
        val joined = cleanedKeys.joinToString("\n")
        val encrypted = encrypt(joined)
        prefs.edit().putString(keyPrefName(provider), encrypted).apply()
        rotationIndices[provider] = 0
        _connectedProviders.value = computeConnectedSet()
    }

    fun removeKeys(provider: ApiProvider) {
        prefs.edit().remove(keyPrefName(provider)).apply()
        rotationIndices.remove(provider)
        _connectedProviders.value = computeConnectedSet()
    }

    fun isConnected(provider: ApiProvider): Boolean {
        return _connectedProviders.value.contains(provider)
    }

    fun getKeyCount(provider: ApiProvider): Int {
        return readDecryptedList(provider).size
    }

    fun nextKey(provider: ApiProvider): String? {
        val keys = readDecryptedList(provider)
        if (keys.isEmpty()) return null
        val current = rotationIndices[provider] ?: 0
        val selected = keys[current % keys.size]
        rotationIndices[provider] = (current + 1) % keys.size
        return selected
    }

    private fun readDecryptedList(provider: ApiProvider): List<String> {
        val stored = prefs.getString(keyPrefName(provider), null) ?: return emptyList()
        val decrypted = decrypt(stored) ?: return emptyList()
        return decrypted
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toList()
    }

    private fun computeConnectedSet(): Set<ApiProvider> {
        return ApiProvider.entries.filter { provider ->
            !prefs.getString(keyPrefName(provider), null).isNullOrBlank()
        }.toSet()
    }

    private fun keyPrefName(provider: ApiProvider): String = "enc_key_${provider.id}"

    private fun getOrCreateAesKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        return "$ivB64:$ctB64"
    }

    private fun decrypt(payload: String): String? {
        return try {
            val parts = payload.split(":", limit = 2)
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val PREFS_NAME = "ultron_encrypted_api_vault"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "ultron_api_key_vault_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
