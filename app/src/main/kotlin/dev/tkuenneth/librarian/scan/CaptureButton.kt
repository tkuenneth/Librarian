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

package dev.tkuenneth.librarian.scan

import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.window.core.layout.WindowSizeClass
import dev.tkuenneth.librarian.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureButton(visible: Boolean, onCapture: () -> Unit) {
    val label = stringResource(R.string.recognize_record)
    val large = currentWindowAdaptiveInfoV2().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
    val modifier = Modifier.animateFloatingActionButton(visible, Alignment.BottomEnd)
    val haptics = LocalHapticFeedback.current
    val onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        onCapture()
    }
    val icon: @Composable () -> Unit = {
        Icon(
            painter = painterResource(R.drawable.ic_photo_camera_filled),
            contentDescription = label,
            modifier = Modifier.size(
                if (large) FloatingActionButtonDefaults.LargeIconSize else FloatingActionButtonDefaults.MediumIconSize
            ),
        )
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        if (large) {
            LargeFloatingActionButton(onClick = onClick, modifier = modifier, content = icon)
        } else {
            MediumFloatingActionButton(onClick = onClick, modifier = modifier, content = icon)
        }
    }
}
