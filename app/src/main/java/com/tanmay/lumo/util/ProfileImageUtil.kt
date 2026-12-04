package com.tanmay.lumo.util

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.webkit.MimeTypeMap
import java.util.Locale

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
                return ImageValidationResult.UnsupportedFormat(mimeType)
            }

            val inputStream = contentResolver.openInputStream(uri)
                ?: return ImageValidationResult.InvalidUri

            val bytes = inputStream.use { stream ->
                stream.readBytes()
            }

            if (bytes.isEmpty()) {
                return ImageValidationResult.InvalidUri
            }

            if (bytes.size > MAX_FILE_SIZE_BYTES) {
                return ImageValidationResult.FileTooLarge(bytes.size.toLong())
            }

            ImageValidationResult.Valid

        } catch (e: SecurityException) {
            ImageValidationResult.InvalidUri
        } catch (e: Exception) {
            ImageValidationResult.Failure(
                e.message ?: "Failed to process image"
            )
        }
    }

    fun processAndConvertImage(
        context: Context,
        uri: Uri
    ): ProfileImageResult {
        return when (val validation = validateImage(context, uri)) {
            is ImageValidationResult.InvalidUri -> ProfileImageResult.InvalidUri
            is ImageValidationResult.UnsupportedFormat -> ProfileImageResult.UnsupportedFormat(validation.mimeType)
            is ImageValidationResult.FileTooLarge -> ProfileImageResult.FileTooLarge(validation.sizeBytes)
            is ImageValidationResult.Failure -> ProfileImageResult.Failure(validation.message)
            is ImageValidationResult.Valid -> {
                try {
                    val contentResolver = context.contentResolver
                    val mimeType = contentResolver.getType(uri)?.lowercase(Locale.US) ?: "image/jpeg"
                    val inputStream = contentResolver.openInputStream(uri)
                        ?: return ProfileImageResult.InvalidUri

                    val bytes = inputStream.use { stream ->
                        stream.readBytes()
                    }

                    val normalizedMime = if (mimeType == "image/jpg") "image/jpeg" else mimeType
                    val base64Encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    val dataUri = "data:$normalizedMime;base64,$base64Encoded"

                    ProfileImageResult.Success(dataUri)
                } catch (e: Exception) {
                    ProfileImageResult.Failure(
                        e.message ?: "Failed to convert image"
                    )
                }
            }
        }
    }
}
