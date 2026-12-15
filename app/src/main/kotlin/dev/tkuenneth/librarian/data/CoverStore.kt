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

package dev.tkuenneth.librarian.data

import android.content.Context
import android.graphics.Bitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tkuenneth.librarian.di.IoDispatcher
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class CoverStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    private val folder get() = File(context.filesDir, COVER_FOLDER)

    fun file(name: String): File = File(folder, name)

    suspend fun save(cover: Bitmap): String = withContext(ioDispatcher) {
        folder.mkdirs()
        val name = UUID.randomUUID().toString() + COVER_EXTENSION
        file(name).outputStream().use { cover.compress(Bitmap.CompressFormat.JPEG, COVER_QUALITY, it) }
        name
    }

    suspend fun delete(name: String) {
        withContext(ioDispatcher) { file(name).delete() }
    }

    private companion object {
        const val COVER_EXTENSION = ".jpg"
        const val COVER_QUALITY = 90
    }
}

internal const val COVER_FOLDER = "covers"
