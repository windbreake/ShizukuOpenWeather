package app.weather.android.data

import android.content.Context
import app.weather.android.model.AppSettings
import app.weather.android.model.LocationResult
import app.weather.android.model.WeatherJson
import app.weather.android.model.WeatherSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun isWeatherCacheFresh(updatedAt: Long, now: Long, maxAge: Long): Boolean =
    updatedAt <= now && now - updatedAt <= maxAge

internal fun currentWeatherCacheMaxAge(refreshIntervalHours: Int): Long =
    minOf(refreshIntervalHours.coerceAtLeast(1) * 60L * 60L * 1000L, 10 * 60_000L)

internal fun isWeatherFallbackAllowed(updatedAt: Long, now: Long, maxAge: Long): Boolean =
    updatedAt <= now && now - updatedAt <= maxAge

class WeatherRepository(context: Context) {
    private val database = WeatherDatabase(context)
    private val settingsStore = SecureSettingsStore(context)
    private val api = WeatherApiClient(context.applicationContext)
    private val deviceLocation = DeviceLocationSource(context.applicationContext)

    suspend fun settings(): AppSettings = withContext(Dispatchers.IO) {
        settingsStore.load()
    }

    suspend fun saveSettings(settings: AppSettings) = withContext(Dispatchers.IO) {
        settingsStore.save(settings)
    }

    suspend fun saveAppearance(appearance: app.weather.android.model.AppearanceSettings) = withContext(Dispatchers.IO) {
        settingsStore.saveAppearance(appearance)
    }

    suspend fun savedLocations(): List<LocationResult> = withContext(Dispatchers.IO) {
        val existing = database.savedLocations()
        if (existing.isNotEmpty()) return@withContext existing

        database.saveLocation(DEFAULT_LOCATION)
        listOf(DEFAULT_LOCATION)
    }

    suspend fun saveLocation(location: LocationResult) = withContext(Dispatchers.IO) {
        database.saveLocation(location)
    }

    suspend fun removeLocation(locationKey: String) = withContext(Dispatchers.IO) {
        database.removeLocation(locationKey)
    }

    suspend fun search(query: String): List<LocationResult> {
        val settings = withContext(Dispatchers.IO) {
            settingsStore.load()
        }
        return api.search(query.trim(), settings.api)
    }

    suspend fun currentLocation(): LocationResult {
        val settings = withContext(Dispatchers.IO) { settingsStore.load() }
        return deviceLocation.currentLocation { latitude, longitude ->
            runCatching { api.reverseGeocode(latitude, longitude, settings.api) }.getOrNull()
        }
    }

    suspend fun weather(location: LocationResult, force: Boolean = false): WeatherSummary {
        val settings = withContext(Dispatchers.IO) {
            settingsStore.load()
        }
        val cacheKey = "${location.cacheIdentity}|${settings.api.weatherCacheIdentity}"
        val cache = withContext(Dispatchers.IO) {
            database.getCache(cacheKey)
        }
        // Current conditions must not inherit the much longer forecast refresh interval.
        val maxAge = currentWeatherCacheMaxAge(settings.refreshIntervalHours)
        val now = System.currentTimeMillis()

        if (!force && cache != null && isWeatherCacheFresh(cache.updatedAt, now, maxAge)) {
            return WeatherJson.decode(cache.payload, cached = true)
        }

        return try {
            val summary = api.weather(location, settings.api)
            withContext(Dispatchers.IO) {
                database.putCache(
                    cacheKey,
                    WeatherJson.encode(summary),
                    summary.updatedAtEpochMs,
                )
            }
            summary
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            val offlineFallbackMaxAge = settings.refreshIntervalHours.coerceAtLeast(1) * 60L * 60L * 1000L
            if (cache != null && isWeatherFallbackAllowed(cache.updatedAt, System.currentTimeMillis(), offlineFallbackMaxAge)) {
                WeatherJson.decode(cache.payload, cached = true)
            }
            else throw error
        }
    }

    companion object {
        val DEFAULT_LOCATION = LocationResult(
            key = "default-shenyang",
            label = "沈阳",
            subtitle = "中国 · 辽宁省",
            latitude = 41.8057,
            longitude = 123.4315,
            adcode = "210100",
        )
    }
}
