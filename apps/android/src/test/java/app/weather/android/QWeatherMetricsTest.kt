package app.weather.android

import app.weather.android.data.QWeatherParser
import app.weather.android.data.pollutantSummary
import app.weather.android.data.selectAirIndex
import app.weather.android.data.weatherNumber
import app.weather.android.model.AlertSeverity
import java.time.Instant
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class QWeatherMetricsTest {
    @Test fun missingReadingsAreNotZero() {
        val now = JSONObject("""{"humidity":"","feelsLike":null,"pressure":"1013","vis":"0.8"}""")
        assertNull(now.weatherNumber("humidity"))
        assertNull(now.weatherNumber("feelsLike"))
        assertEquals(1013.0, now.weatherNumber("pressure")!!, 0.001)
        assertEquals(0.8, now.weatherNumber("vis")!!, 0.001)
    }

    @Test fun airStandardsAndUnitsArePreserved() {
        val root = JSONObject("""{"indexes":[{"code":"qaqi","aqi":0.9},{"code":"cn-mee","aqi":0}],"pollutants":[{"name":"CO","concentration":{"value":0.25,"unit":"ppm"}}]}""")
        assertEquals("cn-mee", selectAirIndex(root)!!.getString("code"))
        assertEquals("CO 0.25 ppm", pollutantSummary(root))
        assertNull(selectAirIndex(JSONObject()))
        assertEquals(0.9, selectAirIndex(JSONObject("""{"indexes":[{"code":"qaqi","aqi":0.9}]}"""))!!.weatherNumber("aqi")!!, 0.001)
    }

    @Test fun activeAlertsExcludeCancelledSupersededAndExpired() {
        val root = JSONObject("""{"alerts":[
          {"id":"old","expireTime":"2030-01-01T00:00Z"},
          {"id":"new","messageType":{"code":"update","supersedes":["old"]},"severity":"moderate","headline":"大风预警","description":"注意防风","instruction":"关窗","expireTime":"2030-01-01T00:00Z"},
          {"id":"cancel","messageType":{"code":"cancel"}},
          {"id":"expired","expireTime":"2020-01-01T00:00Z"}
        ]}""")
        val alerts = QWeatherParser.warnings(root, Instant.parse("2026-01-01T00:00:00Z"))
        assertEquals(1, alerts.size)
        assertEquals("new", alerts.single().id)
        assertEquals(AlertSeverity.WATCH, alerts.single().severity)
        assertTrue(alerts.single().detail.contains("关窗"))
    }

    @Test
    fun parsesQWeatherLifeIndicesAndEstimatesFallback() {
        val root = JSONObject(
            """{"code":"200","daily":[{"type":"1","name":"运动指数","category":"较不宜","text":"注意保暖"},{"type":"3","name":"穿衣指数","category":"寒冷","text":"羽绒服"}]}""",
        )
        val parsed = QWeatherParser.indices(root)
        assertEquals(2, parsed.size)
        assertEquals("运动指数", parsed[0].name)
        assertFalse(parsed[0].estimated)

        val estimated = app.weather.android.data.LifeIndexEstimator.estimate(
            feelsLikeTemp = -5.0,
            currentTemp = -2.0,
            uvIndex = 2.0,
            precipitationChance = 10,
            windSpeedKph = 12,
            airQualityIndex = 60,
        )
        assertEquals(4, estimated.size)
        assertTrue(estimated.all { it.estimated })
    }

    @Test
    fun mapsUsAqiAndWindDirection() {
        assertEquals("良好 (Good)", app.weather.android.model.WeatherCodeMapper.usAqi(35).first)
        assertEquals("对敏感人群不健康", app.weather.android.model.WeatherCodeMapper.usAqi(120).first)
        assertEquals("北风", app.weather.android.model.WeatherCodeMapper.windDirectionLabel(0.0))
        assertEquals("东风", app.weather.android.model.WeatherCodeMapper.windDirectionLabel(90.0))
        assertEquals("西南风", app.weather.android.model.WeatherCodeMapper.windDirectionLabel(225.0))
    }

    @Test
    fun togglesDashboardCardsAndKeepsLegacyFlagsInSync() {
        val initial = app.weather.android.model.AppearanceSettings()
        val removed = initial.toggleCard(app.weather.android.model.DashboardCardId.HOURLY, false)
        assertFalse(removed.showHourly)
        assertFalse(app.weather.android.model.DashboardCardId.HOURLY in removed.dashboardCards)
        val restored = removed.toggleCard(app.weather.android.model.DashboardCardId.HOURLY, true)
        assertTrue(restored.showHourly)
        assertTrue(app.weather.android.model.DashboardCardId.HOURLY in restored.dashboardCards)
    }
}
