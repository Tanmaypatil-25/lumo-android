package com.tanmay.lumo.util

import android.content.ContentResolver
import android.content.Context
import android.content.res.AssetFileDescriptor
import android.net.Uri
import android.util.Base64
import android.webkit.MimeTypeMap
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.eq
import org.mockito.MockedStatic
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.`when`
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.util.Base64 as JavaBase64

class ProfileImageUtilTest {

    private lateinit var mockBase64: MockedStatic<Base64>
    private lateinit var mockMimeTypeMap: MockedStatic<MimeTypeMap>
    private lateinit var mockMimeSingleton: MimeTypeMap

    private lateinit var mockContext: Context
    private lateinit var mockResolver: ContentResolver
    private lateinit var mockUri: Uri

    @Before
    fun setup() {
        mockContext = mock(Context::class.java)
        mockResolver = mock(ContentResolver::class.java)
        mockUri = mock(Uri::class.java)

        `when`(mockContext.contentResolver).thenReturn(mockResolver)
        `when`(mockUri.toString()).thenReturn("content://com.tanmay.lumo.test/photo.jpg")

        mockMimeSingleton = mock(MimeTypeMap::class.java)
        mockMimeTypeMap = mockStatic(MimeTypeMap::class.java)
        mockMimeTypeMap.`when`<MimeTypeMap> { MimeTypeMap.getSingleton() }.thenReturn(mockMimeSingleton)

        mockBase64 = mockStatic(Base64::class.java)
        mockBase64.`when`<String> {
            Base64.encodeToString(any(), eq(Base64.NO_WRAP))
        }.thenAnswer { invocation ->
            val bytes = invocation.getArgument<ByteArray>(0)
            JavaBase64.getEncoder().encodeToString(bytes)
        }
    }

    @After
    fun tearDown() {
        mockBase64.close()
        mockMimeTypeMap.close()
    }

    @Test
    fun testMaxFileSizeConstant() {
        assertEquals(2L * 1024L * 1024L, ProfileImageUtil.MAX_FILE_SIZE_BYTES)
    }

    // ==========================================
    // Group A — Valid Image Processing
    // ==========================================

    @Test
    fun processAndConvertImage_validJpeg_returnsSuccessWithJpegDataUri() {
        val originalBytes = "Test JPEG Image Content".toByteArray(Charsets.UTF_8)
        `when`(mockResolver.getType(mockUri)).thenReturn("image/jpeg")
        `when`(mockResolver.openInputStream(mockUri)).thenAnswer { ByteArrayInputStream(originalBytes) }

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertTrue(result is ProfileImageResult.Success)
        val success = result as ProfileImageResult.Success
        val expectedPrefix = "data:image/jpeg;base64,"
        assertTrue(success.dataUri.startsWith(expectedPrefix))

        val encodedPart = success.dataUri.substring(expectedPrefix.length)
        assertFalse(encodedPart.contains("\n"))
        assertFalse(encodedPart.contains("\r"))

        val decodedBytes = JavaBase64.getDecoder().decode(encodedPart)
        assertEquals(String(originalBytes, Charsets.UTF_8), String(decodedBytes, Charsets.UTF_8))
    }

    @Test
    fun processAndConvertImage_validPng_returnsSuccessWithPngDataUri() {
        val originalBytes = "Test PNG Bytes".toByteArray(Charsets.UTF_8)
        `when`(mockResolver.getType(mockUri)).thenReturn("image/png")
        `when`(mockResolver.openInputStream(mockUri)).thenAnswer { ByteArrayInputStream(originalBytes) }

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertTrue(result is ProfileImageResult.Success)
        val success = result as ProfileImageResult.Success
        assertTrue(success.dataUri.startsWith("data:image/png;base64,"))
    }

    @Test
    fun processAndConvertImage_validWebp_returnsSuccessWithWebpDataUri() {
        val originalBytes = "Test WebP Bytes".toByteArray(Charsets.UTF_8)
        `when`(mockResolver.getType(mockUri)).thenReturn("image/webp")
        `when`(mockResolver.openInputStream(mockUri)).thenAnswer { ByteArrayInputStream(originalBytes) }

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertTrue(result is ProfileImageResult.Success)
        val success = result as ProfileImageResult.Success
        assertTrue(success.dataUri.startsWith("data:image/webp;base64,"))
    }

    @Test
    fun processAndConvertImage_imageJpgMime_normalizesToImageJpeg() {
        val originalBytes = "Test JPG Normalization".toByteArray(Charsets.UTF_8)
        `when`(mockResolver.getType(mockUri)).thenReturn("image/jpg")
        `when`(mockResolver.openInputStream(mockUri)).thenAnswer { ByteArrayInputStream(originalBytes) }

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertTrue(result is ProfileImageResult.Success)
        val success = result as ProfileImageResult.Success
        assertTrue(success.dataUri.startsWith("data:image/jpeg;base64,"))
    }

