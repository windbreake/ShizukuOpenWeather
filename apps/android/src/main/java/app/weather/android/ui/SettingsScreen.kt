package app.weather.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.weather.android.BuildConfig
import app.weather.android.R
import app.weather.android.data.ReleaseUpdateChecker
import app.weather.android.data.UpdateCheckResult
import app.weather.android.data.UpdateErrorKind
import app.weather.android.model.AppLanguage
import app.weather.android.model.AppSettings
import app.weather.android.model.ProviderMode
import app.weather.android.model.ThemeMode
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun SettingsScreen(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    onPickBackground: () -> Unit,
    onOpenAbout: () -> Unit,
    onScrollStateChange: (Boolean) -> Unit,
) {
    val api = settings.api
    val appearance = settings.appearance
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { onScrollStateChange(it) }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp,
            top = 16.dp,
            end = 16.dp,
            bottom = 110.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.common_back),
                    )
                }
                Text(
                    stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                )
            }
            Text(
                stringResource(R.string.settings_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
        }

        item {
            WeatherCard(opacity = appearance.cardOpacity) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SectionHeader(
                        stringResource(R.string.settings_api_title),
                        stringResource(R.string.settings_api_subtitle),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ProviderMode.entries.forEach { mode ->
                            val label = providerDisplayLabel(mode)
                            FilterChip(
                                selected = api.providerMode == mode,
                                onClick = {
                                    onSettingsChange(
                                        settings.copy(
                                            api = api.copy(
                                                providerMode = mode,
                                                providerName = label,
                                            ),
                                        ),
                                    )
                                },
                                label = { Text(label) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = api.providerName,
                        onValueChange = {
                            onSettingsChange(settings.copy(api = api.copy(providerName = it)))
                        },
                        label = { Text(stringResource(R.string.settings_provider_name)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )

                    when (api.providerMode) {
                        ProviderMode.QWEATHER -> {
                            OutlinedTextField(
                                value = api.qWeatherHost,
                                onValueChange = {
                                    onSettingsChange(settings.copy(api = api.copy(qWeatherHost = it)))
                                },
                                label = { Text(stringResource(R.string.settings_qweather_host)) },
                                placeholder = { Text("https://your-host.re.qweatherapi.com") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = api.qWeatherApiKey,
                                onValueChange = {
                                    onSettingsChange(settings.copy(api = api.copy(qWeatherApiKey = it)))
                                },
                                label = { Text(stringResource(R.string.settings_qweather_key)) },
                                supportingText = { Text(stringResource(R.string.settings_key_encrypted_local)) },
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                        }
                        ProviderMode.OPEN_WEATHER_MAP -> {
                            OutlinedTextField(
                                value = api.openWeatherMapApiKey,
                                onValueChange = { onSettingsChange(settings.copy(api = api.copy(openWeatherMapApiKey = it))) },
                                label = { Text(stringResource(R.string.settings_owm_key)) },
                                supportingText = { Text(stringResource(R.string.settings_owm_helper)) },
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                        }
                        ProviderMode.WEATHER_API -> {
                            OutlinedTextField(
                                value = api.weatherApiKey,
                                onValueChange = { onSettingsChange(settings.copy(api = api.copy(weatherApiKey = it))) },
                                label = { Text(stringResource(R.string.settings_weatherapi_key)) },
                                supportingText = { Text(stringResource(R.string.settings_key_encrypted_local)) },
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                        }
                        ProviderMode.OPEN_METEO -> Unit
                    }

                    OutlinedTextField(
                        value = api.amapApiKey,
                        onValueChange = {
                            onSettingsChange(settings.copy(api = api.copy(amapApiKey = it)))
                        },
                        label = { Text(stringResource(R.string.settings_amap_key)) },
                        supportingText = { Text(stringResource(R.string.settings_amap_helper)) },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                }
            }
        }

        item {
            WeatherCard(opacity = appearance.cardOpacity) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SectionHeader(
                        stringResource(R.string.settings_appearance_title),
                        stringResource(R.string.settings_appearance_subtitle),
                    )
                    SettingSwitch(
                        title = stringResource(R.string.settings_frost_title),
                        subtitle = stringResource(R.string.settings_frost_subtitle),
                        checked = appearance.frostEnabled,
                        onCheckedChange = {
                            onSettingsChange(
                                settings.copy(
                                    appearance = appearance.copy(frostEnabled = it),
                                ),
                            )
                        },
                    )
                    Text(
                        stringResource(R.string.settings_card_opacity, (appearance.cardOpacity * 100).roundToInt()),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Slider(
                        value = appearance.cardOpacity,
                        onValueChange = {
                            onSettingsChange(
                                settings.copy(
                                    appearance = appearance.copy(cardOpacity = it),
                                ),
                            )
                        },
                        valueRange = 0.20f..1f,
                        enabled = appearance.frostEnabled,
                    )
                    Text(
                        stringResource(R.string.settings_background_opacity, (appearance.backgroundOpacity * 100).roundToInt()),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Slider(
                        value = appearance.backgroundOpacity,
                        onValueChange = {
                            onSettingsChange(settings.copy(appearance = appearance.copy(backgroundOpacity = it)))
                        },
                        valueRange = 0f..1f,
                        enabled = appearance.backgroundImageUri.isNotBlank(),
                    )
                    SettingSwitch(
                        title = stringResource(R.string.settings_animations_title),
                        subtitle = stringResource(R.string.settings_animations_subtitle),
                        checked = appearance.animationsEnabled,
                        onCheckedChange = {
                            onSettingsChange(
                                settings.copy(
                                    appearance = appearance.copy(animationsEnabled = it),
                                ),
                            )
                        },
                    )
                    SettingSwitch(
                        title = stringResource(R.string.settings_adaptive_text_title),
                        subtitle = stringResource(R.string.settings_adaptive_text_subtitle),
                        checked = appearance.adaptiveText,
                        onCheckedChange = {
                            onSettingsChange(
                                settings.copy(
                                    appearance = appearance.copy(adaptiveText = it),
                                ),
                            )
                        },
                    )
                    Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = appearance.themeMode == mode,
                                onClick = { onSettingsChange(settings.copy(appearance = appearance.copy(themeMode = mode))) },
                                shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                            ) {
                                Text(
                                    stringResource(
                                        when (mode) {
                                            ThemeMode.SYSTEM -> R.string.theme_system
                                            ThemeMode.LIGHT -> R.string.theme_light
                                            ThemeMode.DARK -> R.string.theme_dark
                                        },
                                    ),
                                )
                            }
                        }
                    }
                    Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = appearance.language == lang,
                                onClick = {
                                    onSettingsChange(
                                        settings.copy(appearance = appearance.copy(language = lang)),
                                    )
                                },
                                label = {
                                    Text(
                                        stringResource(
                                            when (lang) {
                                                AppLanguage.SYSTEM -> R.string.lang_system
                                                AppLanguage.ZH_CN -> R.string.lang_zh
                                                AppLanguage.EN -> R.string.lang_en
                                                AppLanguage.JA -> R.string.lang_ja
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_wallpaper), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(
                                    if (appearance.backgroundImageUri.isBlank()) R.string.settings_wallpaper_none
                                    else R.string.settings_wallpaper_selected,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(onClick = onPickBackground) { Text(stringResource(R.string.settings_wallpaper_pick)) }
                    }
                    if (appearance.backgroundImageUri.isNotBlank()) {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                onSettingsChange(
                                    settings.copy(
                                        appearance = appearance.copy(backgroundImageUri = ""),
                                    ),
                                )
                            },
                        ) { Text(stringResource(R.string.settings_wallpaper_remove)) }
                    }
                }
            }
        }

        item {
            WeatherCard(opacity = appearance.cardOpacity) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionHeader(
                        stringResource(R.string.settings_home_title),
                        stringResource(R.string.settings_home_subtitle),
                    )
                    SettingSwitch(
                        stringResource(R.string.card_alerts_title),
                        stringResource(R.string.settings_toggle_alerts_sub),
                        appearance.showAlerts,
                    ) {
                        onSettingsChange(
                            settings.copy(appearance = appearance.toggleCard(app.weather.android.model.DashboardCardId.ALERTS, it)),
                        )
                    }
                    SettingSwitch(
                        stringResource(R.string.card_hourly_title),
                        stringResource(R.string.settings_toggle_hourly_sub),
                        appearance.showHourly,
                    ) {
                        onSettingsChange(
                            settings.copy(appearance = appearance.toggleCard(app.weather.android.model.DashboardCardId.HOURLY, it)),
                        )
                    }
                    SettingSwitch(
                        stringResource(R.string.card_air_title),
                        stringResource(R.string.settings_toggle_air_sub),
                        appearance.showAirQuality,
                    ) {
                        onSettingsChange(
                            settings.copy(appearance = appearance.toggleCard(app.weather.android.model.DashboardCardId.AIR_QUALITY, it)),
                        )
                    }
                    SettingSwitch(
                        stringResource(R.string.card_life_title),
                        stringResource(R.string.settings_toggle_life_sub),
                        app.weather.android.model.DashboardCardId.LIFE_INDICES in appearance.dashboardCards,
                    ) {
                        onSettingsChange(
                            settings.copy(appearance = appearance.toggleCard(app.weather.android.model.DashboardCardId.LIFE_INDICES, it)),
                        )
                    }
                    SettingSwitch(
                        stringResource(R.string.card_astronomy_title),
                        stringResource(R.string.settings_toggle_astro_sub),
                        app.weather.android.model.DashboardCardId.ASTRONOMY in appearance.dashboardCards,
                    ) {
                        onSettingsChange(
                            settings.copy(appearance = appearance.toggleCard(app.weather.android.model.DashboardCardId.ASTRONOMY, it)),
                        )
                    }
                    SettingSwitch(
                        stringResource(R.string.settings_toggle_daily_title),
                        stringResource(R.string.settings_toggle_daily_sub),
                        appearance.showDaily,
                    ) {
                        onSettingsChange(
                            settings.copy(appearance = appearance.toggleCard(app.weather.android.model.DashboardCardId.DAILY, it)),
                        )
                    }
                }
            }
        }

        item {
            WeatherCard(opacity = appearance.cardOpacity) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionHeader(
                        stringResource(R.string.settings_sync_title),
                        stringResource(R.string.settings_sync_subtitle),
                    )
                    Text(
                        stringResource(R.string.settings_offline_hours, settings.refreshIntervalHours),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Slider(
                        value = settings.refreshIntervalHours.toFloat(),
                        onValueChange = {
                            onSettingsChange(
                                settings.copy(refreshIntervalHours = it.roundToInt()),
                            )
                        },
                        valueRange = 1f..12f,
                        steps = 10,
                    )
                }
            }
        }

        item {
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(stringResource(R.string.settings_save_and_refresh))
            }
        }

        item {
            WeatherCard(opacity = appearance.cardOpacity) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !checkingUpdate) {
                                val existing = updateResult
                                if (existing is UpdateCheckResult.UpdateAvailable) {
                                    showUpdateDialog = true
                                    return@clickable
                                }
                                checkingUpdate = true
                                updateResult = null
                                scope.launch {
                                    val result = ReleaseUpdateChecker.checkLatest()
                                    updateResult = result
                                    if (result is UpdateCheckResult.UpdateAvailable) {
                                        showUpdateDialog = true
                                    }
                                    checkingUpdate = false
                                }
                            }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_check_update), style = MaterialTheme.typography.titleMedium)
                            Text(
                                when (val result = updateResult) {
                                    null -> stringResource(R.string.update_idle_sub, BuildConfig.VERSION_NAME)
                                    is UpdateCheckResult.UpToDate -> stringResource(R.string.update_up_to_date, result.currentVersion)
                                    is UpdateCheckResult.UpdateAvailable -> stringResource(R.string.update_available_sub, result.latestVersion)
                                    is UpdateCheckResult.Failed -> when (result.errorKind) {
                                        UpdateErrorKind.NOT_FOUND -> stringResource(R.string.update_err_not_found)
                                        UpdateErrorKind.RATE_LIMITED -> stringResource(R.string.update_err_rate_limited)
                                        UpdateErrorKind.NO_TAG -> stringResource(R.string.update_err_no_tag)
                                        UpdateErrorKind.OTHER -> stringResource(
                                            R.string.update_err_generic,
                                            result.message.ifBlank { stringResource(R.string.update_err_network) },
                                        )
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (checkingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    when (val result = updateResult) {
                        is UpdateCheckResult.UpdateAvailable -> {
                            Row(modifier = Modifier.padding(start = 46.dp, bottom = 6.dp)) {
                                TextButton(onClick = { showUpdateDialog = true }) {
                                    Text(stringResource(R.string.update_view_details))
                                }
                            }
                        }
                        is UpdateCheckResult.Failed -> {
                            Row(modifier = Modifier.padding(start = 46.dp, bottom = 6.dp)) {
                                TextButton(onClick = { uriHandler.openUri(result.fallbackUrl) }) {
                                    Text(stringResource(R.string.update_open_releases))
                                }
                            }
                        }
                        else -> Unit
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAbout)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_about), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.settings_about_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    val availableUpdate = updateResult as? UpdateCheckResult.UpdateAvailable
    if (showUpdateDialog && availableUpdate != null) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            shape = RoundedCornerShape(12.dp),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.update_dialog_title, availableUpdate.latestVersion))
                    Text(
                        buildString {
                            append(stringResource(R.string.update_dialog_current, BuildConfig.VERSION_NAME))
                            availableUpdate.publishedAt?.let {
                                append(" · ")
                                append(stringResource(R.string.update_dialog_published, it))
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = availableUpdate.notes.ifBlank { stringResource(R.string.update_dialog_no_notes) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) {
                    Text(stringResource(R.string.update_dialog_later))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpdateDialog = false
                        uriHandler.openUri(availableUpdate.releaseUrl)
                    },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(stringResource(R.string.update_dialog_download))
                }
            },
        )
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
