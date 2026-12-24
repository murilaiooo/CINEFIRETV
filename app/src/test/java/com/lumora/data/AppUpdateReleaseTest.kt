package com.lumora.data

import com.lumora.data.update.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateReleaseTest {
    private val base = "https://github.com/${AppUpdateChecker.REPOSITORY}/releases/download"

    private fun release(tag: String = "v11.0.0", url: String = "$base/v11.0.0/app.apk", extra: String = "") =
        """{"tag_name":"$tag","body":"Notes"$extra,"assets":[{"name":"sums.txt","browser_download_url":"x"},
           {"name":"app.apk","browser_download_url":"$url"}]}"""

    @Test fun `reads version and apk from a published release`() {
        val parsed = AppUpdateChecker.parseRelease(release())!!
        assertEquals("11.0.0", parsed.version)
        assertEquals("$base/v11.0.0/app.apk", parsed.apkUrl)
    }

    @Test fun `ignores drafts, prereleases, foreign hosts and unreadable answers`() {
        assertNull(AppUpdateChecker.parseRelease(release(extra = ",\"draft\":true")))
        assertNull(AppUpdateChecker.parseRelease(release(extra = ",\"prerelease\":true")))
        assertNull(AppUpdateChecker.parseRelease(release(url = "https://github.com/other/app/releases/download/v11/app.apk")))
        assertNull(AppUpdateChecker.parseRelease(release(tag = "nightly")))
        assertNull(AppUpdateChecker.parseRelease("""{"tag_name":"v11.0.0","assets":[]}"""))
        assertNull(AppUpdateChecker.parseRelease("not json"))
    }

    @Test fun `compares versions by number`() {
        assertTrue(AppUpdateChecker.compareVersions("10.0.10", "10.0.9") > 0)
        assertTrue(AppUpdateChecker.compareVersions("11", "10.9.9") > 0)
        assertEquals(0, AppUpdateChecker.compareVersions("10.0", "10.0.0"))
        assertTrue(AppUpdateChecker.compareVersions("10.0.3", "10.0.4") < 0)
    }

    @Test fun `the offer shows the opening of the notes as plain whole lines`() {
        val notes = "# Title\n\n- **Fast** start\n* Uses `disk`\n\n### Details\n- hidden"
        assertEquals("• Fast start\n• Uses disk", AppUpdateChecker.briefNotes(notes))
        assertEquals("one", AppUpdateChecker.briefNotes("one\ntwo is longer", limit = 8))
        assertEquals("", AppUpdateChecker.briefNotes(""))
    }
}
