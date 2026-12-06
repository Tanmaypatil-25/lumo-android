package com.tanmay.lumo.util

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.webkit.MimeTypeMap
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale
import kotlinx.coroutines.CancellationException

sealed class ImageValidationResult {

    data object Valid : ImageValidationResult()

    data object InvalidUri : ImageValidationResult()

    data class UnsupportedFormat(
        val mimeType: String?
    ) : ImageValidationResult()

    data class FileTooLarge(
        val sizeBytes: Long
    ) : ImageValidationResult()

    data class Failure(
        val message: String
    ) : ImageValidationResult()
}

sealed class ProfileImageResult {

    data class Success(
        val dataUri: String
    ) : ProfileImageResult()

    data object InvalidUri : ProfileImageResult()

    data class UnsupportedFormat(
        val mimeType: String?
    ) : ProfileImageResult()

    data class FileTooLarge(
        val sizeBytes: Long
    ) : ProfileImageResult()

    data class Failure(
        val message: String
    ) : ProfileImageResult()
}

object ProfileImageUtil {

    const val MAX_FILE_SIZE_BYTES = 2L * 1024L * 1024L // 2 MB

    private val ALLOWED_MIME_TYPES = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp"
    )

    fun validateImage(
        context: Context,
        uri: Uri
    ): ImageValidationResult {
        return when (val result = processAndConvertImage(context, uri)) {
            is ProfileImageResult.Success -> ImageValidationResult.Valid
            is ProfileImageResult.InvalidUri -> ImageValidationResult.InvalidUri
            is ProfileImageResult.UnsupportedFormat -> ImageValidationResult.UnsupportedFormat(result.mimeType)
            is ProfileImageResult.FileTooLarge -> ImageValidationResult.FileTooLarge(result.sizeBytes)
            is ProfileImageResult.Failure -> ImageValidationResult.Failure(result.message)
        }
    }

    fun processAndConvertImage(
        context: Context,
        uri: Uri
    ): ProfileImageResult {
        return try {
            val contentResolver = context.contentResolver

            var mimeType = contentResolver.getType(uri)?.lowercase(Locale.US)

            if (mimeType.isNullOrBlank()) {
                val fileExtension = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
                if (!fileExtension.isNullOrBlank()) {
                    mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                        fileExtension.lowercase(Locale.US)
                    )
                }
            }

            if (mimeType == null || mimeType !in ALLOWED_MIME_TYPES) {
                return ProfileImageResult.UnsupportedFormat(mimeType)
            }

            val fileSize = try {
                contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    val len = afd.length
                    if (len >= 0) len else null
                }
            } catch (e: Exception) {
                null
            }

            if (fileSize != null && fileSize > MAX_FILE_SIZE_BYTES) {
                return ProfileImageResult.FileTooLarge(fileSize)
            }

            val inputStream = contentResolver.openInputStream(uri)
                ?: return ProfileImageResult.InvalidUri

            val bytes = inputStream.use { stream ->
                readBoundedBytes(stream, MAX_FILE_SIZE_BYTES)
            }

            if (bytes == null) {
                val actualLength = fileSize ?: (MAX_FILE_SIZE_BYTES + 1)
                return ProfileImageResult.FileTooLarge(actualLength)
            }

            if (bytes.isEmpty()) {
                return ProfileImageResult.InvalidUri
            }

            val normalizedMime = if (mimeType == "image/jpg") "image/jpeg" else mimeType
            val base64Encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val dataUri = "data:$normalizedMime;base64,$base64Encoded"

            ProfileImageResult.Success(dataUri)

        } catch (e: SecurityException) {
            ProfileImageResult.InvalidUri
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            ProfileImageResult.Failure(
                e.message ?: "Failed to process image"
            )
        }
    }

    private fun readBoundedBytes(stream: InputStream, maxBytes: Long): ByteArray? {
        val buffer = ByteArray(8192)
        val output = ByteArrayOutputStream()
        var totalRead = 0L

        var read: Int
        while (stream.read(buffer).also { read = it } != -1) {
            totalRead += read
            if (totalRead > maxBytes) {
                return null
            }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }
}
