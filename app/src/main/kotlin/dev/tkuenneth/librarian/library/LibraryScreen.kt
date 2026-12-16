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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.animateBounds
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.window.core.layout.WindowSizeClass
import coil3.compose.AsyncImage
import dev.tkuenneth.librarian.DialogButton
import dev.tkuenneth.librarian.LibrarianTopBar
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.about.AboutBottomSheet
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import dev.tkuenneth.librarian.record.StoredRecord
import dev.tkuenneth.librarian.scan.THUMBNAIL_SIDE
import dev.tkuenneth.librarian.screenMargin
import dev.tkuenneth.librarian.translucentSurface
import dev.tkuenneth.librarian.SingleBadge
import java.io.File
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun LibraryRoute(viewModel: LibraryViewModel = hiltViewModel()) {
    val bands by viewModel.bands.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val revealId by viewModel.revealId.collectAsStateWithLifecycle()
    val deleteDialogVisible by viewModel.deleteDialogVisible.collectAsStateWithLifecycle()
    val edit by viewModel.edit.collectAsStateWithLifecycle()
    val shownCover by viewModel.shownCover.collectAsStateWithLifecycle()
    LibraryScreen(
        bands = bands,
        selectedIds = selectedIds,
        revealId = revealId,
        edit = edit,
        deleteDialogVisible = deleteDialogVisible,
        shownCover = shownCover,
        onShowCover = viewModel::showCover,
        onHideCover = viewModel::hideCover,
        onToggleSelection = viewModel::toggleSelection,
        onSelect = viewModel::select,
        onClearSelection = viewModel::clearSelection,
        onEdit = viewModel::showEditDialog,
        onSaveEdit = viewModel::saveEdit,
        onDismissEdit = viewModel::dismissEditDialog,
        onDelete = viewModel::showDeleteDialog,
        onConfirmDelete = viewModel::deleteSelected,
        onDismissDelete = viewModel::dismissDeleteDialog,
        onRevealed = viewModel::revealed,
    )
}

@Composable
fun LibraryScreen(
    bands: List<BandSection>?,
    selectedIds: Set<Long>,
    revealId: Long?,
    edit: RecordEdit?,
    deleteDialogVisible: Boolean,
    shownCover: StoredRecord?,
    onShowCover: (StoredRecord) -> Unit,
    onHideCover: () -> Unit,
    onToggleSelection: (Long) -> Unit,
    onSelect: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onEdit: () -> Unit,
    onSaveEdit: (RecognizedRecord) -> Unit,
    onDismissEdit: () -> Unit,
    onDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onRevealed: () -> Unit,
) {
    var showAbout by rememberSaveable { mutableStateOf(false) }
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = selectedIds.isNotEmpty(),
        onBackCompleted = onClearSelection,
    )
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            LibrarianTopBar(selectedIds.size, onEdit, onDelete, onClearSelection, onShowAbout = { showAbout = true })
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        if (bands != null) {
            val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
            AnimatedContent(
                targetState = bands,
                transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
                label = "library",
                contentKey = { it.isEmpty() },
            ) { shown ->
                if (shown.isEmpty()) {
                    EmptyLibrary(innerPadding)
                } else {
                    BandSections(shown, selectedIds, revealId, onShowCover, onToggleSelection, onSelect, onRevealed, innerPadding)
                }
            }
        }
    }
    CoverDialog(shownCover, onHideCover)
    edit?.let { EditRecordDialog(it, onSaveEdit, onDismissEdit) }
    if (deleteDialogVisible) {
        DeleteDialog(selectedIds.size, onConfirmDelete, onDismissDelete)
    }
    if (showAbout) {
        AboutBottomSheet(onDismissRequest = { showAbout = false })
    }
}

@Composable
private fun DeleteDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(pluralStringResource(R.plurals.delete_records_title, count, count)) },
        text = { Text(stringResource(R.string.delete_records_message)) },
        confirmButton = { DialogButton(stringResource(R.string.delete), onConfirm) },
        dismissButton = { DialogButton(stringResource(R.string.cancel), onDismiss) },
    )
}

