package app.weather.android.model

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

enum class ProviderMode {
    OPEN_METEO,
    QWEATHER,
    OPEN_WEATHER_MAP,
    WEATHER_API,
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    ZH_CN("zh-CN"),
    EN("en"),
    JA("ja"),
}

enum class WeatherGlyph {
    CLEAR,
    CLOUDY,
    RAIN,
    DRIZZLE,
    STORM,
    SNOW,
    MIST,
}

enum class AlertSeverity {
    INFO,
    WATCH,
    WARNING,
}

enum class AlertKind {
    RAIN,
    WIND,
    AIR,
    HEAT,
    COLD,
}

data class LocationResult(
    val key: String,
    val label: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val adcode: String? = null,
) {
    val cacheIdentity: String
        get() = "$key|${latitude.toBits()}|${longitude.toBits()}"
}

data class HourlyForecast(
    val time: String,
    val hourLabel: String,
    val temperature: Double,
    val precipitationChance: Int,
    val windSpeedKph: Int,
    val glyph: WeatherGlyph,
    val iconCode: String?,
    val conditionLabel: String,
)

data class DailyForecast(
    val date: String,
    val dayLabel: String,
    val dateLabel: String,
    val highTemp: Double,
    val lowTemp: Double,
    val precipitationChance: Int?,
    val precipitationAmountMm: Double? = null,
    val windSpeedKph: Int,
    val glyph: WeatherGlyph,
    val iconCode: String?,
    val conditionLabel: String,
)

data class WeatherAlert(
    val id: String,
    val title: String,
    val severity: AlertSeverity,
    val kind: AlertKind,
    val detail: String,
    val official: Boolean,
)

enum class DashboardCardId(val title: String, val subtitle: String) {
    ALERTS("天气提醒", "官方预警与风险提示"),
    DETAILS("详情指标", "体感、湿度、风向风力、气压与能见度"),
    HOURLY("分时预报", "未来 24 小时温度曲线与降水"),
    AIR_QUALITY("空气质量", "AQI 指数与污染物浓度"),
    LIFE_INDICES("生活指数", "穿衣、紫外线、运动、洗车等建议"),
    ASTRONOMY("日出日落", "日出、日落与月相信息"),
    RADAR("气象雷达", "Windy 降水与风场入口"),
    DAILY("未来天气", "多日温度与降水趋势");

    companion object {
        val DEFAULT_ORDER: List<DashboardCardId> = listOf(
            DETAILS,
            ALERTS,
            HOURLY,
            AIR_QUALITY,
            RADAR,
            LIFE_INDICES,
            ASTRONOMY,
            DAILY,
        )
    }
}

data class LifeIndex(
    val type: String,
    val name: String,
    val category: String,
    val text: String,
    val estimated: Boolean = false,
)

data class WeatherSummary(
    val location: LocationResult,
    val currentTemp: Double,
    val highTemp: Double,
    val lowTemp: Double,
    val feelsLikeTemp: Double?,
    val humidityPercent: Int?,
    val precipitationChance: Int,
    val windSpeedKph: Int,
    val description: String,
    val conditionLabel: String,
    val glyph: WeatherGlyph,
    val iconCode: String?,
    val source: String,
    val cached: Boolean,
    val airQualityIndex: Int,
    val airQualityLabel: String,
    val airQualitySummary: String,
    val updatedAtEpochMs: Long,
    val alerts: List<WeatherAlert>,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>,
    val observedAtEpochMs: Long? = null,
    val pressureHpa: Double? = null,
    val visibilityKm: Double? = null,
    val airQualityDisplay: String? = null,
    val airQualityStandard: String? = null,
    val pollutantSummary: String? = null,
    val officialAlertStatus: String? = null,
    val windDirection: String? = null,
    val windScale: String? = null,
    val uvIndex: Double? = null,
    val cloudCoverPercent: Int? = null,
    val sunrise: String? = null,
    val sunset: String? = null,
    val moonPhase: String? = null,
    val lifeIndices: List<LifeIndex> = emptyList(),
) {
    val qWeatherIconUrl: String?
        get() = iconCode?.takeIf { it.isNotBlank() }?.let {
            "https://cdn.jsdelivr.net/npm/qweather-icons/icons/$it.svg"
        }
}

