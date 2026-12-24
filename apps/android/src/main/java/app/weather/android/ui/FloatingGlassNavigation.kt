package app.weather.android.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.weather.android.AppTab
import app.weather.android.R

@Composable
internal fun FloatingGlassNavigation(
    selected: AppTab,
    visible: Boolean,
    animationsEnabled: Boolean,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (animationsEnabled) {
            fadeIn(tween(260, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) +
                slideInVertically(
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 380f),
                    initialOffsetY = { it / 3 },
                )
        } else {
            EnterTransition.None
        },
        exit = if (animationsEnabled) {
            fadeOut(tween(170, easing = androidx.compose.animation.core.FastOutLinearInEasing)) +
                slideOutVertically(
                    animationSpec = tween(190, easing = androidx.compose.animation.core.FastOutLinearInEasing),
                    targetOffsetY = { it / 3 },
                )
        } else {
            ExitTransition.None
        },
    ) {
        Surface(
            modifier = Modifier
                .width(300.dp)
                .height(62.dp)
                .pointerInput(selected) {
                    var distance = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { distance = 0f },
                        onDragCancel = { distance = 0f },
                        onDragEnd = {
                            if (kotlin.math.abs(distance) >= 40.dp.toPx()) {
                                val next = selected.ordinal + if (distance < 0f) 1 else -1
                                AppTab.entries.getOrNull(next)?.let(onSelect)
                            }
                            distance = 0f
                        },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            distance += amount
                        },
                    )
                },
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            tonalElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                val weatherLabel = stringResource(R.string.nav_weather)
                val locationsLabel = stringResource(R.string.nav_locations)
                val settingsLabel = stringResource(R.string.nav_settings)
                GlassNavButton(
                    title = weatherLabel,
                    selected = selected == AppTab.WEATHER,
                    onClick = { onSelect(AppTab.WEATHER) },
                ) {
                    Icon(Icons.Rounded.WbCloudy, contentDescription = weatherLabel)
                }
                GlassNavButton(
                    title = locationsLabel,
                    selected = selected == AppTab.LOCATIONS,
                    onClick = { onSelect(AppTab.LOCATIONS) },
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = locationsLabel)
                }
                GlassNavButton(
                    title = settingsLabel,
                    selected = selected == AppTab.SETTINGS,
                    onClick = { onSelect(AppTab.SETTINGS) },
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = settingsLabel)
                }
            }
        }
    }
}

@Composable
private fun GlassNavButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val animationsEnabled = LocalWeatherAnimations.current
    val containerColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
        else Color.Transparent,
        animationSpec = if (animationsEnabled) spring(dampingRatio = 1f, stiffness = 420f) else snap(),
        label = "navigation-selection-color-$title",
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
    ) {
        androidx.compose.material3.TextButton(
            onClick = onClick,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        ) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                icon()
                AnimatedVisibility(
                    visible = selected,
                    enter = if (animationsEnabled) fadeIn(tween(240)) +
                        expandHorizontally(tween(300), expandFrom = androidx.compose.ui.Alignment.Start)
                    else EnterTransition.None,
                    exit = if (animationsEnabled) fadeOut(tween(140)) +
                        shrinkHorizontally(tween(300), shrinkTowards = androidx.compose.ui.Alignment.Start)
                    else ExitTransition.None,
                ) {
                    Row {
                        Spacer(Modifier.width(7.dp))
                        androidx.compose.material3.Text(title, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
