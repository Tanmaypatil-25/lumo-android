package com.tanmay.lumo.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileImageUtilTest {

    @Test
    fun testMaxFileSizeConstant() {
        assertEquals(2L * 1024L * 1024L, ProfileImageUtil.MAX_FILE_SIZE_BYTES)
    }
}
