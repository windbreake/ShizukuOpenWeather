package app.weather.android.data

import app.weather.android.model.ApiSettings
import app.weather.android.model.LocationResult
import app.weather.android.model.WeatherCodeMapper
import app.weather.android.model.WeatherSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject

internal class QWeatherSource {
    suspend fun load(location: LocationResult, settings: ApiSettings): WeatherSummary =
        coroutineScope {
            require(settings.qWeatherHost.isNotBlank()) {
                "请先在设置中填写和风天气 API Host"
            }
            require(settings.qWeatherApiKey.isNotBlank()) {
                "请先在设置中填写和风天气 API Key"
            }

            val locationQuery = "${location.longitude},${location.latitude}"
            val headers = mapOf("X-QW-Api-Key" to settings.qWeatherApiKey)
            val nowTask = async(Dispatchers.IO) {
                JsonHttp.get(url(settings.qWeatherHost, "v7/weather/now", locationQuery), headers)
            }
            val hourlyTask = async(Dispatchers.IO) {
                JsonHttp.get(url(settings.qWeatherHost, "v7/weather/24h", locationQuery), headers)
            }
            val dailyTask = async(Dispatchers.IO) {
                JsonHttp.get(url(settings.qWeatherHost, "v7/weather/7d", locationQuery), headers)
            }
            val airTask = async(Dispatchers.IO) {
                try {
                    loadAir(location, settings, headers)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
            }
            val warningTask = async(Dispatchers.IO) {
                try {
                    JsonHttp.get(
                        JsonHttp.buildUrl(
                            JsonHttp.normalizeBase(settings.qWeatherHost) +
                                "/weatheralert/v1/current/${location.latitude}/${location.longitude}",
                            mapOf("lang" to "zh", "localTime" to "true"),
                        ),
                        headers,
                    )
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
            }
            val indicesTask = async(Dispatchers.IO) {
                try {
                    JsonHttp.get(
                        JsonHttp.buildUrl(
                            JsonHttp.normalizeBase(settings.qWeatherHost) + "/v7/indices/1d",
                            mapOf("location" to locationQuery, "type" to "1,2,3,5,9,16", "lang" to "zh"),
                        ),
                        headers,
                    )
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
            }

            val current = checked(nowTask.await()).getJSONObject("now")
            val hourly = QWeatherParser.hourly(checked(hourlyTask.await()))
            val dailyRoot = checked(dailyTask.await())
            val daily = QWeatherParser.daily(dailyRoot)
            val todayRaw = dailyRoot.optJSONArray("daily")?.optJSONObject(0)
            val airRoot = airTask.await()
            val airIndex = selectAirIndex(airRoot)
            val warningRoot = warningTask.await()
            val officialAlerts = QWeatherParser.warnings(warningRoot)
            val warningAvailable = warningRoot?.optJSONArray("alerts") != null
            val indicesRoot = indicesTask.await()
            val parsedIndices = if (indicesRoot?.optString("code") == "200") {
                QWeatherParser.indices(indicesRoot)
            } else {
                emptyList()
            }
            val aqi = airIndex?.weatherNumber("aqi")?.toInt() ?: 0
            val airCode = airIndex?.cleanString("code").orEmpty()
            val text = current.cleanString("text").ifBlank { "天气变化" }
            val iconCode = current.cleanString("icon").takeIf { it.isNotBlank() }
            val wind = current.weatherNumber("windSpeed")?.toInt() ?: 0
            val windDirection = current.cleanString("windDir").takeIf { it.isNotBlank() }
            val windScale = current.cleanString("windScale").takeIf { it.isNotBlank() }?.let { "${it}级" }
            val precipitation = hourly.firstOrNull()?.precipitationChance ?: 0
            val uvIndex = todayRaw?.weatherNumber("uvIndex")
            val currentTemp = current.weatherNumber("temp") ?: Double.NaN
            require(currentTemp.isFinite()) { "和风天气返回了无效温度" }
            val feelsLike = current.weatherNumber("feelsLike")
            val riskAlerts = AlertBuilder.risks(
                precipitation,
                wind,
                daily.firstOrNull()?.windSpeedKph ?: wind,
                if (airCode == "cn-mee" || airCode == "us-epa") aqi else 0,
                daily.firstOrNull(),
            )
            val windLabel = listOfNotNull(windDirection, windScale, "风速 $wind km/h").joinToString(" ")

            WeatherSummary(
                location = location,
                currentTemp = currentTemp,
                highTemp = daily.firstOrNull()?.highTemp ?: currentTemp,
                lowTemp = daily.firstOrNull()?.lowTemp ?: currentTemp,
                feelsLikeTemp = feelsLike,
                humidityPercent = current.weatherNumber("humidity")?.takeIf { it in 0.0..100.0 }?.toInt(),
                pressureHpa = current.weatherNumber("pressure")?.takeIf { it > 0 },
                visibilityKm = current.weatherNumber("vis")?.takeIf { it >= 0 },
                airQualityDisplay = airIndex?.cleanString("aqiDisplay")?.takeIf { it.isNotBlank() }
                    ?: airIndex?.weatherNumber("aqi")?.toString(),
                airQualityStandard = airIndex?.cleanString("name")?.takeIf { it.isNotBlank() } ?: "未提供",
                pollutantSummary = pollutantSummary(airRoot),
                officialAlertStatus = if (!warningAvailable) "官方预警获取失败，不能据此判断无预警"
                    else if (officialAlerts.isEmpty()) "数据源当前未返回有效官方预警"
                    else "已获取 ${officialAlerts.size} 条官方预警；请以发布机构最新信息为准",
                precipitationChance = precipitation,
                windSpeedKph = wind,
                description = text,
                conditionLabel = "$text · $windLabel",
                glyph = WeatherCodeMapper.qWeather(iconCode, text),
                iconCode = iconCode,
                source = settings.providerName.ifBlank { "和风天气" },
                cached = false,
                airQualityIndex = aqi,
                airQualityLabel = airIndex?.cleanString("category")
                    .orEmpty()
                    .ifBlank { "未提供" },
                airQualitySummary = airIndex?.optJSONObject("health")
                    ?.cleanString("effect")
                    .orEmpty()
                    .ifBlank { if (airIndex == null) "空气质量数据不可用，请检查接口权限、配置或网络" else "数据源未提供健康说明" },
                updatedAtEpochMs = System.currentTimeMillis(),
                observedAtEpochMs = runCatching {
                    java.time.OffsetDateTime.parse(current.getString("obsTime")).toInstant().toEpochMilli()
                }.getOrNull(),
                alerts = officialAlerts + riskAlerts,
                hourly = hourly,
                daily = daily,
                windDirection = windDirection,
                windScale = windScale,
                uvIndex = uvIndex,
                cloudCoverPercent = current.weatherNumber("cloud")?.takeIf { it in 0.0..100.0 }?.toInt(),
                sunrise = todayRaw?.cleanString("sunrise")?.takeIf { it.isNotBlank() },
                sunset = todayRaw?.cleanString("sunset")?.takeIf { it.isNotBlank() },
                moonPhase = todayRaw?.cleanString("moonPhase")?.takeIf { it.isNotBlank() },
                lifeIndices = if (parsedIndices.isNotEmpty()) {
                    parsedIndices
                } else {
                    LifeIndexEstimator.estimate(
                        feelsLikeTemp = feelsLike,
                        currentTemp = currentTemp,
                        uvIndex = uvIndex,
                        precipitationChance = precipitation,
                        windSpeedKph = wind,
                        airQualityIndex = if (airCode == "cn-mee" || airCode == "us-epa") aqi else 0,
                    )
                },
            )
        }

    private fun checked(root: JSONObject): JSONObject {
        val code = root.optString("code")
        check(code == "200") { "和风天气返回错误：$code" }
        return root
    }

    private fun loadAir(
        location: LocationResult,
        settings: ApiSettings,
        headers: Map<String, String>,
    ): JSONObject {
        val host = settings.qWeatherAirHost.ifBlank { settings.qWeatherHost }
        val path = "airquality/v1/current/${location.latitude}/${location.longitude}"
        return JsonHttp.get(
            JsonHttp.buildUrl(
                JsonHttp.normalizeBase(host) + "/" + path,
                mapOf("lang" to "zh"),
            ),
            headers,
        )
    }

    private fun url(host: String, path: String, location: String): String =
        JsonHttp.buildUrl(
            JsonHttp.normalizeBase(host) + "/" + path,
            mapOf("location" to location, "lang" to "zh", "unit" to "m"),
        )
}
