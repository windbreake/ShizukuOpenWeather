package app.weather.android.data

import app.weather.android.model.AlertKind
import app.weather.android.model.AlertSeverity
import app.weather.android.model.DailyForecast
import app.weather.android.model.HourlyForecast
import app.weather.android.model.LifeIndex
import app.weather.android.model.WeatherAlert
import app.weather.android.model.WeatherCodeMapper
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import org.json.JSONArray
import org.json.JSONObject

internal object QWeatherParser {
    fun hourly(root: JSONObject): List<HourlyForecast> {
        val items = root.optJSONArray("hourly") ?: JSONArray()
        return (0 until items.length()).mapNotNull { index ->
            val item = items.optJSONObject(index) ?: return@mapNotNull null
            val text = item.optString("text", "天气变化")
            val iconCode = item.optString("icon").takeIf { it.isNotBlank() }
            val time = item.optString("fxTime")
            HourlyForecast(
                time = time,
                hourLabel = runCatching {
                    OffsetDateTime.parse(time).format(DateTimeFormatter.ofPattern("HH:mm"))
                }.getOrDefault(time.substringAfter('T').take(5)),
                temperature = item.optDouble("temp"),
                precipitationChance = item.optInt("pop"),
                windSpeedKph = item.optDouble("windSpeed").toInt(),
                glyph = WeatherCodeMapper.qWeather(iconCode, text),
                iconCode = iconCode,
                conditionLabel = text,
            )
        }
    }

    fun daily(root: JSONObject): List<DailyForecast> {
        val items = root.optJSONArray("daily") ?: JSONArray()
        return (0 until items.length()).mapNotNull { index ->
            val item = items.optJSONObject(index) ?: return@mapNotNull null
            val date = item.optString("fxDate")
            val localDate = runCatching { LocalDate.parse(date) }
                .getOrDefault(LocalDate.now().plusDays(index.toLong()))
            val dayText = item.optString("textDay", "天气变化")
            val nightText = item.optString("textNight")
            val iconCode = item.optString("iconDay").takeIf { it.isNotBlank() }
            DailyForecast(
                date = date,
                dayLabel = if (index == 0) "今天" else localDate.dayOfWeek.zhLabel(),
                dateLabel = localDate.format(DateTimeFormatter.ofPattern("MM/dd")),
                highTemp = item.optDouble("tempMax"),
                lowTemp = item.optDouble("tempMin"),
                precipitationChance = null,
                precipitationAmountMm = item.optDouble("precip", Double.NaN)
                    .takeIf { it.isFinite() },
                windSpeedKph = item.optDouble("windSpeedDay").toInt(),
                glyph = WeatherCodeMapper.qWeather(iconCode, dayText),
                iconCode = iconCode,
                conditionLabel = listOf(dayText, nightText)
                    .filter { it.isNotBlank() }
                    .joinToString(" / "),
            )
        }
    }

    fun warnings(root: JSONObject?, now: java.time.Instant = java.time.Instant.now()): List<WeatherAlert> {
        root?.optJSONArray("alerts")?.let { items ->
            val superseded = buildSet {
                for (index in 0 until items.length()) {
                    val previous = items.optJSONObject(index)?.optJSONObject("messageType")
                        ?.optJSONArray("supersedes") ?: continue
                    for (old in 0 until previous.length()) add(previous.optString(old))
                }
            }
            return (0 until items.length()).mapNotNull { index ->
                val item = items.optJSONObject(index) ?: return@mapNotNull null
                if (item.optString("id") in superseded ||
                    item.optJSONObject("messageType")?.optString("code") == "cancel") return@mapNotNull null
                val expiry = runCatching { OffsetDateTime.parse(item.optString("expireTime")).toInstant() }.getOrNull()
                if (expiry != null && !expiry.isAfter(now)) return@mapNotNull null
                val event = item.optJSONObject("eventType")?.optString("name").orEmpty()
                val title = item.cleanText("headline").ifBlank { event.ifBlank { "天气预警" } }
                WeatherAlert(
                    id = item.optString("id").ifBlank { "alert-$index" },
                    title = title,
                    severity = when (item.optString("severity")) {
                        "minor", "unknown" -> AlertSeverity.INFO
                        "moderate" -> AlertSeverity.WATCH
                        else -> AlertSeverity.WARNING
                    },
                    kind = warningKind("$event $title"),
                    detail = listOf(
                        item.cleanText("description"),
                        item.cleanText("instruction"),
                        item.cleanText("senderName").takeIf { it.isNotBlank() }?.let { "发布机构：$it" }.orEmpty(),
                        item.cleanText("issuedTime").takeIf { it.isNotBlank() }?.let { "发布时间：$it" }.orEmpty(),
                        "有效期：${item.cleanText("effectiveTime")} 至 ${item.cleanText("expireTime")}",
                    ).filter(String::isNotBlank).joinToString("\n"),
                    official = true,
                )
            }
        }
        val items = root?.optJSONArray("warning") ?: return emptyList()
        return (0 until items.length()).mapNotNull { index ->
            val item = items.optJSONObject(index) ?: return@mapNotNull null
            val title = item.optString("title")
                .ifBlank { item.optString("typeName", "天气预警") }
            val level = item.optString("level").takeIf { it.isNotBlank() }
            val start = item.optString("startTime").takeIf { it.isNotBlank() }
            val end = item.optString("endTime").takeIf { it.isNotBlank() }
            WeatherAlert(
                id = item.optString("id").ifBlank { "warning-$index" },
                title = title,
                severity = when (level) {
                    "蓝", "蓝色" -> AlertSeverity.INFO
                    "黄", "黄色", "橙", "橙色" -> AlertSeverity.WATCH
                    else -> AlertSeverity.WARNING
                },
                kind = when {
                    "风" in title -> AlertKind.WIND
                    "寒" in title || "雪" in title || "冰" in title -> AlertKind.COLD
                    "高温" in title || "热" in title -> AlertKind.HEAT
                    "空气" in title || "霾" in title -> AlertKind.AIR
                    else -> AlertKind.RAIN
                },
                detail = buildString {
                    append(item.optString("text").ifBlank { title })
                    if (start != null || end != null) {
                        append("\n有效期：")
                        append(start.orEmpty())
                        append(" 至 ")
                        append(end.orEmpty())
                    }
                },
                official = true,
            )
        }
    }

    private fun warningKind(text: String): AlertKind {
        val normalized = text.lowercase(java.util.Locale.ROOT)
        return when {
            "风" in text || "wind" in normalized -> AlertKind.WIND
            "寒" in text || "雪" in text || "冰" in text || "cold" in normalized || "snow" in normalized -> AlertKind.COLD
            "高温" in text || "heat" in normalized -> AlertKind.HEAT
            "霾" in text || "空气" in text || "air" in normalized -> AlertKind.AIR
            else -> AlertKind.RAIN
        }
    }

    private fun JSONObject.cleanText(key: String): String =
        if (isNull(key)) "" else optString(key).trim().takeUnless { it == "null" }.orEmpty()

    fun indices(root: JSONObject?): List<LifeIndex> {
        val items = root?.optJSONArray("daily") ?: return emptyList()
        return (0 until items.length()).mapNotNull { index ->
            val item = items.optJSONObject(index) ?: return@mapNotNull null
            val name = item.cleanText("name")
            val category = item.cleanText("category")
            if (name.isBlank() && category.isBlank()) return@mapNotNull null
            LifeIndex(
                type = item.cleanText("type"),
                name = name.ifBlank { "生活指数" },
                category = category.ifBlank { "暂无" },
                text = item.cleanText("text"),
                estimated = false,
            )
        }
    }
}