data class ApiSettings(
    val providerMode: ProviderMode = ProviderMode.OPEN_METEO,
    val providerName: String = "Open-Meteo",
    val openMeteoWeatherUrl: String = "https://api.open-meteo.com/v1/forecast",
    val openMeteoAirUrl: String = "https://air-quality-api.open-meteo.com/v1/air-quality",
    val geocodingUrl: String = "https://geocoding-api.open-meteo.com/v1/search",
    val qWeatherHost: String = "",
    val qWeatherAirHost: String = "",
    val qWeatherApiKey: String = "",
    val amapGeocodingUrl: String = "https://restapi.amap.com/v3/assistant/inputtips",
    val amapApiKey: String = "",
    val openWeatherMapBaseUrl: String = "https://api.openweathermap.org",
    val openWeatherMapApiKey: String = "",
    val weatherApiBaseUrl: String = "https://api.weatherapi.com/v1",
    val weatherApiKey: String = "",
) {
    val weatherCacheIdentity: String
        get() {
            val material = listOf(
                providerMode.name,
                providerName,
                openMeteoWeatherUrl,
                openMeteoAirUrl,
                qWeatherHost,
                qWeatherAirHost,
                qWeatherApiKey,
                openWeatherMapBaseUrl,
                openWeatherMapApiKey,
                weatherApiBaseUrl,
                weatherApiKey,
            ).joinToString("\u001F")
            return MessageDigest.getInstance("SHA-256")
                .digest(material.toByteArray(StandardCharsets.UTF_8))
                .take(12)
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        }
}

data class AppearanceSettings(
    val frostEnabled: Boolean = true,
    val cardOpacity: Float = 0.88f,
    val animationsEnabled: Boolean = true,
    val adaptiveText: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val backgroundImageUri: String = "",
    val backgroundOpacity: Float = 1f,
    val showAlerts: Boolean = true,
    val showAirQuality: Boolean = true,
    val showHourly: Boolean = true,
    val showDaily: Boolean = true,
    val dashboardCards: List<DashboardCardId> = DashboardCardId.DEFAULT_ORDER,
) {
    fun withDashboardCards(cards: List<DashboardCardId>): AppearanceSettings {
        val unique = cards.distinct()
        return copy(
            dashboardCards = unique,
            showAlerts = DashboardCardId.ALERTS in unique,
            showAirQuality = DashboardCardId.AIR_QUALITY in unique,
            showHourly = DashboardCardId.HOURLY in unique,
            showDaily = DashboardCardId.DAILY in unique,
        )
    }

    fun toggleCard(id: DashboardCardId, enabled: Boolean): AppearanceSettings {
        val next = if (enabled) {
            if (id in dashboardCards) dashboardCards else dashboardCards + id
        } else {
            dashboardCards.filterNot { it == id }
        }
        return withDashboardCards(next)
    }
}

data class AppSettings(
    val api: ApiSettings = ApiSettings(),
    val appearance: AppearanceSettings = AppearanceSettings(),
    val refreshIntervalHours: Int = 2,
)

object WeatherCodeMapper {
    fun openMeteo(code: Int): Pair<WeatherGlyph, String> = when (code) {
        0 -> WeatherGlyph.CLEAR to "晴"
        1 -> WeatherGlyph.CLEAR to "大部晴朗"
        2 -> WeatherGlyph.CLOUDY to "局部多云"
        3 -> WeatherGlyph.CLOUDY to "阴"
        45, 48 -> WeatherGlyph.MIST to "雾"
        51, 53, 55, 56, 57 -> WeatherGlyph.DRIZZLE to "毛毛雨"
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherGlyph.RAIN to "降雨"
        71, 73, 75, 77, 85, 86 -> WeatherGlyph.SNOW to "降雪"
        95, 96, 99 -> WeatherGlyph.STORM to "雷暴"
        else -> WeatherGlyph.CLOUDY to "天气变化"
    }

