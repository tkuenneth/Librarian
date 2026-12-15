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

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dev.tkuenneth.librarian.scan.CameraXScanCamera
import dev.tkuenneth.librarian.scan.GemmaRecordRecognizer
import dev.tkuenneth.librarian.scan.RecordRecognizer
import dev.tkuenneth.librarian.scan.ScanCamera

@Module
@InstallIn(ViewModelComponent::class)
abstract class ScanModule {

    @Binds
    abstract fun scanCamera(camera: CameraXScanCamera): ScanCamera

    @Binds
    abstract fun recordRecognizer(recognizer: GemmaRecordRecognizer): RecordRecognizer
}
