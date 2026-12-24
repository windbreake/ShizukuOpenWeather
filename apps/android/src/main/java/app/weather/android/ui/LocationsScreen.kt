package app.weather.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.weather.android.R
import app.weather.android.WeatherUiState
import app.weather.android.model.LocationResult
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
internal fun LocationsScreen(
    state: WeatherUiState,
    onQueryChange: (String) -> Unit,
    onSelect: (LocationResult) -> Unit,
    onAdd: (LocationResult) -> Unit,
    onRemove: (LocationResult) -> Unit,
    onBack: () -> Unit,
    onUseCurrentLocation: () -> Unit,
    onScrollStateChange: (Boolean) -> Unit,
) {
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
                    stringResource(R.string.locations_title),
                    style = MaterialTheme.typography.headlineLarge,
                )
            }
            Text(
                stringResource(R.string.locations_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            FilledTonalButton(
                onClick = onUseCurrentLocation,
                enabled = !state.locating,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            ) {
                if (state.locating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null)
                }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (state.locating) R.string.locations_locating else R.string.locations_use_current))
            }
            OutlinedTextField(
                value = state.locationQuery,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.locations_search_label)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(12.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
            )
        }

        if (state.locationQuery.trim().length >= 2) {
            item {
                Text(
                    stringResource(R.string.locations_search_results),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (!state.searchLoading && state.searchResults.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.locations_no_results),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.searchResults, key = { it.key }) { location ->
                LocationRow(
                    location = location,
                    selected = false,
                    action = {
                        IconButton(onClick = { onAdd(location) }) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.locations_add))
                        }
                    },
                    onClick = { onAdd(location) },
                )
            }
        } else {
            item {
                Text(
                    stringResource(R.string.locations_saved),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(state.savedLocations, key = { it.key }) { location ->
                LocationRow(
                    location = location,
                    selected = state.selectedLocation.key == location.key,
                    action = {
                        IconButton(onClick = { onRemove(location) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.locations_remove))
                        }
                    },
                    onClick = { onSelect(location) },
                )
            }
        }
    }
}

@Composable
private fun LocationRow(
    location: LocationResult,
    selected: Boolean,
    action: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
            ) {
                Text(location.label, style = MaterialTheme.typography.titleMedium)
                Text(
                    location.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            action()
        }
    }
}
