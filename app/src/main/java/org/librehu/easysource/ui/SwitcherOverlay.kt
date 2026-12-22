@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package org.librehu.easysource.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Input
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.flow.first
import org.librehu.easysource.R
import org.librehu.easysource.data.Source
import org.librehu.easysource.data.SourceType

/**
 * Big tiles in a row, the selected one in the accent colour, and the time left ([remaining] of [total] seconds)
 * before it starts. A touch outside the panel closes it.
 */
@Composable
fun SwitcherOverlay(
    sources: List<Source>,
    selected: Int,
    remaining: Int,
    total: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) = OverlayTheme(CarColors.palette.dark, CarColors.palette.accent) {
    val list = rememberLazyListState()
    val tile = with(LocalDensity.current) { TILE.roundToPx() }
    // The chosen source in the middle, its neighbours on both sides.
    LaunchedEffect(selected) {
        val row = snapshotFlow { list.layoutInfo }.first { it.viewportSize.width > 0 }
        list.animateScrollToItem(selected, row.beforeContentPadding - (row.viewportSize.width - tile) / 2)
    }
    val left by animateFloatAsState(remaining / total.coerceAtLeast(1).toFloat(), WavyProgressIndicatorDefaults.ProgressAnimationSpec, label = "time left")
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Beside the panel, not around it: a touch on the panel itself does not close it.
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f))
                .clickable(interactionSource = null, indication = null, onClick = onDismiss),
        )
        Surface(
            modifier = Modifier.padding(16.dp),
            shape = MaterialTheme.shapes.extraLargeIncreased,
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 6.dp,
        ) {
            Column(
                Modifier.padding(vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.switcher_title), style = MaterialTheme.typography.headlineSmallEmphasized)
                LazyRow(
                    modifier = Modifier.selectableGroup(),
                    state = list,
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    itemsIndexed(sources, key = { _, s -> s.key }) { i, s -> Tile(s, i == selected) { onSelect(i) } }
                }
                LinearWavyProgressIndicator(progress = { left }, modifier = Modifier.width(320.dp).padding(horizontal = 24.dp))
                Text(
                    stringResource(R.string.switcher_hint, remaining),
                    modifier = Modifier.padding(horizontal = 24.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private val TILE = 176.dp

@Composable
private fun Tile(
    source: Source,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val icon =
        remember(source.key) {
            if (source.type == SourceType.APP) {
                runCatching {
                    context.packageManager
                        .getApplicationIcon(source.packageName)
                        .toBitmap(160, 160)
                        .asImageBitmap()
                }.getOrNull()
            } else {
                null
            }
        }
    val c = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.width(TILE),
        shape = if (selected) MaterialTheme.shapes.extraLargeIncreased else MaterialTheme.shapes.large,
        color = if (selected) c.primary else c.surfaceContainerHighest,
    ) {
        Column(
            Modifier.padding(vertical = 20.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) {
                Image(icon, null, Modifier.size(80.dp))
            } else {
                Surface(
                    Modifier.size(80.dp),
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                    color = if (selected) c.primaryContainer else c.secondaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (source.type == SourceType.AUX) Icons.AutoMirrored.Filled.Input else Icons.Default.MusicNote,
                            null,
                            Modifier.size(40.dp),
                        )
                    }
                }
            }
            Text(
                source.label,
                style = if (selected) MaterialTheme.typography.labelLargeEmphasized else MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 22.sp),
            )
        }
    }
}
