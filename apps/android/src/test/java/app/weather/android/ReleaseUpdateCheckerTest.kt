package app.weather.android

import app.weather.android.data.ReleaseUpdateChecker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseUpdateCheckerTest {
    @Test
    fun detectsNewerSemverTags() {
        assertTrue(ReleaseUpdateChecker.isNewerVersion("v0.2.0", "0.1.0"))
        assertTrue(ReleaseUpdateChecker.isNewerVersion("0.1.1", "0.1.0"))
        assertTrue(ReleaseUpdateChecker.isNewerVersion("1.0.0", "0.9.9"))
        assertTrue(ReleaseUpdateChecker.isNewerVersion("v0.1.0.1", "0.1.0"))
    }

    @Test
    fun ignoresEqualOrOlderTags() {
        assertFalse(ReleaseUpdateChecker.isNewerVersion("v0.1.0", "0.1.0"))
        assertFalse(ReleaseUpdateChecker.isNewerVersion("0.1.0-beta.1", "0.1.0"))
        assertFalse(ReleaseUpdateChecker.isNewerVersion("0.0.9", "0.1.0"))
        assertFalse(ReleaseUpdateChecker.isNewerVersion("invalid", "0.1.0"))
    }
}
