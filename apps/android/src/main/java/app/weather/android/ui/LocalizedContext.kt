package app.weather.android.ui

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.weather.android.R
import app.weather.android.model.AppLanguage
import app.weather.android.model.DashboardCardId
import app.weather.android.model.ProviderMode
import java.util.Locale

@Composable
internal fun rememberLocalizedContext(language: AppLanguage): Context {
    val baseContext = LocalContext.current
    return remember(baseContext, language) {
        val tag = language.tag ?: return@remember baseContext
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        baseContext.createConfigurationContext(config)
    }
}

@Composable
internal fun DashboardCardId.localizedTitle(): String = stringResource(
    when (this) {
        DashboardCardId.ALERTS -> R.string.card_alerts_title
        DashboardCardId.DETAILS -> R.string.card_details_title
        DashboardCardId.HOURLY -> R.string.card_hourly_title
        DashboardCardId.AIR_QUALITY -> R.string.card_air_title
        DashboardCardId.LIFE_INDICES -> R.string.card_life_title
        DashboardCardId.ASTRONOMY -> R.string.card_astronomy_title
        DashboardCardId.RADAR -> R.string.card_radar_title
        DashboardCardId.DAILY -> R.string.card_daily_title
    },
)

@Composable
internal fun DashboardCardId.localizedSubtitle(): String = stringResource(
    when (this) {
        DashboardCardId.ALERTS -> R.string.card_alerts_subtitle
        DashboardCardId.DETAILS -> R.string.card_details_subtitle
        DashboardCardId.HOURLY -> R.string.card_hourly_subtitle
        DashboardCardId.AIR_QUALITY -> R.string.card_air_subtitle
        DashboardCardId.LIFE_INDICES -> R.string.card_life_subtitle
        DashboardCardId.ASTRONOMY -> R.string.card_astronomy_subtitle
        DashboardCardId.RADAR -> R.string.card_radar_subtitle
        DashboardCardId.DAILY -> R.string.card_daily_subtitle
    },
)

@Composable
internal fun providerDisplayLabel(mode: ProviderMode): String = when (mode) {
    ProviderMode.OPEN_METEO -> "Open-Meteo"
    ProviderMode.QWEATHER -> stringResource(R.string.provider_qweather)
    ProviderMode.OPEN_WEATHER_MAP -> "OpenWeatherMap"
    ProviderMode.WEATHER_API -> "WeatherAPI.com"
}
