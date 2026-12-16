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

package dev.tkuenneth.librarian

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibrarianTopBar(
    selectedCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClearSelection: () -> Unit,
    onShowAbout: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val fade = motionScheme.fastEffectsSpec<Float>()
    val resize = motionScheme.fastSpatialSpec<IntSize>()
    val enter = fadeIn(fade) + expandHorizontally(resize)
    val exit = fadeOut(fade) + shrinkHorizontally(resize)
    TopAppBar(
        title = {
            AnimatedContent(
                targetState = selectedCount,
                transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) using SizeTransform { _, _ -> resize } },
                label = "selected count",
            ) { count ->
                if (count > 0) {
                    Text(pluralStringResource(R.plurals.selected_count, count, count))
                }
            }
        },
        navigationIcon = {
            CapturedAnimatedVisibility(visible = selectedCount > 0, enter = enter, exit = exit) {
                IconAction(R.drawable.ic_close, R.string.clear_selection, onClearSelection)
            }
        },
        actions = {
            CapturedAnimatedVisibility(visible = selectedCount == 1, enter = enter, exit = exit) {
                IconAction(R.drawable.ic_edit, R.string.edit, onEdit)
            }
            CapturedAnimatedVisibility(visible = selectedCount > 0, enter = enter, exit = exit) {
                IconAction(R.drawable.ic_delete, R.string.delete, onDelete)
            }
            CapturedAnimatedVisibility(visible = selectedCount == 0, enter = enter, exit = exit) {
                IconAction(R.drawable.ic_info, R.string.about, onShowAbout)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = TOP_BAR_ALPHA),
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IconAction(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(stringResource(label)) } },
        state = rememberTooltipState(),
    ) {
        IconButton(onClick = onClick, shapes = IconButtonDefaults.shapes()) {
            Icon(painter = painterResource(icon), contentDescription = stringResource(label))
        }
    }
}

private const val TOP_BAR_ALPHA = 0.8f
