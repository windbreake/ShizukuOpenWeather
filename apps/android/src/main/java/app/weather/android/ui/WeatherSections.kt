package app.weather.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.weather.android.R
import app.weather.android.model.DailyForecast
import app.weather.android.model.HourlyForecast
import app.weather.android.model.LifeIndex
import app.weather.android.model.WeatherAlert
import app.weather.android.model.WeatherSummary
import kotlin.math.roundToInt

@Composable
internal fun DetailsCard(weather: WeatherSummary, opacity: Float) {
    WeatherCard(opacity = opacity) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val notProvided = stringResource(R.string.common_not_provided)
            SectionHeader(
                stringResource(R.string.section_details_title),
                stringResource(R.string.section_details_subtitle),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Metric(
                    stringResource(R.string.metric_high_low),
                    "${weather.highTemp.roundToInt()}° / ${weather.lowTemp.roundToInt()}°",
                    Icons.Rounded.DeviceThermostat,
                )
                Metric(
                    stringResource(R.string.metric_feels_like),
                    weather.feelsLikeTemp?.let { "${it.roundToInt()}°" } ?: notProvided,
                    Icons.Rounded.DeviceThermostat,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Metric(stringResource(R.string.metric_precip_chance), "${weather.precipitationChance}%", Icons.Rounded.Umbrella)
                val windText = listOfNotNull(
                    weather.windDirection,
                    weather.windScale,
                    "${weather.windSpeedKph} km/h",
                ).joinToString(" ")
                Metric(stringResource(R.string.metric_wind), windText, Icons.Rounded.Air)
            }
            val extraParts = buildList {
                add(stringResource(R.string.detail_humidity, weather.humidityPercent?.let { "$it%" } ?: notProvided))
                weather.uvIndex?.let { add(stringResource(R.string.detail_uv, "${(it * 10).roundToInt() / 10.0}")) }
                weather.cloudCoverPercent?.let { add(stringResource(R.string.detail_cloud_cover, it)) }
            }
            Text(
                extraParts.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.detail_pressure, weather.pressureHpa?.let { "$it hPa" } ?: notProvided) +
                    " · " +
                    stringResource(R.string.detail_visibility, weather.visibilityKm?.let { "$it km" } ?: notProvided),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            weather.officialAlertStatus?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun AlertsCard(alerts: List<WeatherAlert>, opacity: Float) {
    WeatherCard(opacity = opacity) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(
                stringResource(R.string.card_alerts_title),
                stringResource(R.string.card_alerts_subtitle),
            )
            alerts.forEachIndexed { index, alert ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        alert.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (alert.official) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        },
                    )
                    Text(
                        alert.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(if (alert.official) R.string.alert_official else R.string.alert_estimated),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (index != alerts.lastIndex) HorizontalDivider()
            }
        }
    }
}

@Composable
internal fun HourlyCard(points: List<HourlyForecast>, opacity: Float) {
    WeatherCard(opacity = opacity) {
        Column(
            modifier = Modifier.padding(vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                SectionHeader(
                    stringResource(R.string.card_hourly_title),
                    stringResource(R.string.section_hourly_subtitle),
                )
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val slotWidth = 76.dp
                val contentWidth = maxOf(maxWidth, slotWidth * points.size + 36.dp)
                Column(Modifier.horizontalScroll(rememberScrollState()).width(contentWidth)) {
                    Row(Modifier.padding(horizontal = 18.dp)) {
                        points.forEach { point ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.width(slotWidth),
                    ) {
                        Text(point.hourLabel, style = MaterialTheme.typography.labelLarge)
                        WeatherGlyphIcon(
                            glyph = point.glyph,
                            contentDescription = point.conditionLabel,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            "${point.temperature.roundToInt()}°",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "${point.precipitationChance}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                        }
                    }
                    TemperatureCurve(points, Modifier.requiredWidth(slotWidth * points.size + 36.dp).padding(horizontal = 18.dp).height(88.dp))
                }
            }
        }
    }
}

@Composable
private fun TemperatureCurve(points: List<HourlyForecast>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    Canvas(modifier) {
        val temperatures = points.map { it.temperature }.filter { it.isFinite() }
        if (temperatures.size != points.size || points.isEmpty()) return@Canvas
        val minimum = temperatures.min()
        val range = (temperatures.max() - minimum).coerceAtLeast(2.0)
        val slot = size.width / points.size
        val margin = 12.dp.toPx()
        val positions = temperatures.mapIndexed { index, temperature ->
            Offset(slot * (index + 0.5f), size.height - margin - ((temperature - minimum) / range * (size.height - margin * 2)).toFloat())
        }
        drawLine(gridColor, Offset(0f, size.height - margin), Offset(size.width, size.height - margin), 1.dp.toPx())
        val curve = Path().apply {
            moveTo(positions.first().x, positions.first().y)
            positions.zipWithNext().forEach { (start, end) ->
                val middleX = (start.x + end.x) / 2
                cubicTo(middleX, start.y, middleX, end.y, end.x, end.y)
            }
        }
        val area = Path().apply {
            addPath(curve)
            lineTo(positions.last().x, size.height)
            lineTo(positions.first().x, size.height)
            close()
        }
        drawPath(area, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.22f), Color.Transparent)))
        drawPath(curve, lineColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        positions.forEach { drawCircle(lineColor, 3.dp.toPx(), it) }
    }
}

