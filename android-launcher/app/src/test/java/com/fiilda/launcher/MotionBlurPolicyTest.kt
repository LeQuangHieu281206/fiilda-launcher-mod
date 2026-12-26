package com.fiilda.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionBlurPolicyTest {
    @Test
    fun suppressesFullScreenMotionBlurOnlyOnTheGalaxyA55() {
        assertTrue(shouldSuppressMotionBlur("samsung", "SM-A556E"))
        assertTrue(shouldSuppressMotionBlur("Samsung", "SM-A556B/DS"))
        assertFalse(shouldSuppressMotionBlur("samsung", "SM-A546E"))
        assertFalse(shouldSuppressMotionBlur("google", "Pixel 8"))
    }
}
