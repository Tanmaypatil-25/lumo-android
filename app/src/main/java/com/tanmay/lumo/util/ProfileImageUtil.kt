package com.tanmay.lumo.util

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.webkit.MimeTypeMap
import java.util.Locale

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

            val inputStream = contentResolver.openInputStream(uri)
                ?: return ProfileImageResult.InvalidUri

            val bytes = inputStream.use { stream ->
                stream.readBytes()
            }

            if (bytes.isEmpty()) {
                return ProfileImageResult.InvalidUri
            }

            if (bytes.size > MAX_FILE_SIZE_BYTES) {
                return ProfileImageResult.FileTooLarge(bytes.size.toLong())
            }

            val normalizedMime = if (mimeType == "image/jpg") "image/jpeg" else mimeType
            val base64Encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val dataUri = "data:$normalizedMime;base64,$base64Encoded"

            ProfileImageResult.Success(dataUri)

        } catch (e: SecurityException) {
            ProfileImageResult.InvalidUri
        } catch (e: Exception) {
            ProfileImageResult.Failure(
                e.message ?: "Failed to process image"
            )
        }
    }
}