    @Test
    fun processAndConvertImage_mimeResolutionFromExtension_resolvesMimeAndReturnsSuccess() {
        val originalBytes = "Fallback MIME from Extension".toByteArray(Charsets.UTF_8)
        `when`(mockUri.toString()).thenReturn("file:///storage/sample.png")
        `when`(mockResolver.getType(mockUri)).thenReturn(null)
        mockMimeTypeMap.`when`<String> { MimeTypeMap.getFileExtensionFromUrl("file:///storage/sample.png") }.thenReturn("png")
        `when`(mockMimeSingleton.getMimeTypeFromExtension("png")).thenReturn("image/png")
        `when`(mockResolver.openInputStream(mockUri)).thenAnswer { ByteArrayInputStream(originalBytes) }

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertTrue(result is ProfileImageResult.Success)
        val success = result as ProfileImageResult.Success
        assertTrue(success.dataUri.startsWith("data:image/png;base64,"))
    }

    // ==========================================
    // Group B — MIME Type Validation
    // ==========================================

    @Test
    fun processAndConvertImage_unsupportedMimeTypeGif_returnsUnsupportedFormat() {
        `when`(mockResolver.getType(mockUri)).thenReturn("image/gif")

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertEquals(ProfileImageResult.UnsupportedFormat("image/gif"), result)
    }

    @Test
    fun processAndConvertImage_unsupportedMimeTypeBmp_returnsUnsupportedFormat() {
        `when`(mockResolver.getType(mockUri)).thenReturn("image/bmp")

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertEquals(ProfileImageResult.UnsupportedFormat("image/bmp"), result)
    }

    @Test
    fun processAndConvertImage_unsupportedMimeTypePdf_returnsUnsupportedFormat() {
        `when`(mockResolver.getType(mockUri)).thenReturn("application/pdf")

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertEquals(ProfileImageResult.UnsupportedFormat("application/pdf"), result)
    }

    @Test
    fun processAndConvertImage_unresolvableMimeType_returnsUnsupportedFormat() {
        `when`(mockResolver.getType(mockUri)).thenReturn(null)
        `when`(mockUri.toString()).thenReturn("content://com.tanmay.lumo.test/unknown_file")

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertEquals(ProfileImageResult.UnsupportedFormat(null), result)
    }

    @Test
    fun processAndConvertImage_uppercaseMimeType_normalizesAndAccepts() {
        val originalBytes = "Uppercase MIME Bytes".toByteArray(Charsets.UTF_8)
        `when`(mockResolver.getType(mockUri)).thenReturn("IMAGE/PNG")
        `when`(mockResolver.openInputStream(mockUri)).thenAnswer { ByteArrayInputStream(originalBytes) }

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertTrue(result is ProfileImageResult.Success)
        val success = result as ProfileImageResult.Success
        assertTrue(success.dataUri.startsWith("data:image/png;base64,"))
    }

    // ==========================================
    // Group C — File Size Boundaries
    // ==========================================

    @Test
    fun processAndConvertImage_fileSizeExactly2MB_returnsSuccess() {
        val targetSize = ProfileImageUtil.MAX_FILE_SIZE_BYTES.toInt()
        val exact2MbBytes = ByteArray(targetSize) { 0x41.toByte() }
        `when`(mockResolver.getType(mockUri)).thenReturn("image/jpeg")
        `when`(mockResolver.openInputStream(mockUri)).thenAnswer { ByteArrayInputStream(exact2MbBytes) }

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertTrue(result is ProfileImageResult.Success)
    }

    @Test
    fun processAndConvertImage_metadataOversized_returnsFileTooLargeEarlyWithoutReadingStream() {
        val oversizedLength = ProfileImageUtil.MAX_FILE_SIZE_BYTES + 1024L
        val mockAfd = mock(AssetFileDescriptor::class.java)
        `when`(mockAfd.length).thenReturn(oversizedLength)

        `when`(mockResolver.getType(mockUri)).thenReturn("image/jpeg")
        `when`(mockResolver.openAssetFileDescriptor(mockUri, "r")).thenReturn(mockAfd)

        var streamOpened = false
        `when`(mockResolver.openInputStream(mockUri)).thenAnswer {
            streamOpened = true
            ByteArrayInputStream(ByteArray(100))
        }

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertEquals(ProfileImageResult.FileTooLarge(oversizedLength), result)
        assertFalse(streamOpened)
    }

    @Test
    fun processAndConvertImage_boundedStreamOversizedWhenMetadataUnknown_returnsFileTooLarge() {
        val oversizedSize = ProfileImageUtil.MAX_FILE_SIZE_BYTES.toInt() + 1
        val oversizedBytes = ByteArray(oversizedSize) { 0x42.toByte() }

        `when`(mockResolver.getType(mockUri)).thenReturn("image/jpeg")
        `when`(mockResolver.openAssetFileDescriptor(mockUri, "r")).thenReturn(null) // Unknown metadata size
        `when`(mockResolver.openInputStream(mockUri)).thenAnswer { ByteArrayInputStream(oversizedBytes) }

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertEquals(ProfileImageResult.FileTooLarge(oversizedSize.toLong()), result)
    }

