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

package dev.tkuenneth.librarian.backup

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.os.ParcelFileDescriptor
import dev.tkuenneth.librarian.data.COVER_FOLDER
import java.io.File

class LibrarianBackupAgent : BackupAgent() {

    override fun onFullBackup(data: FullBackupDataOutput) {
        val neverBackedUp = setOf(cacheDir, codeCacheDir, noBackupFilesDir)
        val files = dataDir.walk().onEnter { it !in neverBackedUp }.filter(File::isFile).toList()
        filesWithin(data.quota, files, File(filesDir, COVER_FOLDER)).forEach { fullBackupFile(it, data) }
    }

    override fun onBackup(oldState: ParcelFileDescriptor?, data: BackupDataOutput?, newState: ParcelFileDescriptor?) = Unit

    override fun onRestore(data: BackupDataInput?, appVersionCode: Int, newState: ParcelFileDescriptor?) = Unit
}

internal fun filesWithin(quota: Long, files: List<File>, coverFolder: File): List<File> {
    val (covers, others) = files.partition { it.parentFile == coverFolder }
    var remaining = quota - others.sumOf(::backupSize)
    return others + covers.sortedByDescending(File::lastModified).takeWhile { cover ->
        remaining -= backupSize(cover)
        remaining >= 0
    }
}

private fun backupSize(file: File) = file.length() + ARCHIVE_OVERHEAD

internal const val ARCHIVE_OVERHEAD = 4_096L
