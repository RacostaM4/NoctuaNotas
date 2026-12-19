package com.noctuasilens.notas.data.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import com.noctuasilens.notas.data.storage.EncryptedFileIO
import com.noctuasilens.notas.domain.model.VoiceAttachment
import java.io.File
import java.util.UUID

/**
 * Manages temporary AAC/MPEG-4 voice recording and ensures the unencrypted cache file
 * is encrypted into [EncryptedMediaStore] and securely wiped on stop, cancel, or failure.
 */
class VoiceNoteRecorder {

    var isRecording: Boolean = false
        private set

    private var recorder: MediaRecorder? = null
    private var tempAudioFile: File? = null
    private var recordingStartedAtMs: Long = 0L

    fun startRecording(context: Context): File {
        if (isRecording) {
            cancelRecording()
        }

        val tmpDir = File(context.applicationContext.cacheDir, VOICE_TMP_DIR)
        if (!tmpDir.exists()) {
            tmpDir.mkdirs()
        }
        val outputFile = File(tmpDir, "voice_${UUID.randomUUID()}.m4a")
        val mediaRecorder = createMediaRecorder(context.applicationContext)

        try {
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(AUDIO_SAMPLING_RATE_HZ)
                setAudioEncodingBitRate(AUDIO_ENCODING_BIT_RATE)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            tempAudioFile = outputFile
            recordingStartedAtMs = SystemClock.elapsedRealtime()
            isRecording = true
            return outputFile
        } catch (t: Throwable) {
            runCatching { mediaRecorder.reset() }
            runCatching { mediaRecorder.release() }
            EncryptedFileIO.secureDelete(outputFile)
            recorder = null
            tempAudioFile = null
            recordingStartedAtMs = 0L
            isRecording = false
            throw t
        }
    }

    fun stopRecordingAndEncrypt(
        mediaStore: EncryptedMediaStore,
        noteId: String
    ): VoiceAttachment? {
        val activeRecorder = recorder
        val activeFile = tempAudioFile
        val elapsedMs = if (recordingStartedAtMs > 0L) {
            (SystemClock.elapsedRealtime() - recordingStartedAtMs).coerceAtLeast(0L)
        } else {
            0L
        }

        recorder = null
        tempAudioFile = null
        recordingStartedAtMs = 0L
        val wasRecording = isRecording
        isRecording = false

        if (!wasRecording || activeRecorder == null || activeFile == null) {
            runCatching { activeRecorder?.release() }
            activeFile?.let { EncryptedFileIO.secureDelete(it) }
            return null
        }

        return try {
            val stopSucceeded = try {
                activeRecorder.stop()
                true
            } catch (_: RuntimeException) {
                false
            } finally {
                runCatching { activeRecorder.release() }
            }

            if (!stopSucceeded || !activeFile.exists() || activeFile.length() <= 0L) {
                null
            } else {
                mediaStore.encryptVoiceFileAndWipe(activeFile, noteId, elapsedMs)
            }
        } finally {
            EncryptedFileIO.secureDelete(activeFile)
        }
    }

    fun cancelRecording() {
        val activeRecorder = recorder
        val activeFile = tempAudioFile

        recorder = null
        tempAudioFile = null
        recordingStartedAtMs = 0L
        isRecording = false

        if (activeRecorder != null) {
            runCatching { activeRecorder.stop() }
            runCatching { activeRecorder.reset() }
            runCatching { activeRecorder.release() }
        }
        activeFile?.let { EncryptedFileIO.secureDelete(it) }
    }

    private fun createMediaRecorder(context: Context): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
    }

    companion object {
        private const val VOICE_TMP_DIR = "voice_tmp"
        private const val AUDIO_SAMPLING_RATE_HZ = 44_100
        private const val AUDIO_ENCODING_BIT_RATE = 96_000
    }
}
