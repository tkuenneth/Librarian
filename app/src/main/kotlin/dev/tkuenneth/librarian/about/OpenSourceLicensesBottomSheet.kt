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

package dev.tkuenneth.librarian.about

import android.content.Intent
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.core.net.toUri
import com.mikepenz.aboutlibraries.ui.compose.LibraryDefaults
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.m3.libraryColors
import com.mikepenz.aboutlibraries.ui.compose.m3.style.m3VariantColors
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryDetailMode
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.fadingEdge
import dev.tkuenneth.librarian.navigationBarFadingEdgeHeight
import dev.tkuenneth.librarian.screenMargin
import dev.tkuenneth.librarian.startActivityCatching

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenSourceLicensesBottomSheet(onDismissRequest: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = Modifier
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        contentWindowInsets = { WindowInsets(0) },
    ) {
        val libraries by produceLibraries(R.raw.aboutlibraries)
        val listState = rememberLazyListState()
        val bottomEdgeHeight = navigationBarFadingEdgeHeight()
        val context = LocalContext.current
        val safeUriHandler = remember(context) {
            object : UriHandler {
                override fun openUri(uri: String) {
                    context.startActivityCatching(Intent(Intent.ACTION_VIEW, uri.toUri()), R.string.something_went_wrong)
                }
            }
        }
        val sheetContainerColor = BottomSheetDefaults.ContainerColor
        CompositionLocalProvider(LocalUriHandler provides safeUriHandler) {
            LibrariesContainer(
                libraries = libraries,
                modifier = Modifier
                    .padding(horizontal = screenMargin())
                    .fadingEdge(listState, bottomEdgeHeight = bottomEdgeHeight),
                lazyListState = listState,
                detailMode = LibraryDetailMode.Dialog,
                colors = LibraryDefaults.libraryColors(
                    libraryBackgroundColor = Color.Transparent,
                    dialogBackgroundColor = sheetContainerColor,
                ),
                variantColors = LibraryDefaults.m3VariantColors(
                    rowBackground = Color.Transparent,
                    rowExpandedBackground = sheetContainerColor,
                ),
                footer = {
                    item {
                        Spacer(modifier = Modifier.height(bottomEdgeHeight))
                    }
                },
            )
        }
    }
}
