package com.noctuasilens.notas.data.vault

import android.content.Context
import com.noctuasilens.core.crypto.AesGcmCipher
import com.noctuasilens.core.crypto.AndroidKeyStoreProvider
import com.noctuasilens.core.crypto.CryptoWipe
import com.noctuasilens.core.crypto.PassphraseKeyDerivation
import com.noctuasilens.notas.data.storage.EncryptedFileIO
import com.noctuasilens.notas.domain.model.VaultSnapshot
import kotlinx.serialization.json.Json
import java.io.File
import javax.crypto.SecretKey

/**
 * Persists the encrypted [VaultSnapshot] on disk using AES-256-GCM and supports
 * portable passphrase-encrypted backups via PBKDF2-HMAC-SHA256.
 */
class EncryptedVaultRepository(
    private val vaultDir: File,
    private val keyProvider: () -> SecretKey
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val lock = Any()

    fun loadSnapshot(): VaultSnapshot = synchronized(lock) {
        val vaultFile = File(vaultDir, VAULT_FILE_NAME)
        if (!vaultFile.exists()) {
            return VaultSnapshot()
        }
        val encryptedBytes = vaultFile.readBytes()
        val plaintextBytes = AesGcmCipher.decrypt(encryptedBytes, keyProvider(), VAULT_AAD)
        CryptoWipe.useAndWipe(plaintextBytes) { bytes ->
            json.decodeFromString(VaultSnapshot.serializer(), String(bytes, Charsets.UTF_8))
        }
    }

    fun saveSnapshot(snapshot: VaultSnapshot) = synchronized(lock) {
        val plaintextBytes = json.encodeToString(VaultSnapshot.serializer(), snapshot)
            .toByteArray(Charsets.UTF_8)
        CryptoWipe.useAndWipe(plaintextBytes) { bytes ->
            val encryptedBytes = AesGcmCipher.encrypt(bytes, keyProvider(), VAULT_AAD)
            EncryptedFileIO.writeAtomically(File(vaultDir, VAULT_FILE_NAME), encryptedBytes)
        }
    }

    fun exportEncryptedBackup(snapshot: VaultSnapshot, passphrase: CharArray): ByteArray {
        val jsonBytes = json.encodeToString(VaultSnapshot.serializer(), snapshot)
            .toByteArray(Charsets.UTF_8)
        return CryptoWipe.useAndWipe(jsonBytes) { bytes ->
            PassphraseKeyDerivation.encryptWithPassphrase(bytes, passphrase, BACKUP_AAD)
        }
    }

    fun importEncryptedBackup(backupBytes: ByteArray, passphrase: CharArray): VaultSnapshot {
        val plaintextBytes = PassphraseKeyDerivation.decryptWithPassphrase(
            backupBytes,
            passphrase,
            BACKUP_AAD
        )
        return CryptoWipe.useAndWipe(plaintextBytes) { bytes ->
            json.decodeFromString(VaultSnapshot.serializer(), String(bytes, Charsets.UTF_8))
        }
    }

    companion object {
        const val VAULT_FILE_NAME = "notes_vault.enc"
        private const val VAULT_KEY_ALIAS = "noctua_notas_vault_key"
        private val VAULT_AAD = "noctua.notas.vault.v1".toByteArray(Charsets.UTF_8)
        private val BACKUP_AAD = "noctua.notas.backup.v1".toByteArray(Charsets.UTF_8)

        fun createDefault(context: Context): EncryptedVaultRepository {
            val appContext = context.applicationContext
            return EncryptedVaultRepository(
                vaultDir = File(appContext.filesDir, "vault"),
                keyProvider = {
                    AndroidKeyStoreProvider.getOrCreateAesKey(
                        VAULT_KEY_ALIAS,
                        requireUserAuth = false
                    )
                }
            )
        }
    }
}
