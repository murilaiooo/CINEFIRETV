package com.lumora

/** TV-first input policy for devices that advertise both Leanback and touchscreen features. */
internal object TvInputMode {
    fun shouldUseSystemIme(hasTouchscreen: Boolean, hasLeanback: Boolean, isTelevision: Boolean): Boolean =
        hasTouchscreen && !hasLeanback && !isTelevision
}
