package com.noctuasilens.notas.data.storage

import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Internal file I/O helpers providing atomic temp-file writes and zero-fill deletion.
 */
internal object EncryptedFileIO {

    private const val WIPE_BUFFER_SIZE_BYTES = 8192

    fun writeAtomically(targetFile: File, data: ByteArray) {
        val parentDir = targetFile.parentFile
            ?: error("Target file must have a parent directory: ${targetFile.path}")
        if (!parentDir.exists()) {
            parentDir.mkdirs()
        }

        val tempFile = File.createTempFile(targetFile.name, ".tmp", parentDir)
        try {
            FileOutputStream(tempFile).use { fos ->
                fos.write(data)
                fos.fd.sync()
            }
            try {
                Files.move(
                    tempFile.toPath(),
                    targetFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(
                    tempFile.toPath(),
                    targetFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                )
            }
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    fun secureDelete(file: File) {
        if (!file.exists()) return
        try {
            if (file.isFile) {
                val length = file.length()
                if (length > 0L) {
                    val zeros = ByteArray(minOf(length, WIPE_BUFFER_SIZE_BYTES.toLong()).toInt())
                    RandomAccessFile(file, "rws").use { raf ->
                        raf.seek(0L)
                        var remaining = length
                        while (remaining > 0L) {
                            val chunk = minOf(remaining, zeros.size.toLong()).toInt()
                            raf.write(zeros, 0, chunk)
                            remaining -= chunk
                        }
                    }
                }
            }
        } finally {
            file.delete()
        }
    }
}