@Composable
internal fun AirQualityCard(weather: WeatherSummary, opacity: Float) {
    val usesStandardAqiScale = weather.airQualityStandard == null ||
        (!weather.airQualityStandard.equals("QAQI", ignoreCase = true) && weather.airQualityStandard != "未提供")
    val hasStandardAqi = weather.airQualityIndex > 0 && usesStandardAqiScale
    val progress = weather.airQualityIndex.takeIf { hasStandardAqi }
        ?.let { (it / 300f).coerceIn(0f, 1f) }
        ?: 0f
    WeatherCard(opacity = opacity) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionHeader(
                stringResource(R.string.card_air_title),
                "${weather.airQualityStandard ?: "AQI"} · ${weather.airQualityLabel}",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        weather.airQualityLabel,
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (hasStandardAqi) aqiColor(weather.airQualityIndex)
                        else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        weather.airQualitySummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    weather.pollutantSummary?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.width(18.dp))
                androidx.compose.foundation.layout.Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(86.dp),
                ) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(82.dp),
                        color = if (hasStandardAqi) aqiColor(weather.airQualityIndex)
                        else MaterialTheme.colorScheme.outline,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeWidth = 9.dp,
                    )
                    Text(
                        weather.airQualityDisplay ?: weather.airQualityIndex.takeIf { it > 0 }?.toString() ?: "—",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
internal fun DailyCard(points: List<DailyForecast>, opacity: Float) {
    WeatherCard(opacity = opacity) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SectionHeader(
                stringResource(R.string.card_daily_title),
                stringResource(R.string.section_daily_subtitle, points.size),
            )
            Spacer(Modifier.height(8.dp))
            points.forEachIndexed { index, point ->
                val precipitationLabel = point.precipitationChance?.let {
                    stringResource(R.string.daily_rain_chance, it)
                } ?: point.precipitationAmountMm?.let {
                    stringResource(R.string.daily_precip_mm, "${(it * 10).roundToInt() / 10.0}")
                } ?: stringResource(R.string.daily_precip_na)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.width(64.dp)) {
                        Text(point.dayLabel, style = MaterialTheme.typography.titleMedium)
                        Text(
                            point.dateLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    WeatherGlyphIcon(
                        glyph = point.glyph,
                        contentDescription = point.conditionLabel,
                        modifier = Modifier.size(30.dp),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 14.dp),
                    ) {
                        Text(point.conditionLabel, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "$precipitationLabel · ${stringResource(R.string.daily_wind, point.windSpeedKph)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "${point.highTemp.roundToInt()}° / ${point.lowTemp.roundToInt()}°",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                if (index != points.lastIndex) HorizontalDivider()
            }
        }
    }
}

@Composable
internal fun EnvironmentRow(
    weather: WeatherSummary,
    opacity: Float,
    showAirQuality: Boolean,
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(188.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showAirQuality) {
            val usesStandardAqiScale = weather.airQualityStandard == null ||
                (!weather.airQualityStandard.equals("QAQI", ignoreCase = true) && weather.airQualityStandard != "未提供")
            val hasStandardAqi = weather.airQualityIndex > 0 && usesStandardAqiScale
            WeatherCard(
                opacity = opacity,
                modifier = Modifier.weight(0.4f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        stringResource(
                            if (weather.airQualityLabel != "未提供") R.string.card_air_title else R.string.section_air_unavailable,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    CircularProgressIndicator(
                        progress = { weather.airQualityIndex.takeIf { hasStandardAqi }?.let { (it / 300f).coerceIn(0f, 1f) } ?: 0f },
                        modifier = Modifier.size(62.dp),
                        color = if (hasStandardAqi) aqiColor(weather.airQualityIndex)
                        else MaterialTheme.colorScheme.outline,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeWidth = 7.dp,
                    )
                    Text(
                        if (weather.airQualityDisplay != null) {
                            "${weather.airQualityDisplay} · ${weather.airQualityLabel}"
                        } else if (weather.airQualityIndex > 0) {
                            "${weather.airQualityIndex} · ${weather.airQualityLabel}"
                        } else {
                            weather.airQualityLabel
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (hasStandardAqi) aqiColor(weather.airQualityIndex)
                        else MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
        WeatherCard(
            opacity = opacity,
            modifier = Modifier
                .weight(if (showAirQuality) 0.6f else 1f)
                .clickable {
                    uriHandler.openUri(
                        "https://www.windy.com/?${weather.location.latitude},${weather.location.longitude},8",
                    )
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionHeader(
                    stringResource(R.string.card_radar_title),
                    stringResource(R.string.section_radar_subtitle),
                )
                WeatherGlyphIcon(
                    glyph = weather.glyph,
                    contentDescription = null,
                    modifier = Modifier.size(58.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    stringResource(R.string.radar_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
internal fun LifeIndicesCard(indices: List<LifeIndex>, opacity: Float) {
    val hasEstimated = indices.any { it.estimated }
    WeatherCard(opacity = opacity) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(
                stringResource(R.string.card_life_title),
                stringResource(
                    if (hasEstimated) R.string.section_life_estimated_subtitle else R.string.card_life_subtitle,
                ),
            )
            indices.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    androidx.compose.material3.Icon(
                                        imageVector = lifeIndexIcon(item.type, item.name),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        item.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    item.category,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (item.text.isNotBlank()) {
                                    Text(
                                        item.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun AstronomyCard(weather: WeatherSummary, opacity: Float) {
    WeatherCard(opacity = opacity) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val notProvided = stringResource(R.string.common_not_provided)
            SectionHeader(
                stringResource(R.string.card_astronomy_title),
                stringResource(R.string.section_astronomy_subtitle),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Metric(stringResource(R.string.metric_sunrise), weather.sunrise ?: notProvided, Icons.Rounded.WbTwilight)
                Metric(stringResource(R.string.metric_sunset), weather.sunset ?: notProvided, Icons.Rounded.WbTwilight)
                if (!weather.moonPhase.isNullOrBlank()) {
                    Metric(stringResource(R.string.metric_moon_phase), weather.moonPhase, Icons.Rounded.NightsStay)
                }
            }
        }
    }
}

@Composable
internal fun RadarCard(weather: WeatherSummary, opacity: Float) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    WeatherCard(
        opacity = opacity,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                uriHandler.openUri(
                    "https://www.windy.com/?${weather.location.latitude},${weather.location.longitude},8",
                )
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SectionHeader(
                    stringResource(R.string.card_radar_title),
                    stringResource(R.string.section_radar_subtitle),
                )
                Text(
                    stringResource(R.string.radar_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            WeatherGlyphIcon(
                glyph = weather.glyph,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

private fun lifeIndexIcon(type: String, name: String) = when {
    type == "3" || "穿衣" in name -> Icons.Rounded.Checkroom
    type == "5" || type == "16" || "紫外线" in name || "防晒" in name -> Icons.Rounded.WbSunny
    type == "1" || "运动" in name -> Icons.AutoMirrored.Rounded.DirectionsRun
    type == "2" || "洗车" in name -> Icons.Rounded.DirectionsCar
    else -> Icons.Rounded.WaterDrop
}

private fun aqiColor(aqi: Int): Color = when {
    aqi <= 50 -> Color(0xFF2E8B57)
    aqi <= 100 -> Color(0xFF8B7D20)
    aqi <= 150 -> Color(0xFFB56A24)
    else -> Color(0xFFB13A3A)
}