@Composable
private fun EmptyLibrary(innerPadding: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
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
    onShowCover: (StoredRecord) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onSelect: (Long) -> Unit,
    onRevealed: () -> Unit,
    contentPadding: PaddingValues,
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
    val preferredCoverSize = preferredCoverSize()
    val motionScheme = MaterialTheme.motionScheme
    val coverMotion = remember(motionScheme) { BoundsTransform { _, _ -> motionScheme.defaultSpatialSpec() } }
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = screenMargin()),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(BAND_SPACING),
    ) {
        items(
            items = bands,
            key = { it.records.first().record.artistKey },
            contentType = { BAND_CONTENT_TYPE },
        ) { section ->
            Column(
                modifier = Modifier.animateItem(
                    fadeInSpec = motionScheme.defaultEffectsSpec(),
                    placementSpec = motionScheme.defaultSpatialSpec(),
                    fadeOutSpec = motionScheme.defaultEffectsSpec(),
                ),
                verticalArrangement = Arrangement.spacedBy(COVER_SPACING),
            ) {
                BandName(section.band)
                LookaheadScope {
                    Grid(
                        config = {
                            coverSizesInARow(constraints.maxWidth, preferredCoverSize).forEach { column(it.toDp()) }
                            gap(COVER_SPACING)
                        },
                    ) {
                        section.records.forEach { stored ->
                            key(stored.id) {
                                val moving = Modifier.animateBounds(this@LookaheadScope, boundsTransform = coverMotion)
                                RecordTile(
                                    stored = stored,
                                    selected = stored.id in selectedIds,
                                    onClick = { if (selecting) onToggleSelection(stored.id) else onShowCover(stored) },
                                    onLongClick = { onSelect(stored.id) },
                                    modifier = if (stored.id == revealId) {
                                        moving
                                            .bringIntoViewRequester(revealRequester)
                                            .onSizeChanged { revealedTileSize = it }
                                    } else {
                                        moving
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun preferredCoverSize(): Dp {
    val isAtLeastMedium = currentWindowAdaptiveInfoV2().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    return if (isAtLeastMedium) MEDIUM_COVER_SIZE else COMPACT_COVER_SIZE
}

internal fun Density.coverSizesInARow(available: Int, preferred: Dp): List<Int> {
    val gap = COVER_SPACING.roundToPx()
    val fittingCovers = (available + gap) / (preferred.roundToPx() + gap)
    val fewestCovers = ceil((available + gap) / (THUMBNAIL_SIDE + gap).toFloat()).toInt()
    return with(GridCells.Fixed(max(fittingCovers, fewestCovers))) { calculateCrossAxisCellSizes(available, gap) }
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
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ringAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "selection ring",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(onLongClick = onLongClick, onClick = onClick)
            .semantics { this.selected = selected },
    ) {
        Cover(stored.cover, Modifier.matchParentSize())
        Text(
            text = stored.record.album,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.translucentSurface)
                .padding(horizontal = TITLE_HORIZONTAL_PADDING, vertical = TITLE_VERTICAL_PADDING),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (stored.record.kind == RecordKind.Single) SingleBadge()
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = ringAlpha }
                .border(RING_WIDTH, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
                .border(RING_WIDTH + RING_INNER_LINE_WIDTH, MaterialTheme.colorScheme.onPrimary, MaterialTheme.shapes.medium),
        )
    }
}

@Composable
internal fun Cover(cover: File?, modifier: Modifier = Modifier, contentDescription: String? = null) {
    AsyncImage(
        model = cover,
        contentDescription = contentDescription,
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .testTag(LIBRARY_COVER_TAG),
        contentScale = ContentScale.Crop,
    )
}

private const val BAND_CONTENT_TYPE = "band"
internal val COMPACT_COVER_SIZE = 150.dp
internal val MEDIUM_COVER_SIZE = 200.dp
internal val COVER_SPACING = 16.dp
private val BAND_SPACING = 32.dp
internal val TITLE_HORIZONTAL_PADDING = 12.dp
internal val TITLE_VERTICAL_PADDING = 8.dp
private val RING_WIDTH = 3.dp
private val RING_INNER_LINE_WIDTH = 1.dp
internal const val LIBRARY_COVER_TAG = "libraryCover"
