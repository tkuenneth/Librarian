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

import androidx.compose.ui.tooling.preview.Preview

internal const val COMPACT_WIDTH = 400
internal const val MEDIUM_WIDTH = 610
internal const val EXPANDED_WIDTH = 900
internal const val COMPACT_HEIGHT = 400
internal const val MEDIUM_HEIGHT = 500
internal const val EXPANDED_HEIGHT = 1000
internal const val LARGE_FONT = 1.5f

@Preview(widthDp = COMPACT_WIDTH, heightDp = MEDIUM_HEIGHT)
@Preview(widthDp = MEDIUM_WIDTH, heightDp = MEDIUM_HEIGHT)
@Preview(widthDp = EXPANDED_WIDTH, heightDp = MEDIUM_HEIGHT)
@Preview(widthDp = COMPACT_WIDTH, heightDp = EXPANDED_HEIGHT)
@Preview(widthDp = MEDIUM_WIDTH, heightDp = EXPANDED_HEIGHT)
@Preview(widthDp = EXPANDED_WIDTH, heightDp = EXPANDED_HEIGHT)
internal annotation class TallWindows

@Preview(widthDp = COMPACT_WIDTH, heightDp = COMPACT_HEIGHT)
@Preview(widthDp = MEDIUM_WIDTH, heightDp = COMPACT_HEIGHT)
@Preview(widthDp = EXPANDED_WIDTH, heightDp = COMPACT_HEIGHT)
internal annotation class LowWindows

@Preview(widthDp = COMPACT_WIDTH, heightDp = MEDIUM_HEIGHT)
internal annotation class Phone
