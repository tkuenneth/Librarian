/*
 * Copyright 2026 Thomas Künneth
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.tkuenneth.librarian.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexWrap
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import coil3.compose.AsyncImage
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.record.StoredRecord
import dev.tkuenneth.librarian.scan.THUMBNAIL_SIDE
import dev.tkuenneth.librarian.screenMargin
import java.io.File

@Composable
fun LibraryRoute(viewModel: LibraryViewModel = hiltViewModel()) {
    val bands by viewModel.bands.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val revealId by viewModel.revealId.collectAsStateWithLifecycle()
    LibraryScreen(
        bands = bands,
        selectedIds = selectedIds,
        revealId = revealId,
        onToggleSelection = viewModel::toggleSelection,
        onRevealed = viewModel::revealed,
    )
}

@Composable
fun LibraryScreen(
    bands: List<BandSection>,
    selectedIds: Set<Long>,
    revealId: Long?,
    onToggleSelection: (Long) -> Unit,
    onRevealed: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        if (bands.isEmpty()) {
            EmptyLibrary()
        } else {
            BandSections(bands, selectedIds, revealId, onToggleSelection, onRevealed)
        }
    }
}

@Composable
private fun EmptyLibrary() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(screenMargin()),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.library_empty),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BandSections(
    bands: List<BandSection>,
    selectedIds: Set<Long>,
    revealId: Long?,
    onToggleSelection: (Long) -> Unit,
    onRevealed: () -> Unit,
) {
    val listState = rememberLazyListState()
    val revealRequester = remember { BringIntoViewRequester() }
    var revealedTileSize by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(revealId, bands) {
        val index = bands.indexOfFirst { section -> section.records.any { it.id == revealId } }
        if (index >= 0) {
            listState.animateScrollToItem(index)
            val bottom = revealedTileSize.height + listState.layoutInfo.afterContentPadding
            revealRequester.bringIntoView(Rect(0f, 0f, revealedTileSize.width.toFloat(), bottom.toFloat()))
            onRevealed()
        }
    }
    val selecting = selectedIds.isNotEmpty()
    val coverSize = coverSize()
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = screenMargin()),
        contentPadding = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical).asPaddingValues(),
        verticalArrangement = Arrangement.spacedBy(BAND_SPACING),
    ) {
        items(
            items = bands,
            key = { it.records.first().record.artistKey },
            contentType = { BAND_CONTENT_TYPE },
        ) { section ->
            Column(verticalArrangement = Arrangement.spacedBy(COVER_SPACING)) {
                BandName(section.band)
                FlexBox(
                    config = {
                        wrap(FlexWrap.Wrap)
                        gap(COVER_SPACING)
                    },
                ) {
                    section.records.forEach { stored ->
                        key(stored.id) {
                            RecordTile(
                                stored = stored,
                                coverSize = coverSize,
                                selected = stored.id in selectedIds,
                                onClick = { if (selecting) onToggleSelection(stored.id) },
                                onLongClick = { onToggleSelection(stored.id) },
                                modifier = if (stored.id == revealId) {
                                    Modifier
                                        .bringIntoViewRequester(revealRequester)
                                        .onSizeChanged { revealedTileSize = it }
                                } else {
                                    Modifier
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun coverSize(): Dp {
    val isAtLeastMedium = currentWindowAdaptiveInfoV2().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val savedSize = with(LocalDensity.current) { THUMBNAIL_SIDE.toDp() }
    return min(if (isAtLeastMedium) MEDIUM_COVER_SIZE else COMPACT_COVER_SIZE, savedSize)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BandName(band: String) {
    Text(
        text = band,
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleLargeEmphasized,
    )
}

@Composable
private fun RecordTile(
    stored: StoredRecord,
    coverSize: Dp,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(coverSize)
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(onLongClick = onLongClick, onClick = onClick)
            .semantics { this.selected = selected },
    ) {
        val ring = if (selected) {
            Modifier
                .border(RING_WIDTH, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
                .border(RING_WIDTH + RING_INNER_LINE_WIDTH, MaterialTheme.colorScheme.onPrimary, MaterialTheme.shapes.medium)
        } else {
            Modifier
        }
        Cover(stored.cover, Modifier.size(coverSize).then(ring))
        Text(
            text = stored.record.album,
            modifier = Modifier.padding(top = LABEL_PADDING),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(stored.record.kind.label),
            modifier = Modifier.padding(bottom = LABEL_PADDING),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun Cover(cover: File?, modifier: Modifier = Modifier) {
    AsyncImage(
        model = cover,
        contentDescription = null,
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .testTag(LIBRARY_COVER_TAG),
        contentScale = ContentScale.Crop,
    )
}

private const val BAND_CONTENT_TYPE = "band"
internal val COMPACT_COVER_SIZE = 150.dp
internal val MEDIUM_COVER_SIZE = 200.dp
private val COVER_SPACING = 16.dp
private val BAND_SPACING = 32.dp
private val LABEL_PADDING = 8.dp
private val RING_WIDTH = 3.dp
private val RING_INNER_LINE_WIDTH = 1.dp
internal const val LIBRARY_COVER_TAG = "libraryCover"
