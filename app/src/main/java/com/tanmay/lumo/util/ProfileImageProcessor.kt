package com.tanmay.lumo.util

import android.content.Context
import android.net.Uri

fun interface ProfileImageProcessor {
    suspend fun processAndConvertImage(
        context: Context,
        uri: Uri
    ): ProfileImageResult
}
