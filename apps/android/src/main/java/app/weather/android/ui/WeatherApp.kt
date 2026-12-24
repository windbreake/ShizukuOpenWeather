package app.weather.android.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.weather.android.AppTab
import app.weather.android.WeatherViewModel
import app.weather.android.ui.theme.ShizukuWeatherTheme
import androidx.compose.runtime.CompositionLocalProvider
import coil.compose.AsyncImage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SettingsRoute {
    SETTINGS,
    ABOUT,
    LICENSE,
}

@Composable
fun ShizukuWeatherApp(viewModel: WeatherViewModel = viewModel()) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    ShizukuWeatherTheme(themeMode = state.settings.appearance.themeMode) {
        CompositionLocalProvider(
            LocalWeatherAnimations provides state.settings.appearance.animationsEnabled,
            LocalWeatherFrostEnabled provides state.settings.appearance.frostEnabled,
        ) {
            val context = LocalContext.current
            val locationPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions(),
            ) { permissions ->
                if (permissions.values.any { it }) viewModel.useCurrentLocation()
                else viewModel.locationPermissionDenied()
            }
            val backgroundPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.PickVisualMedia(),
            ) { uri ->
                uri ?: return@rememberLauncherForActivityResult
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                viewModel.importBackground(uri)
            }
            val useCurrentLocation: () -> Unit = {
                val fineGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
                val coarseGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
                if (fineGranted || coarseGranted) {
                    viewModel.useCurrentLocation()
                } else {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                }
            }
            val snackbar = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            var navigationVisible by remember { mutableStateOf(true) }
            var settingsRoute by remember { mutableStateOf(SettingsRoute.SETTINGS) }
            var revealJob by remember { mutableStateOf<Job?>(null) }
            val onScrollStateChange: (Boolean) -> Unit = { scrolling ->
                revealJob?.cancel()
                if (scrolling) {
                    navigationVisible = false
                } else {
                    revealJob = scope.launch {
                        delay(650)
                        navigationVisible = true
                    }
                }
            }

            LaunchedEffect(state.errorMessage) {
                state.errorMessage?.let {
                    snackbar.showSnackbar(it)
                    viewModel.dismissError()
                }
            }

            val localizedContext = rememberLocalizedContext(state.settings.appearance.language)
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
            ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f),
                snackbarHost = { SnackbarHost(snackbar) },
            ) { contentPadding ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val backgroundUri = state.settings.appearance.backgroundImageUri
                    if (backgroundUri.isNotBlank()) {
                        val overlayAlpha = if (state.settings.appearance.adaptiveText) 0.18f else 0.08f
                        AsyncImage(
                            model = backgroundUri,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            alpha = state.settings.appearance.backgroundOpacity,
                        )
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    MaterialTheme.colorScheme.background.copy(alpha = overlayAlpha),
                                ),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentPadding),
                    ) {
                    androidx.compose.animation.AnimatedContent(
                        targetState = state.tab,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .widthIn(max = 840.dp)
                            .fillMaxWidth(),
                        transitionSpec = {
                            if (state.settings.appearance.animationsEnabled) {
                                val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                                (
                                    slideInHorizontally(
                                        animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f),
                                    ) { width -> direction * width / 12 } +
                                        fadeIn(tween(300, easing = LinearOutSlowInEasing))
                                    ) togetherWith (
                                    slideOutHorizontally(
                                        animationSpec = tween(220, easing = FastOutLinearInEasing),
                                    ) { width -> -direction * width / 20 } +
                                        fadeOut(tween(180, easing = FastOutLinearInEasing))
                                    )
                            } else {
                                androidx.compose.animation.EnterTransition.None togetherWith
                                    androidx.compose.animation.ExitTransition.None
                            }
                        },
                        label = "main-tab-transition",
                    ) { tab ->
                        when (tab) {
                            AppTab.WEATHER -> WeatherDashboard(
                                state = state,
                                onRefresh = viewModel::refresh,
                                onOpenLocations = { viewModel.navigate(AppTab.LOCATIONS) },
                                onOpenSettings = { viewModel.navigate(AppTab.SETTINGS) },
                                onScrollStateChange = onScrollStateChange,
                                onUpdateDashboardCards = viewModel::updateDashboardCards,
                            )
                            AppTab.LOCATIONS -> LocationsScreen(
                                state = state,
                                onQueryChange = viewModel::updateSearchQuery,
                                onSelect = viewModel::selectLocation,
                                onAdd = viewModel::addLocation,
                                onRemove = viewModel::removeLocation,
                                onBack = { viewModel.navigate(AppTab.WEATHER) },
                                onUseCurrentLocation = useCurrentLocation,
                                onScrollStateChange = onScrollStateChange,
                            )
                            AppTab.SETTINGS -> androidx.compose.animation.AnimatedContent(
                                targetState = settingsRoute,
                                transitionSpec = {
                                    if (state.settings.appearance.animationsEnabled) {
                                        val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                                        (
                                            slideInHorizontally(
                                                animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f),
                                            ) { width -> direction * width / 10 } +
                                                fadeIn(tween(260, easing = LinearOutSlowInEasing))
                                            ) togetherWith (
                                            slideOutHorizontally(
                                                animationSpec = tween(200, easing = FastOutLinearInEasing),
                                            ) { width -> -direction * width / 16 } +
                                                fadeOut(tween(160, easing = FastOutLinearInEasing))
                                            )
                                    } else {
                                        androidx.compose.animation.EnterTransition.None togetherWith
                                            androidx.compose.animation.ExitTransition.None
                                    }
                                },
                                label = "settings-subpage-transition",
                            ) { route ->
                                when (route) {
                                    SettingsRoute.SETTINGS -> SettingsScreen(
                                        settings = state.settings,
                                        onSettingsChange = viewModel::updateSettings,
                                        onSave = viewModel::saveSettings,
                                        onBack = { viewModel.navigate(AppTab.WEATHER) },
                                        onPickBackground = {
                                            backgroundPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        },
                                        onOpenAbout = { settingsRoute = SettingsRoute.ABOUT },
                                        onScrollStateChange = onScrollStateChange,
                                    )
                                    SettingsRoute.ABOUT -> AboutScreen(
                                        onBack = { settingsRoute = SettingsRoute.SETTINGS },
                                        onOpenLicense = { settingsRoute = SettingsRoute.LICENSE },
                                        onScrollStateChange = onScrollStateChange,
                                    )
                                    SettingsRoute.LICENSE -> LicenseScreen(
                                        onBack = { settingsRoute = SettingsRoute.ABOUT },
                                        onScrollStateChange = onScrollStateChange,
                                    )
                                }
                            }
                        }
                    }
                    FloatingGlassNavigation(
                        selected = state.tab,
                        visible = navigationVisible,
                        animationsEnabled = state.settings.appearance.animationsEnabled,
                        onSelect = { tab ->
                            if (tab != AppTab.SETTINGS) settingsRoute = SettingsRoute.SETTINGS
                            viewModel::navigate.invoke(tab)
                        },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                    )
                    }
                }
            }
            }
        }
    }
}
