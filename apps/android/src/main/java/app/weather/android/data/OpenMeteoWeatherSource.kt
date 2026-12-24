package app.weather.android.data

import app.weather.android.model.ApiSettings
import app.weather.android.model.DailyForecast
import app.weather.android.model.HourlyForecast
import app.weather.android.model.LocationResult
import app.weather.android.model.WeatherCodeMapper
import app.weather.android.model.WeatherSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject

internal class OpenMeteoWeatherSource {
    suspend fun load(location: LocationResult, settings: ApiSettings): WeatherSummary =
        coroutineScope {
            val weatherUrl = JsonHttp.buildUrl(
                settings.openMeteoWeatherUrl,
                mapOf(
                    "latitude" to location.latitude.toString(),
                    "longitude" to location.longitude.toString(),
                    "current" to "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,wind_direction_10m,pressure_msl,cloud_cover",
                    "hourly" to "temperature_2m,precipitation_probability,weather_code,wind_speed_10m,visibility",
                    "daily" to "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max,uv_index_max,sunrise,sunset",
                    "timezone" to "auto",
                    "forecast_days" to "7",
                ),
            )
            val airUrl = JsonHttp.buildUrl(
                settings.openMeteoAirUrl,
                mapOf(
                    "latitude" to location.latitude.toString(),
                    "longitude" to location.longitude.toString(),
                    "current" to "us_aqi,pm2_5,pm10,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone",
                    "timezone" to "auto",
                ),
            )
            val weatherRequest = async(Dispatchers.IO) { JsonHttp.get(weatherUrl) }
            val airRequest = async(Dispatchers.IO) {
                try {
                    JsonHttp.get(airUrl)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
            }
            val root = weatherRequest.await()
            val airRoot = airRequest.await()
            buildSummary(location, settings, root, airRoot)
        }

    private fun buildSummary(
        location: LocationResult,
        settings: ApiSettings,
        root: JSONObject,
        airRoot: JSONObject?,
    ): WeatherSummary {
        val current = root.getJSONObject("current")
        val currentCode = current.optInt("weather_code")
        val currentMeta = WeatherCodeMapper.openMeteo(currentCode)
        val hourly = parseHourly(root)
        val daily = parseDaily(root)
        val airCurrent = airRoot?.optJSONObject("current")
        val aqiValue = airCurrent?.weatherNumber("us_aqi")?.takeIf { it >= 0 }?.toInt()
        val aqi = aqiValue ?: 0
        val aqiMeta = WeatherCodeMapper.usAqi(aqi)
        val pollutants = airCurrent?.let { c ->
            listOf(
                "PM2.5" to c.weatherNumber("pm2_5"),
                "PM10" to c.weatherNumber("pm10"),
                "NO2" to c.weatherNumber("nitrogen_dioxide"),
                "O3" to c.weatherNumber("ozone"),
                "SO2" to c.weatherNumber("sulphur_dioxide"),
                "CO" to c.weatherNumber("carbon_monoxide"),
            ).mapNotNull { (label, value) ->
                if (value == null || value < 0) null else "$label $value μg/m³"
            }.joinToString(" · ").takeIf { it.isNotBlank() }
        }
        val precipitation = hourly.firstOrNull()?.precipitationChance ?: 0
        val wind = current.weatherNumber("wind_speed_10m")?.toInt() ?: 0
        val windDirection = current.weatherNumber("wind_direction_10m")?.let { WeatherCodeMapper.windDirectionLabel(it) }
        val maxWind = daily.firstOrNull()?.windSpeedKph ?: wind
        val currentTemp = current.weatherNumber("temperature_2m") ?: Double.NaN
        require(currentTemp.isFinite()) { "Open-Meteo 返回了无效温度" }
        val feelsLike = current.weatherNumber("apparent_temperature")
        val humidity = current.weatherNumber("relative_humidity_2m")?.takeIf { it in 0.0..100.0 }?.toInt()
        val pressure = current.weatherNumber("pressure_msl")?.takeIf { it > 0 }
        val cloudCover = current.weatherNumber("cloud_cover")?.takeIf { it in 0.0..100.0 }?.toInt()
        val dailyData = root.optJSONObject("daily")
        val uvIndex = dailyData?.optJSONArray("uv_index_max")?.optDouble(0)?.takeIf { it.isFinite() && it >= 0 }
        val sunrise = dailyData?.optJSONArray("sunrise")?.optString(0)?.substringAfter('T')?.take(5)?.takeIf { it.isNotBlank() }
        val sunset = dailyData?.optJSONArray("sunset")?.optString(0)?.substringAfter('T')?.take(5)?.takeIf { it.isNotBlank() }
        val hourlyData = root.optJSONObject("hourly")
        val currentTime = current.cleanString("time")
        val hourlyTimes = hourlyData?.optJSONArray("time")
        val currentHourIndex = if (hourlyTimes != null) {
            (0 until hourlyTimes.length()).firstOrNull { hourlyTimes.optString(it) >= currentTime } ?: 0
        } else 0
        val visibilityKm = hourlyData?.optJSONArray("visibility")
            ?.optDouble(currentHourIndex)
            ?.takeIf { it.isFinite() && it >= 0 }
            ?.let { it / 1000.0 }
        val observedAtEpochMs = runCatching {
            val offsetSeconds = root.optInt("utc_offset_seconds", 0)
            java.time.LocalDateTime.parse(currentTime)
                .toInstant(java.time.ZoneOffset.ofTotalSeconds(offsetSeconds))
                .toEpochMilli()
        }.getOrNull()
        val windLabel = listOfNotNull(windDirection, "风速 $wind km/h").joinToString(" ")

        return WeatherSummary(
            location = location,
            currentTemp = currentTemp,
            highTemp = daily.firstOrNull()?.highTemp ?: currentTemp,
            lowTemp = daily.firstOrNull()?.lowTemp ?: currentTemp,
            feelsLikeTemp = feelsLike,
            humidityPercent = humidity,
            precipitationChance = precipitation,
            windSpeedKph = wind,
            description = currentMeta.second,
            conditionLabel = "${currentMeta.second} · $windLabel",
            glyph = currentMeta.first,
            iconCode = null,
            source = settings.providerName.ifBlank { "Open-Meteo" },
            cached = false,
            airQualityIndex = aqi,
            airQualityDisplay = aqiValue?.toString(),
            airQualityStandard = if (aqiValue != null) "US EPA AQI" else "未提供",
            airQualityLabel = aqiMeta.first,
            airQualitySummary = if (aqiValue != null) aqiMeta.second else "空气质量数据不可用，请检查网络或切换数据源",
            pollutantSummary = pollutants,
            updatedAtEpochMs = System.currentTimeMillis(),
            observedAtEpochMs = observedAtEpochMs,
            pressureHpa = pressure,
            visibilityKm = visibilityKm,
            windDirection = windDirection,
            uvIndex = uvIndex,
            cloudCoverPercent = cloudCover,
            sunrise = sunrise,
            sunset = sunset,
            lifeIndices = LifeIndexEstimator.estimate(
                feelsLikeTemp = feelsLike,
                currentTemp = currentTemp,
                uvIndex = uvIndex,
                precipitationChance = precipitation,
                windSpeedKph = wind,
                airQualityIndex = aqi,
            ),
            alerts = AlertBuilder.risks(precipitation, wind, maxWind, aqi, daily.firstOrNull()),
            hourly = hourly,
            daily = daily,
        )
    }

    private fun parseHourly(root: JSONObject): List<HourlyForecast> {
        val data = root.getJSONObject("hourly")
        val times = data.getJSONArray("time")
        val temperatures = data.getJSONArray("temperature_2m")
        val precipitation = data.getJSONArray("precipitation_probability")
        val codes = data.getJSONArray("weather_code")
        val winds = data.getJSONArray("wind_speed_10m")
        val currentTime = root.optJSONObject("current")?.optString("time").orEmpty()
        val start = (0 until times.length()).firstOrNull { times.optString(it) >= currentTime } ?: 0
        val end = minOf(start + 24, times.length())

        return (start until end).map { index ->
            val meta = WeatherCodeMapper.openMeteo(codes.optInt(index))
            val time = times.optString(index)
            HourlyForecast(
                time = time,
                hourLabel = time.substringAfter('T').take(5),
                temperature = temperatures.optDouble(index),
                precipitationChance = precipitation.optInt(index),
                windSpeedKph = winds.optDouble(index).toInt(),
                glyph = meta.first,
                iconCode = null,
                conditionLabel = meta.second,
            )
        }
    }

    private fun parseDaily(root: JSONObject): List<DailyForecast> {
        val data = root.getJSONObject("daily")
        val dates = data.getJSONArray("time")
        val codes = data.getJSONArray("weather_code")
        val highs = data.getJSONArray("temperature_2m_max")
        val lows = data.getJSONArray("temperature_2m_min")
        val precipitation = data.getJSONArray("precipitation_probability_max")
        val winds = data.getJSONArray("wind_speed_10m_max")

        return (0 until dates.length()).map { index ->
            val date = dates.optString(index)
            val localDate = LocalDate.parse(date)
            val meta = WeatherCodeMapper.openMeteo(codes.optInt(index))
            DailyForecast(
                date = date,
                dayLabel = if (index == 0) "今天" else localDate.dayOfWeek.zhLabel(),
                dateLabel = localDate.format(DateTimeFormatter.ofPattern("MM/dd")),
                highTemp = highs.optDouble(index),
                lowTemp = lows.optDouble(index),
                precipitationChance = precipitation.optInt(index),
                precipitationAmountMm = null,
                windSpeedKph = winds.optDouble(index).toInt(),
                glyph = meta.first,
                iconCode = null,
                conditionLabel = meta.second,
            )
        }
    }
}

internal fun java.time.DayOfWeek.zhLabel(): String = when (this) {
    java.time.DayOfWeek.MONDAY -> "周一"
    java.time.DayOfWeek.TUESDAY -> "周二"
    java.time.DayOfWeek.WEDNESDAY -> "周三"
    java.time.DayOfWeek.THURSDAY -> "周四"
    java.time.DayOfWeek.FRIDAY -> "周五"
    java.time.DayOfWeek.SATURDAY -> "周六"
    java.time.DayOfWeek.SUNDAY -> "周日"
}
