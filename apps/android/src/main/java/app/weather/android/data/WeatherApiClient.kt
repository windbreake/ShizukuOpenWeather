package app.weather.android.data

import android.content.Context

import app.weather.android.model.ApiSettings
import app.weather.android.model.LocationResult
import app.weather.android.model.ProviderMode
import app.weather.android.model.WeatherSummary

class WeatherApiClient(context: Context) {
    private val locations = LocationSource(context)
    private val openMeteo = OpenMeteoWeatherSource()
    private val qWeather = QWeatherSource()
    private val openWeatherMap = OpenWeatherMapSource()
    private val weatherApi = WeatherApiSource()

    suspend fun search(query: String, settings: ApiSettings): List<LocationResult> =
        locations.search(query, settings)

    suspend fun reverseGeocode(latitude: Double, longitude: Double, settings: ApiSettings): LocationResult? =
        locations.reverseGeocode(latitude, longitude, settings)

    suspend fun weather(location: LocationResult, settings: ApiSettings): WeatherSummary =
        when (settings.providerMode) {
            ProviderMode.OPEN_METEO -> openMeteo.load(location, settings)
            ProviderMode.QWEATHER -> qWeather.load(location, settings)
            ProviderMode.OPEN_WEATHER_MAP -> openWeatherMap.load(location, settings)
            ProviderMode.WEATHER_API -> weatherApi.load(location, settings)
        }
}
