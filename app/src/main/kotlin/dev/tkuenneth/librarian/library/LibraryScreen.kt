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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.record.StoredRecord
import dev.tkuenneth.librarian.screenMargin

@Composable
fun LibraryRoute(viewModel: LibraryViewModel = hiltViewModel()) {
    val records by viewModel.records.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val revealId by viewModel.revealId.collectAsStateWithLifecycle()
    LibraryScreen(
        records = records,
        selectedIds = selectedIds,
        revealId = revealId,
        onToggleSelection = viewModel::toggleSelection,
        onRevealed = viewModel::revealed,
    )
}

@Composable
fun LibraryScreen(
    records: List<StoredRecord>,
    selectedIds: Set<Long>,
    revealId: Long?,
    onToggleSelection: (Long) -> Unit,
    onRevealed: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        val margin = screenMargin()
        if (records.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(margin),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.library_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            val listState = rememberLazyListState()
            LaunchedEffect(revealId, records) {
                val index = records.indexOfFirst { it.id == revealId }
                if (index >= 0) {
                    listState.animateScrollToItem(index)
                    onRevealed()
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = margin),
                contentPadding = WindowInsets.safeDrawing.asPaddingValues(),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                itemsIndexed(
                    items = records,
                    key = { _, stored -> stored.id },
                    contentType = { _, _ -> RECORD_CONTENT_TYPE },
                ) { index, stored ->
                    SegmentedListItem(
                        selected = stored.id in selectedIds,
                        onClick = { if (selectedIds.isNotEmpty()) onToggleSelection(stored.id) },
                        onLongClick = { onToggleSelection(stored.id) },
                        shapes = ListItemDefaults.segmentedShapes(index, records.size),
                        leadingContent = stored.cover?.let { cover ->
                            {
                                AsyncImage(
                                    model = cover,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(COVER_SIZE)
                                        .testTag(LIBRARY_COVER_TAG)
                                        .clip(MaterialTheme.shapes.small),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                        },
                        supportingContent = { Text(stored.record.artist) },
                        trailingContent = { Text(stringResource(stored.record.kind.label)) },
                    ) {
                        Text(stored.record.album)
                    }
                }
            }
        }
    }
}

private const val RECORD_CONTENT_TYPE = "record"
private val COVER_SIZE = 56.dp
internal const val LIBRARY_COVER_TAG = "libraryCover"