    fun qWeather(iconCode: String?, text: String): WeatherGlyph {
        val code = iconCode?.toIntOrNull() ?: 0
        return when {
            code in 302..304 || "雷" in text -> WeatherGlyph.STORM
            code in 300..318 || code in 350..351 || code == 399 ->
                if ("小雨" in text || "毛毛雨" in text) WeatherGlyph.DRIZZLE else WeatherGlyph.RAIN
            code in 400..499 -> WeatherGlyph.SNOW
            code in 500..515 -> WeatherGlyph.MIST
            code == 100 || code == 150 -> WeatherGlyph.CLEAR
            else -> WeatherGlyph.CLOUDY
        }
    }

    fun openWeatherMap(iconCode: String?, text: String): WeatherGlyph {
        val code = iconCode.orEmpty().take(2).toIntOrNull() ?: 0
        return when {
            code == 11 || "雷" in text -> WeatherGlyph.STORM
            code == 9 || "毛毛雨" in text -> WeatherGlyph.DRIZZLE
            code == 10 || "雨" in text -> WeatherGlyph.RAIN
            code == 13 || "雪" in text -> WeatherGlyph.SNOW
            code == 50 || "雾" in text || "霾" in text -> WeatherGlyph.MIST
            code == 1 || "晴" in text -> WeatherGlyph.CLEAR
            else -> WeatherGlyph.CLOUDY
        }
    }

    fun weatherApi(conditionCode: Int, text: String): WeatherGlyph = when {
        conditionCode == 1087 || conditionCode in 1273..1282 || "雷" in text -> WeatherGlyph.STORM
        conditionCode in setOf(1150, 1153, 1168, 1171) -> WeatherGlyph.DRIZZLE
        conditionCode in setOf(1063, 1072, 1180, 1183, 1186, 1189, 1192, 1195, 1198, 1201) ||
            conditionCode in 1240..1246 || "雨" in text -> WeatherGlyph.RAIN
        conditionCode in setOf(1066, 1069, 1114, 1117, 1204, 1207, 1237) ||
            conditionCode in 1210..1225 || conditionCode in 1255..1264 || "雪" in text -> WeatherGlyph.SNOW
        conditionCode in setOf(1030, 1135, 1147) || "雾" in text || "霾" in text -> WeatherGlyph.MIST
        conditionCode == 1000 || "晴" in text -> WeatherGlyph.CLEAR
        else -> WeatherGlyph.CLOUDY
    }

    fun aqi(value: Int): Pair<String, String> = when {
        value <= 0 -> "未提供" to "当前数据源未返回空气质量。"
        value <= 50 -> "优" to "空气质量优秀，适合户外活动。"
        value <= 100 -> "良" to "空气质量良好，敏感人群可适当关注。"
        value <= 150 -> "轻度污染" to "敏感人群建议减少长时间户外活动。"
        value <= 200 -> "中度污染" to "建议减少户外运动并做好防护。"
        value <= 300 -> "重度污染" to "建议减少户外活动并做好防护。"
        else -> "严重污染" to "建议尽量停留室内并减少开窗。"
    }

    fun usAqi(value: Int): Pair<String, String> = when {
        value <= 0 -> "未提供" to "当前数据源未返回空气质量。"
        value <= 50 -> "良好 (Good)" to "空气质量令人满意，污染风险很低。"
        value <= 100 -> "中等 (Moderate)" to "空气质量可接受，极少数敏感人群需注意。"
        value <= 150 -> "对敏感人群不健康" to "儿童、老年人及呼吸道敏感人群建议减少户外剧烈活动。"
        value <= 200 -> "不健康" to "所有人可能出现健康影响，建议减少长时间户外活动。"
        value <= 300 -> "非常不健康" to "健康警报：建议避免户外活动并保持室内空气清洁。"
        else -> "危险" to "严重健康风险，请避免所有户外活动。"
    }

    fun windDirectionLabel(degrees: Double): String {
        val normalized = ((degrees % 360.0) + 360.0) % 360.0
        val directions = listOf("北风", "东北风", "东风", "东南风", "南风", "西南风", "西风", "西北风")
        val index = (((normalized + 22.5) / 45.0).toInt()) % directions.size
        return directions[index]
    }
}
