package app.weather.android.ui


import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.weather.android.R
import app.weather.android.WeatherUiState
import app.weather.android.model.DashboardCardId
import app.weather.android.model.WeatherGlyph
import app.weather.android.model.WeatherSummary
import coil.compose.AsyncImage
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.roundToInt

@Composable
internal fun WeatherDashboard(
    state: WeatherUiState,
    onRefresh: () -> Unit,
    onOpenLocations: () -> Unit,
    onScrollStateChange: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateDashboardCards: (List<DashboardCardId>) -> Unit,
) {
    val listState = rememberLazyListState()
    var showCardEditor by remember { mutableStateOf(false) }
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { onScrollStateChange(it) }
    }
    val appearance = state.settings.appearance
    val backgroundUri = appearance.backgroundImageUri
    val backgroundOverlayAlpha = if (appearance.adaptiveText) 0.78f else 0.58f
    Box(modifier = Modifier.fillMaxSize()) {
        if (backgroundUri.isNotBlank()) {
            AsyncImage(
                model = backgroundUri,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.background.copy(alpha = backgroundOverlayAlpha),
                    ),
            )
        }

        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.weather == null -> EmptyWeatherState(onRefresh)
            else -> {
                val weather = state.weather
                val cardOpacity = if (state.settings.appearance.frostEnabled) {
                    state.settings.appearance.cardOpacity
                } else 1f
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 14.dp,
                        top = 14.dp,
                        end = 14.dp,
                        bottom = 110.dp,
                    ),
                ) {
                    item(key = "hero") {
                        WeatherSectionEntrance(index = 0) {
                            WeatherHero(
                                weather = weather,
                                opacity = cardOpacity,
                                refreshing = state.refreshing,
                                onRefresh = onRefresh,
                                onOpenLocations = onOpenLocations,
                                onOpenSettings = onOpenSettings,
                            )
                        }
                    }
                    val cardOrder = state.settings.appearance.dashboardCards
                    var cursor = 0
                    while (cursor < cardOrder.size) {
                        val cardId = cardOrder[cursor]
                        val nextId = cardOrder.getOrNull(cursor + 1)
                        val pairAirAndRadar = (cardId == DashboardCardId.AIR_QUALITY && nextId == DashboardCardId.RADAR) ||
                            (cardId == DashboardCardId.RADAR && nextId == DashboardCardId.AIR_QUALITY)
                        if (pairAirAndRadar) {
                            val sectionIndex = cursor + 1
                            item(key = "environment-row") {
                                WeatherSectionEntrance(index = sectionIndex) {
                                    EnvironmentRow(
                                        weather = weather,
                                        opacity = cardOpacity,
                                        showAirQuality = true,
                                    )
                                }
                            }
                            cursor += 2
                            continue
                        }
                        val sectionIndex = cursor + 1
                        when (cardId) {
                            DashboardCardId.DETAILS -> item(key = "details") {
                                WeatherSectionEntrance(index = sectionIndex) {
                                    DetailsCard(weather = weather, opacity = cardOpacity)
                                }
                            }
                            DashboardCardId.ALERTS -> if (weather.alerts.isNotEmpty()) {
                                item(key = "alerts") {
                                    WeatherSectionEntrance(index = sectionIndex) {
                                        AlertsCard(alerts = weather.alerts, opacity = cardOpacity)
                                    }
                                }
                            }
                            DashboardCardId.HOURLY -> item(key = "hourly") {
                                WeatherSectionEntrance(index = sectionIndex) {
                                    HourlyCard(points = weather.hourly, opacity = cardOpacity)
                                }
                            }
                            DashboardCardId.AIR_QUALITY -> item(key = "air-quality") {
                                WeatherSectionEntrance(index = sectionIndex) {
                                    AirQualityCard(weather = weather, opacity = cardOpacity)
                                }
                            }
                            DashboardCardId.LIFE_INDICES -> if (weather.lifeIndices.isNotEmpty()) {
                                item(key = "life-indices") {
                                    WeatherSectionEntrance(index = sectionIndex) {
                                        LifeIndicesCard(indices = weather.lifeIndices, opacity = cardOpacity)
                                    }
                                }
                            }
                            DashboardCardId.ASTRONOMY -> if (weather.sunrise != null || weather.sunset != null || weather.moonPhase != null) {
                                item(key = "astronomy") {
                                    WeatherSectionEntrance(index = sectionIndex) {
                                        AstronomyCard(weather = weather, opacity = cardOpacity)
                                    }
                                }
                            }
                            DashboardCardId.RADAR -> item(key = "radar") {
                                WeatherSectionEntrance(index = sectionIndex) {
                                    RadarCard(weather = weather, opacity = cardOpacity)
                                }
                            }
                            DashboardCardId.DAILY -> if (weather.daily.isNotEmpty()) {
                                item(key = "daily") {
                                    WeatherSectionEntrance(index = sectionIndex) {
                                        DailyCard(points = weather.daily, opacity = cardOpacity)
                                    }
                                }
                            }
                        }
                        cursor += 1
                    }
                    item(key = "source") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.dash_source, weather.source) +
                                    if (weather.cached) " · ${stringResource(R.string.dash_local_cache)}" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { showCardEditor = true }) {
                                Icon(
                                    Icons.Rounded.DashboardCustomize,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(" ${stringResource(R.string.dash_customize_cards)}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCardEditor) {
        DashboardCardEditorDialog(
            initialCards = state.settings.appearance.dashboardCards,
            onDismiss = { showCardEditor = false },
            onApply = onUpdateDashboardCards,
        )
    }
}

@Composable
private fun WeatherSectionEntrance(index: Int, content: @Composable () -> Unit) {
    val animationsEnabled = LocalWeatherAnimations.current
    var hasEntered by rememberSaveable { mutableStateOf(false) }
    val visibility = remember { MutableTransitionState(hasEntered || !animationsEnabled) }
    LaunchedEffect(animationsEnabled) {
        if (animationsEnabled && !hasEntered) {
            visibility.targetState = true
            hasEntered = true
        } else if (!animationsEnabled) {
            visibility.targetState = true
        }
    }
    AnimatedVisibility(
        visibleState = visibility,
        enter = if (animationsEnabled) {
            fadeIn(tween(420, delayMillis = index * 52, easing = LinearOutSlowInEasing)) +
                slideInVertically(
                    animationSpec = tween(420, delayMillis = index * 52, easing = LinearOutSlowInEasing),
                    initialOffsetY = { height -> height / 18 },
                ) +
                scaleIn(
                    initialScale = 0.985f,
                    animationSpec = tween(420, delayMillis = index * 52, easing = LinearOutSlowInEasing),
                )
        } else {
            EnterTransition.None
        },
        label = "weather-section-entrance-$index",
    ) {
        content()
    }
}

@Composable
private fun WeatherHero(
    weather: WeatherSummary,
    opacity: Float,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenLocations: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val animationsEnabled = LocalWeatherAnimations.current
    val heroColor by animateColorAsState(
        targetValue = weather.glyph.heroColor(),
        animationSpec = if (animationsEnabled) tween(520, easing = LinearOutSlowInEasing) else snap(),
        label = "weather-hero-color",
    )
    val refreshRotation = remember { Animatable(0f) }
    LaunchedEffect(refreshing, animationsEnabled) {
        if (refreshing && animationsEnabled) {
            while (isActive) {
                refreshRotation.animateTo(360f, tween(900, easing = LinearEasing))
                refreshRotation.snapTo(0f)
            }
        } else {
            if (animationsEnabled && refreshRotation.value > 0f) {
                refreshRotation.animateTo(360f, tween(320, easing = LinearEasing))
            }
            refreshRotation.snapTo(0f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(244.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(heroColor.copy(alpha = if (LocalWeatherFrostEnabled.current) opacity else 1f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        weather.location.label,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        weather.location.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.84f),
                    )
                    val observedText = weather.observedAtEpochMs?.let {
                        val stamp = java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault())
                            .format(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm"))
                        stringResource(R.string.dash_observed, stamp)
                    }.orEmpty()
                    val syncedStamp = java.time.Instant.ofEpochMilli(weather.updatedAtEpochMs)
                        .atZone(java.time.ZoneId.systemDefault())
                        .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                    val syncedText = stringResource(R.string.dash_synced, syncedStamp)
                    Text(
                        text = buildString {
                            if (observedText.isNotEmpty()) {
                                append(observedText)
                                append(" · ")
                            }
                            append(syncedText)
                            if (weather.cached) {
                                append(" · ")
                                append(stringResource(R.string.dash_local_cache))
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.84f),
                    )
                }
                Row {
                    IconButton(onClick = onRefresh, enabled = !refreshing) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.dash_refresh),
                            tint = Color.White,
                            modifier = Modifier.graphicsLayer { rotationZ = refreshRotation.value },
                        )
                    }
                    IconButton(onClick = onOpenLocations) {
                        Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.dash_search), tint = Color.White)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.dash_open_settings), tint = Color.White)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    AnimatedContent(
                        targetState = weather.currentTemp.roundToInt(),
                        transitionSpec = {
                            if (animationsEnabled) {
                                (fadeIn(tween(380, easing = LinearOutSlowInEasing)) +
                                    slideInVertically(spring(dampingRatio = 0.92f, stiffness = 360f)) { it / 5 }) togetherWith
                                    (fadeOut(tween(180, easing = FastOutLinearInEasing)) +
                                        slideOutVertically(tween(220, easing = FastOutLinearInEasing)) { -it / 5 })
                            } else {
                                EnterTransition.None togetherWith ExitTransition.None
                            }
                        },
                        label = "temperature-change",
                    ) { temperature ->
                        Text(
                            "$temperature°",
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                        )
                    }
                    Text(
                        weather.description,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                    Text(
                        stringResource(
                            R.string.dash_high_low,
                            weather.highTemp.roundToInt(),
                            weather.lowTemp.roundToInt(),
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
                AnimatedContent(
                    targetState = weather.glyph,
                    transitionSpec = {
                        if (animationsEnabled) {
                            (fadeIn(tween(340, easing = LinearOutSlowInEasing)) +
                                scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.9f, stiffness = 360f))) togetherWith
                                (fadeOut(tween(220, easing = FastOutLinearInEasing)) +
                                    scaleOut(targetScale = 0.97f, animationSpec = tween(220, easing = FastOutLinearInEasing)))
                        } else EnterTransition.None togetherWith ExitTransition.None
                    },
                    label = "weather-glyph-change",
                ) { glyph ->
                    WeatherGlyphIcon(
                        glyph = glyph,
                        contentDescription = weather.description,
                        modifier = Modifier.size(76.dp),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyWeatherState(onRefresh: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        IconButton(onClick = onRefresh) {
            Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.common_retry))
        }
    }
}

private fun WeatherGlyph.heroColor(): Color = when (this) {
    WeatherGlyph.CLEAR -> Color(0xFF2D7770)
    WeatherGlyph.CLOUDY -> Color(0xFF586D79)
    WeatherGlyph.RAIN -> Color(0xFF315D79)
    WeatherGlyph.DRIZZLE -> Color(0xFF4C7180)
    WeatherGlyph.STORM -> Color(0xFF554B72)
    WeatherGlyph.SNOW -> Color(0xFF557A87)
    WeatherGlyph.MIST -> Color(0xFF66786F)
}
