package app.weather.android

import app.weather.android.model.ApiSettings
import app.weather.android.model.LocationResult
import app.weather.android.model.ProviderMode
import app.weather.android.model.WeatherCodeMapper
import app.weather.android.model.WeatherGlyph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WeatherCodeMapperTest {
    @Test
    fun mapsOpenMeteoThunderstorm() {
        assertEquals(WeatherGlyph.STORM, WeatherCodeMapper.openMeteo(95).first)
    }

    @Test
    fun mapsQWeatherThunderstormBeforeGenericRain() {
        assertEquals(WeatherGlyph.STORM, WeatherCodeMapper.qWeather("302", "雷阵雨"))
    }

    @Test
    fun mapsQWeatherLightRainToDrizzle() {
        assertEquals(WeatherGlyph.DRIZZLE, WeatherCodeMapper.qWeather("305", "小雨"))
    }

    @Test
    fun distinguishesQWeatherCloudsAndFogFromClear() {
        assertEquals(WeatherGlyph.CLOUDY, WeatherCodeMapper.qWeather("101", "多云"))
        assertEquals(WeatherGlyph.CLOUDY, WeatherCodeMapper.qWeather("104", "阴"))
        assertEquals(WeatherGlyph.CLOUDY, WeatherCodeMapper.qWeather("151", "多云"))
        assertEquals(WeatherGlyph.CLOUDY, WeatherCodeMapper.qWeather("153", "局部多云"))
        assertEquals(WeatherGlyph.MIST, WeatherCodeMapper.qWeather("501", "雾"))
        assertEquals(WeatherGlyph.MIST, WeatherCodeMapper.qWeather("502", "霾"))
    }

    @Test
    fun mapsOpenWeatherMapIconFamilies() {
        assertEquals(WeatherGlyph.STORM, WeatherCodeMapper.openWeatherMap("11d", "thunderstorm"))
        assertEquals(WeatherGlyph.SNOW, WeatherCodeMapper.openWeatherMap("13n", "snow"))
        assertEquals(WeatherGlyph.CLEAR, WeatherCodeMapper.openWeatherMap("01d", "clear sky"))
    }

    @Test
    fun mapsWeatherApiConditionCodesWithoutOverlappingFogAndSnow() {
        assertEquals(WeatherGlyph.MIST, WeatherCodeMapper.weatherApi(1135, "雾"))
        assertEquals(WeatherGlyph.SNOW, WeatherCodeMapper.weatherApi(1066, "小雪"))
        assertEquals(WeatherGlyph.RAIN, WeatherCodeMapper.weatherApi(1183, "小雨"))
        assertEquals(WeatherGlyph.CLOUDY, WeatherCodeMapper.weatherApi(1009, "阴"))
    }

    @Test
    fun mapsHealthyAirQuality() {
        assertEquals("优", WeatherCodeMapper.aqi(38).first)
    }

    @Test
    fun cacheIdentityIncludesCoordinates() {
        val first = LocationResult("shared", "地点 A", "", 31.2, 121.5)
        val second = LocationResult("shared", "地点 B", "", 41.8, 123.4)

        assertNotEquals(first.cacheIdentity, second.cacheIdentity)
    }

    @Test
    fun weatherCacheIdentityChangesWithApiConfiguration() {
        val openMeteo = ApiSettings()
        val qWeather = ApiSettings(
            providerMode = ProviderMode.QWEATHER,
            qWeatherHost = "weather.example.com",
            qWeatherApiKey = "secret-one",
        )
        val rotatedKey = qWeather.copy(qWeatherApiKey = "secret-two")

        assertNotEquals(openMeteo.weatherCacheIdentity, qWeather.weatherCacheIdentity)
        assertNotEquals(qWeather.weatherCacheIdentity, rotatedKey.weatherCacheIdentity)
        assertFalse(qWeather.weatherCacheIdentity.contains("secret-one"))
    }

    @Test
    fun weatherCacheIdentityIncludesNewProviderKeysWithoutExposingThem() {
        val openWeatherMap = ApiSettings(
            providerMode = ProviderMode.OPEN_WEATHER_MAP,
            openWeatherMapApiKey = "owm-secret",
        )
        val weatherApi = ApiSettings(
            providerMode = ProviderMode.WEATHER_API,
            weatherApiKey = "weather-secret",
        )

        assertNotEquals(openWeatherMap.weatherCacheIdentity, weatherApi.weatherCacheIdentity)
        assertFalse(openWeatherMap.weatherCacheIdentity.contains("owm-secret"))
        assertFalse(weatherApi.weatherCacheIdentity.contains("weather-secret"))
    }
}
