package app.weather.android.data

import app.weather.android.model.ApiSettings
import app.weather.android.model.AlertKind
import app.weather.android.model.AlertSeverity
import app.weather.android.model.DailyForecast
import app.weather.android.model.HourlyForecast
import app.weather.android.model.LocationResult
import app.weather.android.model.WeatherCodeMapper
import app.weather.android.model.WeatherSummary
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal class OpenWeatherMapSource {
    suspend fun load(location: LocationResult, settings: ApiSettings): WeatherSummary = withContext(Dispatchers.IO) {
        require(settings.openWeatherMapApiKey.isNotBlank()) { "请先填写 OpenWeatherMap API Key" }
        val base = JsonHttp.normalizeBase(settings.openWeatherMapBaseUrl)
        val params = mapOf(
            "lat" to location.latitude.toString(),
            "lon" to location.longitude.toString(),
            "appid" to settings.openWeatherMapApiKey,
            "units" to "metric",
            "lang" to "zh_cn",
        )
        val currentTask = async { JsonHttp.get(JsonHttp.buildUrl("$base/data/2.5/weather", params)) }
        val forecastTask = async { JsonHttp.get(JsonHttp.buildUrl("$base/data/2.5/forecast", params)) }
        val airPollutionTask = async {
            try {
                JsonHttp.get(
                    JsonHttp.buildUrl(
                        "$base/data/2.5/air_pollution",
                        mapOf(
                            "lat" to location.latitude.toString(),
                            "lon" to location.longitude.toString(),
                            "appid" to settings.openWeatherMapApiKey,
                        ),
                    ),
                ).optJSONArray("list")?.optJSONObject(0)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
        }
        val current = currentTask.await()
        val forecast = forecastTask.await()
        val airEntry = airPollutionTask.await()
        val airPollution = airEntry?.optJSONObject("main")?.optInt("aqi") ?: 0
        val airComponents = airEntry?.optJSONObject("components")
        val owmPollutants = airComponents?.let { c ->
            listOf(
                "PM2.5" to c.weatherNumber("pm2_5"),
                "PM10" to c.weatherNumber("pm10"),
                "NO2" to c.weatherNumber("no2"),
                "O3" to c.weatherNumber("o3"),
                "SO2" to c.weatherNumber("so2"),
                "CO" to c.weatherNumber("co"),
            ).mapNotNull { (label, value) ->
                if (value == null || value < 0) null else "$label $value μg/m³"
            }.joinToString(" · ").takeIf { it.isNotBlank() }
        }
        val locationZone = ZoneOffset.ofTotalSeconds(forecast.optJSONObject("city")?.optInt("timezone") ?: 0)
        val main = current.getJSONObject("main")
        val windObj = current.optJSONObject("wind")
        val wind = windObj?.optDouble("speed", 0.0)?.times(3.6)?.toInt() ?: 0
        val windDirection = windObj?.weatherNumber("deg")?.let { WeatherCodeMapper.windDirectionLabel(it) }
        val currentWeather = current.optJSONArray("weather")?.optJSONObject(0) ?: JSONObject()
        val description = currentWeather.optString("description", "天气变化").replaceFirstChar { it.uppercase() }
        val items = forecast.optJSONArray("list")
        val hourly = (0 until minOf(items?.length() ?: 0, 8)).mapNotNull { index ->
            items?.optJSONObject(index)?.let { item ->
                val weather = item.optJSONArray("weather")?.optJSONObject(0) ?: JSONObject()
                val label = weather.optString("description", "天气变化")
                val temp = item.optJSONObject("main")?.optDouble("temp") ?: return@let null
                val timestamp = item.optLong("dt")
                HourlyForecast(
                    time = timestamp.toString(),
                    hourLabel = Instant.ofEpochSecond(timestamp).atZone(locationZone)
                        .format(DateTimeFormatter.ofPattern("HH:mm")),
                    temperature = temp,
                    precipitationChance = (item.optDouble("pop") * 100).toInt(),
                    windSpeedKph = (item.optJSONObject("wind")?.optDouble("speed", 0.0)?.times(3.6) ?: 0.0).toInt(),
                    glyph = WeatherCodeMapper.openWeatherMap(weather.optString("icon"), label),
                    iconCode = weather.optString("icon"),
                    conditionLabel = label,
                )
            }
        }
        val grouped = (0 until (items?.length() ?: 0)).mapNotNull { items?.optJSONObject(it) }
            .groupBy { Instant.ofEpochSecond(it.optLong("dt")).atZone(locationZone).toLocalDate().toString() }
            .entries.take(5)
        val daily = grouped.map { (date, entries) ->
            val temps = entries.mapNotNull { it.optJSONObject("main")?.optDouble("temp") }
            val representative = entries[entries.size / 2]
            val weather = representative.optJSONArray("weather")?.optJSONObject(0) ?: JSONObject()
            val label = weather.optString("description", "天气变化")
            DailyForecast(
                date = date,
                dayLabel = dayLabelFor(date),
                dateLabel = date,
                highTemp = temps.maxOrNull() ?: 0.0,
                lowTemp = temps.minOrNull() ?: 0.0,
                precipitationChance = (entries.maxOfOrNull { it.optDouble("pop") }?.times(100))?.toInt(),
                windSpeedKph = (entries.maxOfOrNull { it.optJSONObject("wind")?.optDouble("speed", 0.0) ?: 0.0 }?.times(3.6))?.toInt() ?: 0,
                glyph = WeatherCodeMapper.openWeatherMap(weather.optString("icon"), label),
                iconCode = weather.optString("icon"),
                conditionLabel = label,
            )
        }
        val temp = main.getDouble("temp").also {
            require(it.isFinite()) { "OpenWeatherMap 返回了无效温度" }
        }
        val humidity = main.weatherNumber("humidity")?.takeIf { it in 0.0..100.0 }?.toInt()
        val pressure = main.weatherNumber("pressure")?.takeIf { it > 0 }
        val visibilityKm = current.weatherNumber("visibility")?.takeIf { it >= 0 }?.let { it / 1000.0 }
        val sys = current.optJSONObject("sys")
        val sunrise = sys?.optLong("sunrise")?.takeIf { it > 0 }?.let {
            Instant.ofEpochSecond(it).atZone(locationZone).format(DateTimeFormatter.ofPattern("HH:mm"))
        }
        val sunset = sys?.optLong("sunset")?.takeIf { it > 0 }?.let {
            Instant.ofEpochSecond(it).atZone(locationZone).format(DateTimeFormatter.ofPattern("HH:mm"))
        }
        val observedAt = current.optLong("dt").takeIf { it > 0 }?.times(1000L)
        val feelsLike = main.weatherNumber("feels_like")
        val precipitation = hourly.firstOrNull()?.precipitationChance ?: 0
        val windLabel = listOfNotNull(windDirection, "风速 $wind km/h").joinToString(" ")
        WeatherSummary(
            location = location,
            currentTemp = temp,
            highTemp = daily.firstOrNull()?.highTemp ?: temp,
            lowTemp = daily.firstOrNull()?.lowTemp ?: temp,
            feelsLikeTemp = feelsLike,
            humidityPercent = humidity,
            precipitationChance = precipitation,
            windSpeedKph = wind,
            description = description,
            conditionLabel = "$description · $windLabel",
            glyph = WeatherCodeMapper.openWeatherMap(currentWeather.optString("icon"), description),
            iconCode = null,
            source = settings.providerName.ifBlank { "OpenWeatherMap" },
            cached = false,
            airQualityIndex = 0,
            airQualityDisplay = airPollution.takeIf { it in 1..5 }?.let { "$it/5" },
            airQualityStandard = if (airPollution in 1..5) "OWM 1-5 级" else "未提供",
            airQualityLabel = if (airPollution in 1..5) airPollutionLabel(airPollution) else "未提供",
            airQualitySummary = if (airPollution in 1..5) {
                "OpenWeatherMap 五级空气质量指数：${airPollutionLabel(airPollution)}"
            } else {
                "该地点暂未提供空气质量数据"
            },
            pollutantSummary = owmPollutants,
            updatedAtEpochMs = System.currentTimeMillis(),
            observedAtEpochMs = observedAt,
            pressureHpa = pressure,
            visibilityKm = visibilityKm,
            windDirection = windDirection,
            sunrise = sunrise,
            sunset = sunset,
            lifeIndices = LifeIndexEstimator.estimate(
                feelsLikeTemp = feelsLike,
                currentTemp = temp,
                uvIndex = null,
                precipitationChance = precipitation,
                windSpeedKph = wind,
                airQualityIndex = 0,
            ),
            alerts = AlertBuilder.risks(precipitation, wind, wind, 0, daily.firstOrNull()),
            hourly = hourly,
            daily = daily,
        )
    }
}

internal class WeatherApiSource {
    suspend fun load(location: LocationResult, settings: ApiSettings): WeatherSummary = withContext(Dispatchers.IO) {
        require(settings.weatherApiKey.isNotBlank()) { "请先填写 WeatherAPI.com API Key" }
        val base = JsonHttp.normalizeBase(settings.weatherApiBaseUrl)
        val params = mapOf(
            "key" to settings.weatherApiKey,
            "q" to "${location.latitude},${location.longitude}",
            "days" to "3",
            "aqi" to "yes",
            "alerts" to "yes",
            "lang" to "zh",
        )
        val root = JsonHttp.get(JsonHttp.buildUrl("$base/forecast.json", params))
        val current = root.getJSONObject("current")
        val condition = current.getJSONObject("condition")
        val description = condition.optString("text", "天气变化")
        val forecastDays = root.getJSONObject("forecast").getJSONArray("forecastday")
        val daily = (0 until forecastDays.length()).map { index ->
            val day = forecastDays.getJSONObject(index)
            val values = day.getJSONObject("day")
            val dayCondition = values.getJSONObject("condition")
            val label = dayCondition.optString("text", description)
            DailyForecast(
                date = day.optString("date"),
                dayLabel = dayLabelFor(day.optString("date")),
                dateLabel = day.optString("date"),
                highTemp = values.optDouble("maxtemp_c"),
                lowTemp = values.optDouble("mintemp_c"),
                precipitationChance = values.optInt("daily_chance_of_rain"),
                precipitationAmountMm = values.optDouble("totalprecip_mm"),
                windSpeedKph = values.optDouble("maxwind_kph").toInt(),
                glyph = WeatherCodeMapper.weatherApi(dayCondition.optInt("code"), label),
                iconCode = null,
                conditionLabel = label,
            )
        }
        val hourly = buildList {
            for (dayIndex in 0 until forecastDays.length()) {
                val hours = forecastDays.getJSONObject(dayIndex).getJSONArray("hour")
                for (hourIndex in 0 until hours.length()) {
                    val hour = hours.getJSONObject(hourIndex)
                    val epoch = hour.optLong("time_epoch")
                    if (epoch < System.currentTimeMillis() / 1000) continue
                    val hourCondition = hour.getJSONObject("condition")
                    val label = hourCondition.optString("text", description)
                    add(
                        HourlyForecast(
                            time = hour.optString("time"),
                            hourLabel = hour.optString("time").takeLast(5),
                            temperature = hour.optDouble("temp_c"),
                            precipitationChance = hour.optInt("chance_of_rain"),
                            windSpeedKph = hour.optDouble("wind_kph").toInt(),
                            glyph = WeatherCodeMapper.weatherApi(hourCondition.optInt("code"), label),
                            iconCode = null,
                            conditionLabel = label,
                        ),
                    )
                    if (size >= 24) break
                }
                if (size >= 24) break
            }
        }
        val air = current.optJSONObject("air_quality")
        val epaIndex = air?.weatherNumber("us-epa-index")?.toInt() ?: 0
        val waPollutants = air?.let { c ->
            listOf(
                "PM2.5" to c.weatherNumber("pm2_5"),
                "PM10" to c.weatherNumber("pm10"),
                "NO2" to c.weatherNumber("no2"),
                "O3" to c.weatherNumber("o3"),
                "SO2" to c.weatherNumber("so2"),
                "CO" to c.weatherNumber("co"),
            ).mapNotNull { (label, value) ->
                if (value == null || value < 0) null else "$label $value μg/m³"
            }.joinToString(" · ").takeIf { it.isNotBlank() }
        }
        val alerts = root.optJSONObject("alerts")?.optJSONArray("alert")?.let { list ->
            (0 until list.length()).mapNotNull { index ->
                val alert = list.optJSONObject(index) ?: return@mapNotNull null
                app.weather.android.model.WeatherAlert(
                    id = "weatherapi-${alert.optString("effective", index.toString())}",
                    title = alert.optString("headline").ifBlank { alert.optString("event", "天气预警") },
                    severity = when (alert.optString("severity").lowercase()) {
                        "minor", "low" -> AlertSeverity.INFO
                        "moderate", "medium" -> AlertSeverity.WATCH
                        else -> AlertSeverity.WARNING
                    },
                    kind = alertKind(alert.optString("event") + " " + alert.optString("headline")),
                    detail = listOf(alert.optString("desc"), alert.optString("instruction"))
                        .filter { it.isNotBlank() }
                        .joinToString("\n")
                        .ifBlank { "请关注当地气象部门发布的正式预警。" },
                    official = true,
                )
            }
        }.orEmpty()
        val temp = current.getDouble("temp_c").also {
            require(it.isFinite()) { "WeatherAPI 返回了无效温度" }
        }
        val wind = current.weatherNumber("wind_kph")?.toInt() ?: 0
        val windDirection = current.cleanString("wind_dir").takeIf { it.isNotBlank() }
        val humidity = current.weatherNumber("humidity")?.takeIf { it in 0.0..100.0 }?.toInt()
        val pressure = current.weatherNumber("pressure_mb")?.takeIf { it > 0 }
        val visibilityKm = current.weatherNumber("vis_km")?.takeIf { it >= 0 }
        val uvIndex = current.weatherNumber("uv")?.takeIf { it >= 0 }
        val cloudCover = current.weatherNumber("cloud")?.takeIf { it in 0.0..100.0 }?.toInt()
        val feelsLike = current.weatherNumber("feelslike_c")
        val observedAt = current.optLong("last_updated_epoch").takeIf { it > 0 }?.times(1000L)
        val astro = forecastDays.optJSONObject(0)?.optJSONObject("astro")
        val sunrise = astro?.cleanString("sunrise")?.takeIf { it.isNotBlank() }
        val sunset = astro?.cleanString("sunset")?.takeIf { it.isNotBlank() }
        val moonPhase = astro?.cleanString("moon_phase")?.takeIf { it.isNotBlank() }
        val precipitation = hourly.firstOrNull()?.precipitationChance ?: 0
        val windLabel = listOfNotNull(windDirection, "风速 $wind km/h").joinToString(" ")
        WeatherSummary(
            location = location,
            currentTemp = temp,
            highTemp = daily.firstOrNull()?.highTemp ?: temp,
            lowTemp = daily.firstOrNull()?.lowTemp ?: temp,
            feelsLikeTemp = feelsLike,
            humidityPercent = humidity,
            precipitationChance = precipitation,
            windSpeedKph = wind,
            description = description,
            conditionLabel = "$description · $windLabel",
            glyph = WeatherCodeMapper.weatherApi(condition.optInt("code"), description),
            iconCode = null,
            source = settings.providerName.ifBlank { "WeatherAPI.com" },
            cached = false,
            airQualityIndex = 0,
            airQualityDisplay = epaIndex.takeIf { it in 1..6 }?.let { "$it/6" },
            airQualityStandard = if (epaIndex in 1..6) "US EPA 1-6 级" else "未提供",
            airQualityLabel = if (epaIndex in 1..6) "等级 $epaIndex/6" else "未提供",
            airQualitySummary = if (epaIndex in 1..6) epaAirQualityDescription(epaIndex) else "该地点暂未提供空气质量数据",
            pollutantSummary = waPollutants,
            updatedAtEpochMs = System.currentTimeMillis(),
            observedAtEpochMs = observedAt,
            pressureHpa = pressure,
            visibilityKm = visibilityKm,
            windDirection = windDirection,
            uvIndex = uvIndex,
            cloudCoverPercent = cloudCover,
            sunrise = sunrise,
            sunset = sunset,
            moonPhase = moonPhase,
            lifeIndices = LifeIndexEstimator.estimate(
                feelsLikeTemp = feelsLike,
                currentTemp = temp,
                uvIndex = uvIndex,
                precipitationChance = precipitation,
                windSpeedKph = wind,
                airQualityIndex = 0,
            ),
            alerts = if (alerts.isNotEmpty()) alerts else AlertBuilder.risks(
                precipitation, wind, daily.firstOrNull()?.windSpeedKph ?: wind, 0, daily.firstOrNull(),
            ),
            hourly = hourly,
            daily = daily,
        )
    }
}

private fun airPollutionLabel(index: Int): String = when (index) {
    1 -> "优"
    2 -> "良"
    3 -> "轻度污染"
    4 -> "中度污染"
    5 -> "重度污染"
    else -> "未知"
}

private fun alertKind(text: String): AlertKind = when {
    "风" in text || "wind" in text.lowercase() -> AlertKind.WIND
    "热" in text || "heat" in text.lowercase() -> AlertKind.HEAT
    "冷" in text || "cold" in text.lowercase() || "雪" in text -> AlertKind.COLD
    "空气" in text || "air" in text.lowercase() -> AlertKind.AIR
    else -> AlertKind.RAIN
}

private fun dayLabelFor(date: String): String = runCatching {
    LocalDate.parse(date).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.SIMPLIFIED_CHINESE)
}.getOrDefault(date.takeLast(5))

private fun epaAirQualityDescription(index: Int): String = when (index) {
    1 -> "空气质量良好，对公众健康影响较低。"
    2 -> "空气质量可接受，极少数敏感人群可能受影响。"
    3 -> "敏感人群可能出现健康影响。"
    4 -> "部分公众可能出现健康影响，敏感人群风险更高。"
    5 -> "健康影响可能较明显，建议减少长时间户外活动。"
    6 -> "健康警报级别，建议尽量减少户外暴露。"
    else -> "该地点暂未提供空气质量数据。"
}
