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

import android.content.Context
import android.graphics.Bitmap
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import javax.inject.Inject
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

interface RecordRecognizer {
    val ready: StateFlow<Boolean>
    suspend fun load(modelPath: String)
    suspend fun recognize(frame: Bitmap): RecognizedRecord?
    fun close()
}

@Serializable
private data class Answer(
    val record: Boolean = false,
    val artist: String = "",
    val album: String = "",
    val kind: String = "",
)

private val answerJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

internal fun parseRecord(answer: String): RecognizedRecord? {
    val start = answer.indexOf('{')
    val end = answer.lastIndexOf('}')
    if (start < 0 || end < start) return null
    val parsed = try {
        answerJson.decodeFromString<Answer>(answer.substring(start, end + 1))
    } catch (_: IllegalArgumentException) {
        return null
    }
    val artist = parsed.artist.trim()
    val album = parsed.album.trim()
    if (!parsed.record || artist.isEmpty() || album.isEmpty()) return null
    val kind = if (parsed.kind.trim().equals(KIND_SINGLE, ignoreCase = true)) RecordKind.Single else RecordKind.Lp
    return RecognizedRecord(artist, album, kind)
}

class GemmaRecordRecognizer @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : RecordRecognizer {

    private val executor = Executors.newSingleThreadExecutor()
    private val dispatcher = executor.asCoroutineDispatcher()
    private var engine: Engine? = null
    private val _ready = MutableStateFlow(false)
    override val ready: StateFlow<Boolean> = _ready.asStateFlow()

    override suspend fun load(modelPath: String) = withContext(dispatcher) {
        if (engine == null) {
            engine = Engine(
                EngineConfig(
                    modelPath = modelPath,
                    backend = Backend.GPU(),
                    visionBackend = Backend.GPU(),
                    cacheDir = context.cacheDir.path,
                )
            ).also { it.initialize() }
        }
        _ready.value = true
    }

    override suspend fun recognize(frame: Bitmap): RecognizedRecord? = withContext(dispatcher) {
        checkNotNull(engine).createConversation(conversationConfig).use { conversation ->
            val reply = conversation.sendMessage(Contents.of(Content.ImageBytes(frame.toPng()), Content.Text(PROMPT)))
            parseRecord(reply.toString())
        }
    }

    override fun close() {
        executor.execute {
            _ready.value = false
            engine?.close()
            engine = null
        }
        executor.shutdown()
    }

    private companion object {
        val conversationConfig = ConversationConfig(
            samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
            thinkingConfig = ThinkingConfig(enableThinking = false, thinkingTokenBudget = 0),
        )
    }
}

internal fun Bitmap.toPng(): ByteArray =
    ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }.toByteArray()

private const val KIND_SINGLE = "Single"
private const val PNG_QUALITY = 100
private const val PROMPT =
    "Look at the photo. If it shows the cover or the label of a vinyl record, read the artist and the " +
        "album or single title from it. Answer with one JSON object and nothing else. For a record: " +
        "{\"record\": true, \"artist\": \"...\", \"album\": \"...\", \"kind\": \"LP\" or \"Single\"}. " +
        "If there is no vinyl record, or you cannot read both artist and title: {\"record\": false}."
