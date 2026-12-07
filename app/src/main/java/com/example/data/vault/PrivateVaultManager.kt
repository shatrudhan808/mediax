package com.example.data.vault

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class PrivateVaultManager(private val context: Context) {

    private val vaultDir: File by lazy {
        File(context.filesDir, "private_vault").apply { mkdirs() }
    }
    private val tempDecryptedDir: File by lazy {
        File(context.cacheDir, "vault_session").apply { mkdirs() }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    suspend fun importIntoVault(sourceUri: Uri, extension: String): Uri = withContext(Dispatchers.IO) {
        val key = getOrCreateSecretKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv

        val safeExt = extension.replace(Regex("[^a-zA-Z0-9]"), "").ifBlank { "bin" }
        val outFile = File(vaultDir, "${UUID.randomUUID()}.$safeExt.enc")

        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(outFile).use { fos ->
                fos.write(iv.size)
                fos.write(iv)
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    val encryptedChunk = cipher.update(buffer, 0, read)
                    if (encryptedChunk != null && encryptedChunk.isNotEmpty()) {
                        fos.write(encryptedChunk)
                    }
                }
                val finalChunk = cipher.doFinal()
                if (finalChunk.isNotEmpty()) {
                    fos.write(finalChunk)
                }
            }
        } ?: error("Unable to read media source for Private Vault")

        Uri.fromFile(outFile)
    }

    suspend fun decryptToSessionFile(encryptedFileUri: String): Uri = withContext(Dispatchers.IO) {
        val parsed = Uri.parse(encryptedFileUri)
        val srcFile = File(parsed.path ?: error("Invalid vault path"))
        if (!srcFile.exists()) error("Encrypted vault file is missing")

        val baseName = srcFile.name.removeSuffix(".enc")
        val outFile = File(tempDecryptedDir, baseName)
        if (outFile.exists() && outFile.length() > 0L) {
            return@withContext Uri.fromFile(outFile)
        }

        val key = getOrCreateSecretKey()
        FileInputStream(srcFile).use { fis ->
            val ivLen = fis.read()
            if (ivLen <= 0 || ivLen > 32) error("Corrupted vault header")
            val iv = ByteArray(ivLen)
            var offset = 0
            while (offset < ivLen) {
                val r = fis.read(iv, offset, ivLen - offset)
                if (r < 0) error("Corrupted vault IV")
                offset += r
            }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))

            FileOutputStream(outFile).use { fos ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = fis.read(buffer)
                    if (read <= 0) break
                    val plain = cipher.update(buffer, 0, read)
                    if (plain != null && plain.isNotEmpty()) {
                        fos.write(plain)
                    }
                }
                val finalPlain = cipher.doFinal()
                if (finalPlain.isNotEmpty()) {
                    fos.write(finalPlain)
                }
            }
        }
        Uri.fromFile(outFile)
    }

    suspend fun deleteEncryptedFile(encryptedFileUri: String) = withContext(Dispatchers.IO) {
        val path = Uri.parse(encryptedFileUri).path ?: return@withContext
        File(path).delete()
    }

    fun clearSessionCache() {
        tempDecryptedDir.listFiles()?.forEach { it.delete() }
    }

    companion object {
        private const val KEY_ALIAS = "mediax_private_vault_aes_key"
    }
}
