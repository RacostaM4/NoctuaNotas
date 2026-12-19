package com.noctuasilens.notas.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaDataSource
import android.net.Uri
import androidx.core.graphics.scale
import com.noctuasilens.core.crypto.AesGcmCipher
import com.noctuasilens.core.crypto.AndroidKeyStoreProvider
import com.noctuasilens.core.crypto.CryptoWipe
import com.noctuasilens.notas.data.storage.EncryptedFileIO
import com.noctuasilens.notas.domain.model.ImageAttachment
import com.noctuasilens.notas.domain.model.NoteDocument
import com.noctuasilens.notas.domain.model.VoiceAttachment
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import javax.crypto.SecretKey

/**
 * Encrypts and decrypts per-attachment image and voice files using AES-256-GCM
 * with note/attachment-scoped AAD and zero plaintext media left on disk.
 */
class EncryptedMediaStore(
    private val mediaDir: File,
    private val keyProvider: () -> SecretKey
) {

    fun importImageFromUri(context: Context, uri: Uri, noteId: String): ImageAttachment? {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsOpened = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
            true
        } ?: return null
        if (!boundsOpened) return null

        val decodeOptions = BitmapFactory.Options().apply {
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIMENSION_PX)
            }
        }

        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val finalBitmap = downscaleIfNeeded(decoded)
        val jpegStream = WipingByteArrayOutputStream()
        return try {
            val width = finalBitmap.width
            val height = finalBitmap.height
            val compressed = finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, jpegStream)
            if (!compressed) {
                return null
            }

            val jpegBytes = jpegStream.toByteArray()
            val id = UUID.randomUUID().toString()
            CryptoWipe.useAndWipe(jpegBytes) { plaintext ->
                val encrypted = AesGcmCipher.encrypt(plaintext, keyProvider(), imageAad(noteId, id))
                EncryptedFileIO.writeAtomically(imageFile(id), encrypted)
            }
            ImageAttachment(
                id = id,
                createdAtMs = System.currentTimeMillis(),
                widthPx = width,
                heightPx = height
            )
        } finally {
            jpegStream.wipe()
            if (!finalBitmap.isRecycled) {
                finalBitmap.recycle()
            }
            if (finalBitmap !== decoded && !decoded.isRecycled) {
                decoded.recycle()
            }
        }
    }

    fun loadDecryptedImageBitmap(noteId: String, attachmentId: String): Bitmap? {
        val file = imageFile(attachmentId)
        if (!file.exists()) return null

        val encryptedBytes = file.readBytes()
        val plaintextBytes = AesGcmCipher.decrypt(
            encryptedBytes,
            keyProvider(),
            imageAad(noteId, attachmentId)
        )
        return CryptoWipe.useAndWipe(plaintextBytes) { bytes ->
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    }

    fun encryptVoiceFileAndWipe(
        tempAudioFile: File,
        noteId: String,
        durationMs: Long
    ): VoiceAttachment {
        require(tempAudioFile.exists()) {
            "Temporary audio file does not exist: ${tempAudioFile.absolutePath}"
        }
        val id = UUID.randomUUID().toString()
        val plaintextBytes = tempAudioFile.readBytes()
        return try {
            CryptoWipe.useAndWipe(plaintextBytes) { bytes ->
                val encrypted = AesGcmCipher.encrypt(bytes, keyProvider(), voiceAad(noteId, id))
                EncryptedFileIO.writeAtomically(voiceFile(id), encrypted)
            }
            VoiceAttachment(
                id = id,
                durationMs = durationMs.coerceAtLeast(0L),
                createdAtMs = System.currentTimeMillis()
            )
        } finally {
            EncryptedFileIO.secureDelete(tempAudioFile)
        }
    }

    fun createInMemoryVoiceDataSource(noteId: String, attachmentId: String): MediaDataSource? {
        val file = voiceFile(attachmentId)
        if (!file.exists()) return null

        val encryptedBytes = file.readBytes()
        val decryptedBytes = AesGcmCipher.decrypt(
            encryptedBytes,
            keyProvider(),
            voiceAad(noteId, attachmentId)
        )
        return InMemoryWipingMediaDataSource(decryptedBytes)
    }

    fun deleteImage(attachmentId: String) {
        EncryptedFileIO.secureDelete(imageFile(attachmentId))
    }

    fun deleteVoice(attachmentId: String) {
        EncryptedFileIO.secureDelete(voiceFile(attachmentId))
    }

    fun deleteAllForNote(note: NoteDocument) {
        note.images.forEach { deleteImage(it.id) }
        note.voiceNotes.forEach { deleteVoice(it.id) }
    }

    private fun imageFile(attachmentId: String): File = File(mediaDir, "img_$attachmentId.enc")

    private fun voiceFile(attachmentId: String): File = File(mediaDir, "voice_$attachmentId.enc")

    private fun downscaleIfNeeded(source: Bitmap): Bitmap {
        val maxDim = maxOf(source.width, source.height)
        if (maxDim <= MAX_IMAGE_DIMENSION_PX) {
            return source
        }
        val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / maxDim.toFloat()
        val targetWidth = (source.width * scale).toInt().coerceAtLeast(1)
        val targetHeight = (source.height * scale).toInt().coerceAtLeast(1)
        val scaled = source.scale(targetWidth, targetHeight)
        if (scaled !== source && !source.isRecycled) {
            source.recycle()
        }
        return scaled
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var inSampleSize = 1
        var currentMax = maxOf(width, height)
        while (currentMax / 2 >= maxDimension) {
            inSampleSize *= 2
            currentMax /= 2
        }
        return inSampleSize
    }

    private class WipingByteArrayOutputStream : ByteArrayOutputStream() {
        fun wipe() {
            CryptoWipe.wipe(buf)
            reset()
        }
    }

    private class InMemoryWipingMediaDataSource(
        private val data: ByteArray
    ) : MediaDataSource() {

        private val lock = Any()
        private var closed = false

        override fun getSize(): Long = synchronized(lock) {
            if (closed) -1L else data.size.toLong()
        }

        override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int =
            synchronized(lock) {
                if (closed || position < 0L || position >= data.size) {
                    return -1
                }
                if (size <= 0) {
                    return 0
                }
                val start = position.toInt()
                val available = data.size - start
                val bytesToCopy = minOf(size, available)
                System.arraycopy(data, start, buffer, offset, bytesToCopy)
                bytesToCopy
            }

        override fun close() {
            synchronized(lock) {
                if (!closed) {
                    closed = true
                    CryptoWipe.wipe(data)
                }
            }
        }
    }

    companion object {
        private const val MEDIA_KEY_ALIAS = "noctua_notas_media_key"
        private const val MAX_IMAGE_DIMENSION_PX = 1920
        private const val JPEG_QUALITY = 88

        private fun imageAad(noteId: String, attachmentId: String): ByteArray =
            "noctua.notas.img.v1:$noteId:$attachmentId".toByteArray(Charsets.UTF_8)

        private fun voiceAad(noteId: String, attachmentId: String): ByteArray =
            "noctua.notas.voice.v1:$noteId:$attachmentId".toByteArray(Charsets.UTF_8)

        fun createDefault(context: Context): EncryptedMediaStore {
            val appContext = context.applicationContext
            return EncryptedMediaStore(
                mediaDir = File(appContext.filesDir, "vault_media"),
                keyProvider = {
                    AndroidKeyStoreProvider.getOrCreateAesKey(
                        MEDIA_KEY_ALIAS,
                        requireUserAuth = false
                    )
                }
            )
        }
    }
}
