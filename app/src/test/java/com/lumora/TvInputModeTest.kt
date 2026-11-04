package com.lumora

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvInputModeTest {
    @Test
    fun `android tv with an incidental touchscreen still uses the tv keyboard`() {
        assertFalse(TvInputMode.shouldUseSystemIme(hasTouchscreen = true, hasLeanback = true, isTelevision = true))
    }

    @Test
    fun `television feature alone takes precedence over touchscreen`() {
        assertFalse(TvInputMode.shouldUseSystemIme(hasTouchscreen = true, hasLeanback = false, isTelevision = true))
    }

    @Test
    fun `ordinary touchscreen phone uses its system keyboard`() {
        assertTrue(TvInputMode.shouldUseSystemIme(hasTouchscreen = true, hasLeanback = false, isTelevision = false))
    }

    @Test
    fun `dpad only devices do not open a system keyboard`() {
        assertFalse(TvInputMode.shouldUseSystemIme(hasTouchscreen = false, hasLeanback = false, isTelevision = false))
    }
}
