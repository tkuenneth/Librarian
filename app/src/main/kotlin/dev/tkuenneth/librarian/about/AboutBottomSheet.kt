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
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import dev.tkuenneth.librarian.DEFAULT_FADING_EDGE_HEIGHT
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.fadingEdge
import dev.tkuenneth.librarian.navigationBarFadingEdgeHeight
import dev.tkuenneth.librarian.screenMargin
import dev.tkuenneth.librarian.startActivityCatching

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutBottomSheet(onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    val packageInfo = remember(context) { context.packageManager.getPackageInfo(context.packageName, 0) }
    val appIcon = remember(context) {
        context.packageManager.getApplicationIcon(context.applicationInfo).toBitmap().asImageBitmap()
    }
    var showOpenSourceLicenses by rememberSaveable { mutableStateOf(false) }
    val sourceCodeUrl = stringResource(R.string.source_code_url)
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
        AboutContent(
            appIcon = appIcon,
            version = stringResource(
                R.string.version_format,
                packageInfo.versionName.orEmpty(),
                PackageInfoCompat.getLongVersionCode(packageInfo),
            ),
            onShowOpenSourceLicenses = { showOpenSourceLicenses = true },
            onShowSourceCode = {
                context.startActivityCatching(
                    Intent(Intent.ACTION_VIEW, sourceCodeUrl.toUri()),
                    R.string.something_went_wrong,
                )
            },
        )
    }
    if (showOpenSourceLicenses) {
        OpenSourceLicensesBottomSheet(onDismissRequest = { showOpenSourceLicenses = false })
    }
}

@Composable
internal fun AboutContent(
    appIcon: ImageBitmap,
    version: String,
    onShowOpenSourceLicenses: () -> Unit,
    onShowSourceCode: () -> Unit,
    scrollState: ScrollState = rememberScrollState(),
) {
    val bottomEdgeHeight = navigationBarFadingEdgeHeight()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = screenMargin())
            .fadingEdge(scrollState, bottomEdgeHeight = bottomEdgeHeight)
            .verticalScroll(scrollState)
            .padding(top = DEFAULT_FADING_EDGE_HEIGHT, bottom = bottomEdgeHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(
            bitmap = appIcon,
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.size(72.dp),
        )
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = version,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.copyright),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.license_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.third_party_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        FilledTonalButton(
            onClick = onShowOpenSourceLicenses,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Text(text = stringResource(R.string.open_source_licenses))
        }
        TextButton(
            onClick = onShowSourceCode,
            shapes = ButtonDefaults.shapes(),
        ) {
            Text(text = stringResource(R.string.source_code))
        }
    }
}
