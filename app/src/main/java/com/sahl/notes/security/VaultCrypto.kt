package com.sahl.notes.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteWithDetails
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * True at-rest AES-256-GCM vault encryption for locked SahlNotes content using Android Keystore.
 *
 * Ciphertext format: `ENC:v1:<base64(12-byte IV || ciphertext+GCM-tag)>`.
 * Backward-compatible: plaintext values written before v0.5.0 pass through `decrypt()` unchanged
 * and are transparently encrypted on the next lock/save.
 */
object VaultCrypto {
    const val PREFIX = "ENC:v1:"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "sahl_notes_vault_aes_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    @Volatile
    private var testKeyOverride: SecretKey? = null

    /** Allows pure-JVM / Robolectric unit tests to supply an in-memory AES-256 key. */
    fun setTestKeyForTests(key: SecretKey?) {
        testKeyOverride = key
    }

    fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)

    private fun getOrCreateKey(): SecretKey? {
        testKeyOverride?.let { return it }
        return runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing
            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }.getOrNull()
    }

    fun encrypt(plaintext: String): String {
        if (plaintext.isEmpty() || isEncrypted(plaintext)) return plaintext
        val key = getOrCreateKey() ?: return plaintext
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            if (testKeyOverride != null) {
                val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
                cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
                val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
                val combined = ByteArray(iv.size + cipherBytes.size)
                System.arraycopy(iv, 0, combined, 0, iv.size)
                System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
                PREFIX + Base64.getEncoder().encodeToString(combined)
            } else {
                // Android Keystore requires caller-unspecified IV for randomized encryption
                cipher.init(Cipher.ENCRYPT_MODE, key)
                val iv = cipher.iv
                val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
                val combined = ByteArray(iv.size + cipherBytes.size)
                System.arraycopy(iv, 0, combined, 0, iv.size)
                System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
                PREFIX + Base64.getEncoder().encodeToString(combined)
            }
        }.getOrDefault(plaintext)
    }

    fun decrypt(value: String): String {
        if (!isEncrypted(value)) return value
        val key = getOrCreateKey() ?: return value
        return runCatching {
            val encoded = value.removePrefix(PREFIX)
            val combined = Base64.getDecoder().decode(encoded)
            if (combined.size <= IV_BYTES) return value
            val iv = combined.copyOfRange(0, IV_BYTES)
            val cipherBytes = combined.copyOfRange(IV_BYTES, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault(value)
    }

    fun encryptNoteForStorage(note: NoteEntity): NoteEntity {
        if (!note.isLocked || note.deleted) return note
        return note.copy(
            body = encrypt(note.body),
            ocrIndex = encrypt(note.ocrIndex)
        )
    }

    fun decryptNoteForRead(note: NoteEntity): NoteEntity {
        if (!isEncrypted(note.body) && !isEncrypted(note.ocrIndex)) return note
        return note.copy(
            body = decrypt(note.body),
            ocrIndex = decrypt(note.ocrIndex)
        )
    }

    fun encryptChecklistForStorage(isLocked: Boolean, items: List<ChecklistItemEntity>): List<ChecklistItemEntity> {
        if (!isLocked) return items
        return items.map { item ->
            if (item.text.isEmpty() || isEncrypted(item.text)) item
            else item.copy(text = encrypt(item.text))
        }
    }

    fun decryptChecklistForRead(items: List<ChecklistItemEntity>): List<ChecklistItemEntity> =
        items.map { item ->
            if (isEncrypted(item.text)) item.copy(text = decrypt(item.text)) else item
        }

    fun decryptNoteWithDetails(entry: NoteWithDetails): NoteWithDetails =
        entry.copy(
            note = decryptNoteForRead(entry.note),
            checklistItems = decryptChecklistForRead(entry.checklistItems)
        )
}
