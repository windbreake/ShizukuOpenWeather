package app.weather.android

import app.weather.android.data.isWeatherCacheFresh
import app.weather.android.data.currentWeatherCacheMaxAge
import app.weather.android.data.isWeatherFallbackAllowed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherCachePolicyTest {
    @Test
    fun currentConditionsStayFreshBrieflyAndOfflineFallbackIsBounded() {
        assertEquals(10 * 60_000L, currentWeatherCacheMaxAge(2))
        val offlineMaxAge = 6 * 60 * 60_000L
        assertTrue(isWeatherFallbackAllowed(1_000L, 1_000L + offlineMaxAge, offlineMaxAge))
        assertFalse(isWeatherFallbackAllowed(1_000L, 1_001L + offlineMaxAge, offlineMaxAge))
    }

    @Test
    fun acceptsCacheAtTheFreshnessBoundary() {
        assertTrue(isWeatherCacheFresh(updatedAt = 1_000L, now = 3_000L, maxAge = 2_000L))
    }

    @Test
    fun rejectsStaleAndFutureDatedCacheEntries() {
        assertFalse(isWeatherCacheFresh(updatedAt = 999L, now = 3_000L, maxAge = 2_000L))
        assertFalse(isWeatherCacheFresh(updatedAt = 3_001L, now = 3_000L, maxAge = 2_000L))
    }
}
