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

package dev.tkuenneth.librarian.profile

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import androidx.core.graphics.createBitmap
import dagger.hilt.android.AndroidEntryPoint
import dev.tkuenneth.librarian.data.RecordRepository
import dev.tkuenneth.librarian.di.IoDispatcher
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import dev.tkuenneth.librarian.scan.THUMBNAIL_SIDE
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ProfileRecordsReceiver : BroadcastReceiver() {

    @Inject
    lateinit var records: RecordRepository

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        CoroutineScope(ioDispatcher).launch {
            try {
                addRecords()
                result.resultCode = Activity.RESULT_OK
            } finally {
                result.finish()
            }
        }
    }

    private suspend fun addRecords() {
        for (band in 1..BANDS) {
            for (album in 1..ALBUMS) {
                val kind = if (album == ALBUMS) RecordKind.Single else RecordKind.Lp
                val record = RecognizedRecord("Profile Band $band", "Profile Album $band.$album", kind)
                if (!records.contains(record)) {
                    val hue = FULL_CIRCLE * (band * ALBUMS + album) / ((BANDS + 1) * ALBUMS)
                    val cover = createBitmap(THUMBNAIL_SIDE, THUMBNAIL_SIDE)
                    cover.eraseColor(Color.HSVToColor(floatArrayOf(hue, SATURATION, BRIGHTNESS)))
                    records.save(record, cover)
                }
            }
        }
    }

    private companion object {
        const val BANDS = 6
        const val ALBUMS = 4
        const val FULL_CIRCLE = 360f
        const val SATURATION = 0.6f
        const val BRIGHTNESS = 0.8f
    }
}
