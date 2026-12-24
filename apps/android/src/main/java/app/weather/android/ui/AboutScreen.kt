package app.weather.android.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.weather.android.BuildConfig
import app.weather.android.R
import app.weather.android.data.AUTHOR_BLOG_URL
import app.weather.android.data.GITHUB_ISSUES_URL
import app.weather.android.data.GITHUB_REPO_URL
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
internal fun AboutScreen(
    onBack: () -> Unit,
    onOpenLicense: () -> Unit,
    onScrollStateChange: (Boolean) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { onScrollStateChange(it) }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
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
                    stringResource(R.string.about_title),
                    style = MaterialTheme.typography.headlineLarge,
                )
            }
        }

        item {
            WeatherCard(opacity = 1f) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp, horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_icon_source),
                        contentDescription = stringResource(id = R.string.app_name),
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                    Text(
                        stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            WeatherCard(opacity = 1f) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AboutRow(
                        icon = Icons.Rounded.Person,
                        title = stringResource(R.string.about_author),
                        subtitle = "NekoSunami",
                        onClick = { uriHandler.openUri(AUTHOR_BLOG_URL) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp))
                    AboutRow(
                        icon = Icons.Rounded.Code,
                        title = stringResource(R.string.about_repo),
                        subtitle = "github.com/windbreake/ShizukuOpenWeather",
                        onClick = { uriHandler.openUri(GITHUB_REPO_URL) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp))
                    AboutRow(
                        icon = Icons.Rounded.Description,
                        title = stringResource(R.string.about_license),
                        subtitle = stringResource(R.string.about_license_sub),
                        isExternal = false,
                        onClick = onOpenLicense,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp))
                    AboutRow(
                        icon = Icons.Rounded.BugReport,
                        title = stringResource(R.string.about_issues),
                        subtitle = stringResource(R.string.about_issues_sub),
                        onClick = { uriHandler.openUri(GITHUB_ISSUES_URL) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isExternal: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onClick != null) {
            Icon(
                imageVector = if (isExternal) {
                    Icons.AutoMirrored.Rounded.OpenInNew
                } else {
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight
                },
                contentDescription = if (isExternal) stringResource(R.string.common_open_link) else null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(if (isExternal) 18.dp else 22.dp),
            )
        }
    }
}
