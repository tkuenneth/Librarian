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

package dev.tkuenneth.librarian.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.tkuenneth.librarian.data.LibrarianDatabase
import dev.tkuenneth.librarian.data.RecordRepository
import dev.tkuenneth.librarian.data.RoomRecordRepository
import dev.tkuenneth.librarian.scan.DownloadManagerModelStore
import dev.tkuenneth.librarian.scan.ModelStore
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): LibrarianDatabase =
        Room.databaseBuilder<LibrarianDatabase>(context, DATABASE_NAME).setDriver(AndroidSQLiteDriver()).build()

    @Provides
    @Singleton
    fun recordRepository(database: LibrarianDatabase): RecordRepository = RoomRecordRepository(database.recordDao())

    @Provides
    @Singleton
    fun modelStore(store: DownloadManagerModelStore): ModelStore = store

    @Provides
    @IoDispatcher
    fun ioDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @DefaultDispatcher
    fun defaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    private const val DATABASE_NAME = "librarian.db"
}
