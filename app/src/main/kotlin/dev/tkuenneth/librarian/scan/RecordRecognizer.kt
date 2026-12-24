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
import androidx.core.graphics.scale
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.SpeculativeDecodingConfig
import com.google.ai.edge.litertlm.SpeculativeDecodingMode
import com.google.ai.edge.litertlm.ThinkingConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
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
    suspend fun recognize(frame: Bitmap, knownArtists: List<String>): Recognition?
    fun close()
}

data class Recognition(val record: RecognizedRecord, val cover: Bitmap)

internal data class CoverBox(val top: Float, val left: Float, val bottom: Float, val right: Float)

@Serializable
private data class Answer(
    val artist: String = "",
    val album: String = "",
    val kind: String = "",
)

private val answerJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

private fun decodeAnswer(answer: String): Answer? {
    val start = answer.indexOf('{')
    val end = answer.lastIndexOf('}')
    if (start < 0 || end < start) return null
    return try {
        answerJson.decodeFromString<Answer>(answer.substring(start, end + 1))
    } catch (_: IllegalArgumentException) {
        null
    }
}

internal fun parseCoverBox(answer: String): CoverBox? {
    val values = BOX.find(answer)?.destructured?.toList() ?: return null
    val (top, left, bottom, right) = values.map { (it.toFloat() / BOX_GRID).coerceIn(0f, 1f) }
    return if (bottom > top && right > left) CoverBox(top, left, bottom, right) else null
}

internal fun Bitmap.cover(box: CoverBox): Bitmap? {
    val left = (box.left * width).toInt()
    val top = (box.top * height).toInt()
    val coverWidth = (box.right * width).toInt() - left
    val coverHeight = (box.bottom * height).toInt() - top
    return if (coverWidth > 0 && coverHeight > 0) Bitmap.createBitmap(this, left, top, coverWidth, coverHeight) else null
}

internal fun Bitmap.thumbnail(): Bitmap {
    val margin = (SCALED_SIDE - THUMBNAIL_SIDE) / 2
    return Bitmap.createBitmap(scale(SCALED_SIDE, SCALED_SIDE), margin, margin, THUMBNAIL_SIDE, THUMBNAIL_SIDE)
}

internal fun parseRecord(answer: String): RecognizedRecord? {
    val parsed = decodeAnswer(answer) ?: return null
    val artist = parsed.artist.trim()
    val album = parsed.album.trim()
    if (artist.isEmpty() || album.isEmpty()) return null
    val kind = if (parsed.kind.trim().equals(KIND_SINGLE, ignoreCase = true)) RecordKind.Single else RecordKind.Lp
    return RecognizedRecord(artist, album, kind)
}

internal fun recordPrompt(knownArtists: List<String>): String {
    if (knownArtists.isEmpty()) return "$RECORD_QUESTION $ANSWER_FORMAT"
    val artists = knownArtists.take(MAX_KNOWN_ARTISTS).joinToString("\n")
    return "$RECORD_QUESTION\n\n<known_artists>\n$artists\n</known_artists>\n\n$KNOWN_ARTISTS_RULE\n\n$ANSWER_FORMAT"
}

internal suspend fun recognition(
    frame: Bitmap,
    knownArtists: List<String>,
    ask: suspend (Bitmap, String) -> String,
): Recognition? {
    val cover = parseCoverBox(ask(frame, BOX_PROMPT))?.let(frame::cover) ?: return null
    return parseRecord(ask(cover, recordPrompt(knownArtists)))?.let { Recognition(it, cover.thumbnail()) }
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
                    speculativeDecodingConfig = SpeculativeDecodingConfig(SpeculativeDecodingMode.ON),
                )
            ).also { it.initialize() }
        }
        _ready.value = true
    }

    override suspend fun recognize(frame: Bitmap, knownArtists: List<String>): Recognition? = withContext(dispatcher) {
        recognition(frame, knownArtists, ::ask)
    }

    private suspend fun ask(picture: Bitmap, question: String): String =
        checkNotNull(engine).createConversation(conversationConfig).use { conversation ->
            val reply = StringBuilder()
            try {
                conversation.sendMessageStream(Contents.of(Content.ImageBytes(picture.toPng()), Content.Text(question)))
                    .collect { reply.append(it.toString()) }
            } catch (cancellation: CancellationException) {
                conversation.cancelProcess()
                throw cancellation
            }
            reply.toString()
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
private const val BOX_GRID = 1000f
private const val PNG_QUALITY = 100
private const val SCALED_SIDE = 520
internal const val THUMBNAIL_SIDE = 512
private const val NUMBER = """\s*(-?\d+(?:\.\d+)?)\s*"""
private val BOX = Regex(""""box_2d"\s*:\s*\[$NUMBER,$NUMBER,$NUMBER,$NUMBER]""")
internal const val BOX_PROMPT =
    "Detect a vinyl record cover. Output a json list where each entry contains the 2D bounding box in \"box_2d\" " +
        "and a text label in \"label\". Only include objects that really are a vinyl record cover; " +
        "if there is no vinyl record cover in the image, output an empty list: []."
internal const val MAX_KNOWN_ARTISTS = 300
private const val RECORD_QUESTION = "What vinyl record is in this image?"
private const val KNOWN_ARTISTS_RULE =
    "If the artist is hard to read, or you are unsure which text on the cover is the artist and which is the album title, " +
        "compare the texts on the cover with <known_artists>. Use the closest match as the artist, spelled as in the list, " +
        "and another text as the album title. " +
        "If no text on the cover resembles a known artist, ignore the list and use the artist you read on the cover."
private const val ANSWER_FORMAT =
    "Answer with one JSON object and nothing else: " +
        "{\"artist\": \"...\", \"album\": \"...\", \"kind\": \"LP\" or \"Single\"}. If you cannot tell, answer {}."
