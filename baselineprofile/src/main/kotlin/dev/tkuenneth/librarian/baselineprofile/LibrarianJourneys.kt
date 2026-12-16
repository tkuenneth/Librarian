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

package dev.tkuenneth.librarian.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

internal const val TARGET_PACKAGE = "dev.tkuenneth.librarian"
private const val TIMEOUT_MILLIS = 10_000L
private const val RECORDS_RECEIVER = "dev.tkuenneth.librarian.profile.ProfileRecordsReceiver"
private const val RECORDS_ADDED = "result=-1"
private const val FIRST_ALBUM = "Profile Album 1.1"
private const val LAST_ALBUM = "Profile Album 6.4"
private const val A_LIBRARY_THE_APP_SHIPS = "AboutLibraries Core Library"

internal data class UiLabels(
    val scan: String,
    val library: String,
    val downloadModel: String,
    val clearSelection: String,
    val edit: String,
    val editRecord: String,
    val delete: String,
    val deleteMessage: String,
    val cancel: String,
    val about: String,
    val licenseNote: String,
    val openSourceLicenses: String,
)

internal fun targetUiLabels(): UiLabels {
    val resources = InstrumentationRegistry.getInstrumentation().context.packageManager.getResourcesForApplication(TARGET_PACKAGE)
    fun string(name: String): String {
        val id = resources.getIdentifier(name, "string", TARGET_PACKAGE)
        check(id != 0) { "The app has no string resource $name" }
        return resources.getString(id)
    }
    return UiLabels(
        scan = string("scan"),
        library = string("library"),
        downloadModel = string("download_model"),
        clearSelection = string("clear_selection"),
        edit = string("edit"),
        editRecord = string("edit_record"),
        delete = string("delete"),
        deleteMessage = string("delete_records_message"),
        cancel = string("cancel"),
        about = string("about"),
        licenseNote = string("license_note"),
        openSourceLicenses = string("open_source_licenses"),
    )
}

internal fun MacrobenchmarkScope.allowTheCamera() {
    device.executeShellCommand("pm grant $packageName android.permission.CAMERA")
}

internal fun MacrobenchmarkScope.addRecords() {
    val answer = device.executeShellCommand(
        "am broadcast --receiver-foreground --include-stopped-packages -n $packageName/$RECORDS_RECEIVER"
    )
    check(RECORDS_ADDED in answer) { "The records were not added: $answer" }
}

internal fun MacrobenchmarkScope.awaitScan(labels: UiLabels) {
    await(By.text(labels.downloadModel))
}

internal fun MacrobenchmarkScope.openTheLibraryAndScroll(labels: UiLabels) {
    click(By.text(labels.library))
    await(By.text(FIRST_ALBUM))
    await(By.scrollable(true)).scrollUntil(Direction.DOWN, Until.scrollFinished(Direction.DOWN))
    await(By.text(LAST_ALBUM))
}

internal fun MacrobenchmarkScope.selectARecordAndOpenItsDialogs(labels: UiLabels) {
    await(By.text(LAST_ALBUM)).longClick()
    click(By.desc(labels.edit))
    await(By.text(labels.editRecord))
    click(By.text(labels.cancel))
    awaitGone(By.text(labels.editRecord), "Cancel did not close the edit dialog")
    click(By.desc(labels.delete))
    await(By.text(labels.deleteMessage))
    click(By.text(labels.cancel))
    awaitGone(By.text(labels.deleteMessage), "Cancel did not close the delete dialog")
    click(By.desc(labels.clearSelection))
    await(By.desc(labels.about))
}

internal fun MacrobenchmarkScope.openAboutAndTheLicenses(labels: UiLabels) {
    val licenses = By.scrollable(true).hasDescendant(By.text(A_LIBRARY_THE_APP_SHIPS))
    click(By.desc(labels.about))
    await(By.text(labels.licenseNote))
    click(By.text(labels.openSourceLicenses))
    await(licenses).scroll(Direction.DOWN, 1f)
    device.pressBack()
    await(By.text(labels.licenseNote))
    device.pressBack()
    awaitGone(By.text(labels.licenseNote), "Back did not close About")
}

internal fun MacrobenchmarkScope.returnToScan(labels: UiLabels) {
    click(By.text(labels.scan))
    awaitScan(labels)
}

private fun MacrobenchmarkScope.click(selector: BySelector) {
    val deadline = System.currentTimeMillis() + TIMEOUT_MILLIS
    while (true) {
        try {
            await(selector).click()
            return
        } catch (stale: StaleObjectException) {
            if (System.currentTimeMillis() > deadline) throw stale
        }
    }
}

private fun MacrobenchmarkScope.await(selector: BySelector): UiObject2 =
    checkNotNull(device.wait(Until.findObject(selector), TIMEOUT_MILLIS)) {
        "$selector did not appear. On screen: ${visibleTexts()}"
    }

private fun MacrobenchmarkScope.awaitGone(selector: BySelector, failure: String) {
    check(device.wait(Until.gone(selector), TIMEOUT_MILLIS)) { "$failure. On screen: ${visibleTexts()}" }
}

private fun MacrobenchmarkScope.visibleTexts() = device.findObjects(By.textStartsWith(""))
    .mapNotNull {
        try {
            it.text
        } catch (_: StaleObjectException) {
            null
        }
    }
    .filter { it.isNotBlank() }
