package com.tanmay.lumo.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CloudinaryImageUrlTest {

    @Test
    fun testNullAndBlankInput() {
        assertNull(CloudinaryImageUrl.getTransformedUrl(null, ImageTransformationProfile.AVATAR_SMALL))
        assertEquals("", CloudinaryImageUrl.getTransformedUrl("", ImageTransformationProfile.AVATAR_SMALL))
        assertEquals("   ", CloudinaryImageUrl.getTransformedUrl("   ", ImageTransformationProfile.AVATAR_SMALL))
    }

    @Test
    fun testNormalCloudinaryUrlWithoutExistingTransformations() {
        val input = "https://res.cloudinary.com/demo/image/upload/v12345/sample.jpg"
        val expected = "https://res.cloudinary.com/demo/image/upload/c_fill,g_face,w_144,h_144,q_auto,f_auto/v12345/sample.jpg"
        val actual = CloudinaryImageUrl.getTransformedUrl(input, ImageTransformationProfile.AVATAR_SMALL)
        assertEquals(expected, actual)
    }

    @Test
    fun testCloudinaryUrlWithExistingTransformationSegment() {
        val input = "https://res.cloudinary.com/demo/image/upload/c_fill,w_100/v12345/sample.jpg"
        val expected = "https://res.cloudinary.com/demo/image/upload/c_limit,w_600,h_600,q_auto,f_auto/v12345/sample.jpg"
        val actual = CloudinaryImageUrl.getTransformedUrl(input, ImageTransformationProfile.CHAT_BUBBLE)
        assertEquals(expected, actual)
    }

    @Test
    fun testPublicIdContainingCommasOrStringsResemblingTransformations() {
        val input = "https://res.cloudinary.com/demo/image/upload/v12345/my_c_photo,w_10.jpg"
        val expected = "https://res.cloudinary.com/demo/image/upload/c_fill,w_300,h_300,q_auto,f_auto/v12345/my_c_photo,w_10.jpg"
        val actual = CloudinaryImageUrl.getTransformedUrl(input, ImageTransformationProfile.GRID_THUMBNAIL)
        assertEquals(expected, actual)
    }

    @Test
    fun testQueryStringContainingUploadButActualPathDoesNot() {
        val input = "https://res.cloudinary.com/demo/image/fetch?url=https://example.com/upload/image.jpg"
        val actual = CloudinaryImageUrl.getTransformedUrl(input, ImageTransformationProfile.FULLSCREEN)
        assertEquals(input, actual)
    }

    @Test
    fun testFolderBasedPublicId() {
        val input = "https://res.cloudinary.com/demo/image/upload/v12345/user/profiles/avatar.jpg"
        val expected = "https://res.cloudinary.com/demo/image/upload/c_fill,g_face,w_256,h_256,q_auto,f_auto/v12345/user/profiles/avatar.jpg"
        val actual = CloudinaryImageUrl.getTransformedUrl(input, ImageTransformationProfile.AVATAR_LARGE)
        assertEquals(expected, actual)
    }

    @Test
    fun testVersionedCloudinaryUrl() {
        val input = "https://res.cloudinary.com/demo/image/upload/v1699999999/sample.png"
        val expected = "https://res.cloudinary.com/demo/image/upload/c_limit,w_600,h_600,q_auto,f_auto/v1699999999/sample.png"
        val actual = CloudinaryImageUrl.getTransformedUrl(input, ImageTransformationProfile.CHAT_BUBBLE)
        assertEquals(expected, actual)
    }

    @Test
    fun testSignedDeliveryUrl() {
        val input = "https://res.cloudinary.com/demo/image/upload/s--abc12345--/v12345/sample.jpg"
        val actual = CloudinaryImageUrl.getTransformedUrl(input, ImageTransformationProfile.AVATAR_SMALL)
        assertEquals(input, actual)
    }

    @Test
    fun testQueryParametersAndFragmentPreserved() {
        val input = "https://res.cloudinary.com/demo/image/upload/v12345/sample.jpg?key=value&foo=bar#section1"
        val expected = "https://res.cloudinary.com/demo/image/upload/c_limit,w_1440,h_2560,q_auto,f_auto/v12345/sample.jpg?key=value&foo=bar#section1"
        val actual = CloudinaryImageUrl.getTransformedUrl(input, ImageTransformationProfile.FULLSCREEN)
        assertEquals(expected, actual)
    }

    @Test
    fun testLocalAndNonCloudinaryUrisPreserved() {
        val contentUri = "content://media/external/images/media/100"
        val fileUri = "file:///storage/emulated/0/DCIM/photo.jpg"
        val dataUri = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAA..."
        val externalUrl = "https://images.unsplash.com/photo-123456"

        assertEquals(contentUri, CloudinaryImageUrl.getTransformedUrl(contentUri, ImageTransformationProfile.AVATAR_SMALL))
        assertEquals(fileUri, CloudinaryImageUrl.getTransformedUrl(fileUri, ImageTransformationProfile.CHAT_BUBBLE))
        assertEquals(dataUri, CloudinaryImageUrl.getTransformedUrl(dataUri, ImageTransformationProfile.AVATAR_LARGE))
        assertEquals(externalUrl, CloudinaryImageUrl.getTransformedUrl(externalUrl, ImageTransformationProfile.FULLSCREEN))
    }
}
