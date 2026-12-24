package app.weather.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.weather.android.R
import app.weather.android.model.DashboardCardId

/**
 * Tile card selector and reorder dialog inspired by FlClash's customizable dashboard cards,
 * styled to match the existing Breeze/Plasma card geometry.
 */
@Composable
internal fun DashboardCardEditorDialog(
    initialCards: List<DashboardCardId>,
    onDismiss: () -> Unit,
    onApply: (List<DashboardCardId>) -> Unit,
) {
    var ordered by remember(initialCards) {
        mutableStateOf(
            initialCards.distinct() + DashboardCardId.DEFAULT_ORDER.filterNot { it in initialCards },
        )
    }
    var enabled by remember(initialCards) {
        mutableStateOf(initialCards.toSet())
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.editor_title), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(R.string.editor_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            ordered = DashboardCardId.DEFAULT_ORDER
                            enabled = DashboardCardId.DEFAULT_ORDER.toSet()
                        },
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = stringResource(R.string.editor_reset))
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(ordered, key = { _, id -> id.name }) { index, cardId ->
                        val isEnabled = cardId in enabled
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isEnabled) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    enabled = if (isEnabled) {
                                        if (enabled.size > 1) enabled - cardId else enabled
                                    } else {
                                        enabled + cardId
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (isEnabled) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.RadioButtonUnchecked
                                    },
                                    contentDescription = stringResource(
                                        if (isEnabled) R.string.editor_enabled else R.string.editor_disabled,
                                    ),
                                    tint = if (isEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cardId.localizedTitle(), style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        cardId.localizedSubtitle(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            ordered = ordered.toMutableList().apply {
                                                val item = removeAt(index)
                                                add(index - 1, item)
                                            }
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowUpward,
                                        contentDescription = stringResource(R.string.editor_move_up),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (index < ordered.lastIndex) {
                                            ordered = ordered.toMutableList().apply {
                                                val item = removeAt(index)
                                                add(index + 1, item)
                                            }
                                        }
                                    },
                                    enabled = index < ordered.lastIndex,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowDownward,
                                        contentDescription = stringResource(R.string.editor_move_down),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.common_cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onApply(ordered.filter { it in enabled })
                            onDismiss()
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(stringResource(R.string.common_apply))
                    }
                }
            }
        }
    }
}
