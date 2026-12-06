package com.tanmay.lumo.util

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

enum class ImageTransformationProfile(val transformationString: String) {
    AVATAR_SMALL("c_fill,g_face,w_144,h_144,q_auto,f_auto"),
    AVATAR_LARGE("c_fill,g_face,w_256,h_256,q_auto,f_auto"),
    CHAT_BUBBLE("c_limit,w_600,h_600,q_auto,f_auto"),
    GRID_THUMBNAIL("c_fill,w_300,h_300,q_auto,f_auto"),
    FULLSCREEN("c_limit,w_1440,h_2560,q_auto,f_auto")
}

object CloudinaryImageUrl {

    private val VALID_TRANSFORMATION_KEYS = setOf(
        "c", "w", "h", "g", "q", "f", "ar", "dpr", "e", "r", "bo",
        "b", "o", "a", "fl", "co", "cs", "d", "l", "u", "pg", "dn"
    )

    fun getTransformedUrl(
        url: String?,
        profile: ImageTransformationProfile
    ): String? {
        if (url.isNullOrBlank()) return url

        val trimmedUrl = url.trim()

        if (trimmedUrl.startsWith("content://", ignoreCase = true) ||
            trimmedUrl.startsWith("file://", ignoreCase = true) ||
            trimmedUrl.startsWith("data:", ignoreCase = true)
        ) {
            return url
        }

        val httpUrl = trimmedUrl.toHttpUrlOrNull() ?: return url

        if (httpUrl.scheme != "http" && httpUrl.scheme != "https") {
            return url
        }

        if (!httpUrl.host.equals("res.cloudinary.com", ignoreCase = true)) {
            return url
        }

        val pathSegments = httpUrl.pathSegments
        val uploadIndex = pathSegments.indexOf("upload")

        if (uploadIndex == -1 || uploadIndex >= pathSegments.size - 1) {
            return url
        }

        val encodedPath = httpUrl.encodedPath
        val uploadPathIndex = encodedPath.indexOf("/upload/")
        if (uploadPathIndex == -1) {
            return url
        }

        val pathPrefix = encodedPath.substring(0, uploadPathIndex + "/upload/".length)
        val pathRemainder = encodedPath.substring(uploadPathIndex + "/upload/".length)

        val firstSlash = pathRemainder.indexOf('/')
        val firstSegment = if (firstSlash != -1) pathRemainder.substring(0, firstSlash) else pathRemainder

        if (firstSegment.startsWith("s--")) {
            return url
        }

        if (firstSegment == profile.transformationString) {
            return url
        }

        val isAlreadyTransformed = isTransformationSegment(firstSegment)

        val newPath = if (isAlreadyTransformed) {
            val rest = if (firstSlash != -1) pathRemainder.substring(firstSlash) else ""
            "$pathPrefix${profile.transformationString}$rest"
        } else {
            "$pathPrefix${profile.transformationString}/$pathRemainder"
        }

        return httpUrl.newBuilder()
            .encodedPath(newPath)
            .build()
            .toString()
    }

    private fun isTransformationSegment(segment: String): Boolean {
        if (segment.startsWith("v") && segment.substring(1).all { it.isDigit() }) {
            return false
        }

        if (segment.contains('.')) {
            return false
        }

        val components = segment.split(',')
        if (components.isEmpty()) return false

        for (comp in components) {
            val underscoreIdx = comp.indexOf('_')
            val colonIdx = comp.indexOf(':')
            val delimiterIdx = when {
                underscoreIdx != -1 && colonIdx != -1 -> minOf(underscoreIdx, colonIdx)
                underscoreIdx != -1 -> underscoreIdx
                else -> colonIdx
            }

            if (delimiterIdx <= 0) {
                return false
            }

            val key = comp.substring(0, delimiterIdx)
            if (key !in VALID_TRANSFORMATION_KEYS) {
                return false
            }
        }

        return true
    }
}