    // ==========================================
    // Group D — Invalid URI and Empty Input
    // ==========================================

    @Test
    fun processAndConvertImage_nullInputStream_returnsInvalidUri() {
        `when`(mockResolver.getType(mockUri)).thenReturn("image/jpeg")
        `when`(mockResolver.openInputStream(mockUri)).thenReturn(null)

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertEquals(ProfileImageResult.InvalidUri, result)
    }

    @Test
    fun processAndConvertImage_emptyStream_returnsInvalidUri() {
        `when`(mockResolver.getType(mockUri)).thenReturn("image/jpeg")
        `when`(mockResolver.openInputStream(mockUri)).thenAnswer { ByteArrayInputStream(ByteArray(0)) }

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertEquals(ProfileImageResult.InvalidUri, result)
    }

    // ==========================================
    // Group E — Exception Handling
    // ==========================================

    @Test
    fun processAndConvertImage_securityException_returnsInvalidUri() {
        `when`(mockResolver.getType(mockUri)).thenReturn("image/jpeg")
        `when`(mockResolver.openInputStream(mockUri)).thenThrow(SecurityException("Permission denied"))

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertEquals(ProfileImageResult.InvalidUri, result)
    }

    @Test
    fun processAndConvertImage_ioExceptionDuringStreamRead_returnsFailureWithMessage() {
        val failingStream = object : InputStream() {
            override fun read(): Int = throw IOException("Disk read failure")
        }

        `when`(mockResolver.getType(mockUri)).thenReturn("image/jpeg")
        `when`(mockResolver.openInputStream(mockUri)).thenReturn(failingStream)

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertTrue(result is ProfileImageResult.Failure)
        val failure = result as ProfileImageResult.Failure
        assertEquals("Disk read failure", failure.message)
    }

    @Test
    fun processAndConvertImage_exceptionWithoutMessage_returnsFailureWithFallbackMessage() {
        val failingStream = object : InputStream() {
            override fun read(): Int = throw RuntimeException(null as String?)
        }

        `when`(mockResolver.getType(mockUri)).thenReturn("image/jpeg")
        `when`(mockResolver.openInputStream(mockUri)).thenReturn(failingStream)

        val result = ProfileImageUtil.processAndConvertImage(mockContext, mockUri)

        assertTrue(result is ProfileImageResult.Failure)
        val failure = result as ProfileImageResult.Failure
        assertEquals("Failed to process image", failure.message)
    }

    // ==========================================
    // Group F — validateImage Mapping
    // ==========================================

    @Test
    fun validateImage_mapsAllProfileImageResultTypesCorrectly() {
        // 1. Success -> Valid
        val bytes = "Valid".toByteArray(Charsets.UTF_8)
        `when`(mockResolver.getType(mockUri)).thenReturn("image/png")
        `when`(mockResolver.openInputStream(mockUri)).thenAnswer { ByteArrayInputStream(bytes) }
        assertEquals(ImageValidationResult.Valid, ProfileImageUtil.validateImage(mockContext, mockUri))

        // 2. InvalidUri -> InvalidUri
        `when`(mockResolver.openInputStream(mockUri)).thenReturn(null)
        assertEquals(ImageValidationResult.InvalidUri, ProfileImageUtil.validateImage(mockContext, mockUri))

        // 3. UnsupportedFormat -> UnsupportedFormat
        `when`(mockResolver.getType(mockUri)).thenReturn("image/gif")
        assertEquals(ImageValidationResult.UnsupportedFormat("image/gif"), ProfileImageUtil.validateImage(mockContext, mockUri))

        // 4. FileTooLarge -> FileTooLarge
        val oversizedBytes = ByteArray(ProfileImageUtil.MAX_FILE_SIZE_BYTES.toInt() + 50)
        `when`(mockResolver.getType(mockUri)).thenReturn("image/jpeg")
        `when`(mockResolver.openAssetFileDescriptor(mockUri, "r")).thenReturn(null)
        `when`(mockResolver.openInputStream(mockUri)).thenAnswer { ByteArrayInputStream(oversizedBytes) }
        assertEquals(
            ImageValidationResult.FileTooLarge(ProfileImageUtil.MAX_FILE_SIZE_BYTES + 1),
            ProfileImageUtil.validateImage(mockContext, mockUri)
        )

        // 5. Failure -> Failure
        val failingStream = object : InputStream() {
            override fun read(): Int = throw IOException("Generic error")
        }
        `when`(mockResolver.getType(mockUri)).thenReturn("image/jpeg")
        `when`(mockResolver.openInputStream(mockUri)).thenReturn(failingStream)

        assertEquals(
            ImageValidationResult.Failure("Generic error"),
            ProfileImageUtil.validateImage(mockContext, mockUri)
        )
    }
}
