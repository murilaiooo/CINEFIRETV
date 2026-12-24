package com.lumora.plugin.js

import org.junit.Assume.assumeTrue

/**
 * The library that runs plugin scripts comes with the app for Android only. These tests run in
 * full on the emulator (`testMode jsplugins`). On the PC they run when a desktop build is given with
 * `-Dtest.quickjs.so=...` or made by tools/test-quickjs-windows.ps1, and are skipped otherwise.
 */
internal object QuickJsForTests {
    private val available: Boolean by lazy {
        val desktop = System.getProperty("test.quickjs.so")
        when {
            desktop != null -> { System.load(desktop); true }
            System.getProperty("java.vm.name") == "Dalvik" -> { com.whl.quickjs.android.QuickJSLoader.init(); true }
            else -> false
        }
    }

    fun require() = assumeTrue("No QuickJS library for this machine", available)
}
