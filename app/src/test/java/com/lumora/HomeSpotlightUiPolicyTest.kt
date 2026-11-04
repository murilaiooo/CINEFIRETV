package com.lumora

import com.lumora.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSpotlightUiPolicyTest {
    @Test
    fun `live logos stay contained even when source labels the image a backdrop`() {
        assertTrue(HomeSpotlightUiPolicy.shouldContainArtwork(MediaType.LIVE, "backdrop", "backdrop"))
    }

    @Test
    fun `actual movie and series backdrops can fill the hero`() {
        assertFalse(HomeSpotlightUiPolicy.shouldContainArtwork(MediaType.MOVIE, "wide", "wide"))
        assertFalse(HomeSpotlightUiPolicy.shouldContainArtwork(MediaType.SERIES, "wide", "wide"))
    }

    @Test
    fun `poster and logo fallback never expand to a full bleed hero`() {
        assertTrue(HomeSpotlightUiPolicy.shouldContainArtwork(MediaType.MOVIE, "poster", "missing-backdrop"))
        assertTrue(HomeSpotlightUiPolicy.shouldContainArtwork(MediaType.SERIES, "logo", null))
    }

    @Test
    fun `image candidates preserve backdrop poster logo order without duplicates`() {
        assertEquals(listOf("backdrop", "poster", "logo"), HomeSpotlightUiPolicy.artworkCandidates("backdrop", "poster", "logo"))
        assertEquals(listOf("same", "logo"), HomeSpotlightUiPolicy.artworkCandidates("same", "same", "logo"))
    }

    @Test
    fun `provider category separators read naturally on television`() {
        assertEquals("Education · Outdoor", HomeSpotlightUiPolicy.categoryLabel("Education;Outdoor"))
        assertEquals("Sports · News", HomeSpotlightUiPolicy.categoryLabel(" Sports | News | Sports "))
        assertEquals("Drama, Mystery", HomeSpotlightUiPolicy.categoryLabel("Drama, Mystery"))
    }
}
