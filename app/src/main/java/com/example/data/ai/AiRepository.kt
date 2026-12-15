package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiModelOption
import com.example.data.model.ChatMessage
import com.example.data.model.VideoSceneItem
import com.example.data.model.VideoStoryboardPlan
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiRepository {

    private fun thinkingLevelFor(modelId: String): ThinkingLevel = when (modelId) {
        AiModelOption.GEMINI_35_FLASH_LITE.modelId -> ThinkingLevel.MINIMAL
        // gemini-4-hydrogen and gemini-3.8-flash reject MINIMAL with HTTP 400
        else -> ThinkingLevel.LOW
    }

    private fun createChatModel(modelId: String, extraContext: String = ""): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = thinkingLevelFor(modelId)
                }
            },
            systemInstruction = content {
                text(
                    buildString {
                        append(
                            "You are Rayanexo AI, a helpful multilingual assistant supporting English, Kurdish (Badini & Sorani), and Arabic. " +
                                "Respond clearly using clean Markdown and fenced code blocks where helpful. " +
                                "Match the user's language naturally and present yourself as Rayanexo."
                        )
                        if (extraContext.isNotBlank()) {
                            append("\n\n")
                            append(extraContext)
                        }
                    }
                )
            }
        )

    private val flashLiteFallback by lazy { createChatModel(AiModelOption.GEMINI_35_FLASH_LITE.modelId) }

    private fun createWebsiteModel(
        modelId: String,
        level: ThinkingLevel,
        usesDatabase: Boolean = false
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    buildString {
                        append(
                            "You are Rayanexo Website Studio. Output ONLY a complete, valid, self-contained single-file HTML5 document " +
                                "starting with <!DOCTYPE html> and ending with </html>. Include modern responsive CSS inside <style> " +
                                "and clean interactive JavaScript inside <script>. Do NOT wrap the output in markdown code fences " +
                                "and do NOT include any prose outside the HTML.\n" +
                                "- Ensure mobile-first responsiveness and zero horizontal overflow (`html, body { max-width: 100%; overflow-x: hidden; box-sizing: border-box; }`).\n" +
                                "- Support RTL cleanly when the user writes in Kurdish or Arabic."
                        )
                        if (usesDatabase) {
                            append(
                                "\n- FIREBASE DATABASE SUPPORT IS ENABLED: Persist user data using the pre-injected async `window.RayanexoDB` API: " +
                                    "`await window.RayanexoDB.getAll(collection)`, `await window.RayanexoDB.add(collection, obj)`, " +
                                    "`await window.RayanexoDB.update(collection, id, obj)`, `await window.RayanexoDB.remove(collection, id)`. " +
                                    "Always check `if (window.RayanexoDB)` and render saved items cleanly in the UI."
                            )
                        }
                    }
                )
            }
        )

    private val videoSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short compelling title for the video"),
            "veoPrompt" to Schema.string(description = "Detailed 720p HD cinema-grade production prompt for AI video rendering"),
            "visualMood" to Schema.string(description = "Color palette, lighting, and atmosphere summary"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timeRange" to Schema.string(description = "Timestamp range like 0s-3s"),
                        "visualDescription" to Schema.string(description = "What happens visually in this shot"),
                        "cameraMovement" to Schema.string(description = "Camera angle or motion"),
                        "audioCue" to Schema.string(description = "Ambient audio, music, or voiceover cue")
                    )
                ),
                description = "Sequential shot-by-shot breakdown"
            )
        )
    )

    private fun createVideoPlanModel(modelId: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = videoSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val videoPlanPrimary by lazy { createVideoPlanModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val videoPlanFallback by lazy { createVideoPlanModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        val msg = e.message.orEmpty().lowercase()
        if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
            return false
        }
        if (e is ServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in msg }
        }
        return "parse" in msg || "stream" in msg || "serialization" in msg || "empty" in msg
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        if (primary === fallback) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // Chat models are built per request so user profile/credits/plan context stays current.

    suspend fun generateChatTopicTitle(
        userPrompt: String,
        modelReply: String
    ): String? {
        return try {
            val titlePrompt = """
                Summarize the main topic of this conversation in 2 to 5 concise words as a chat title.
                Match the language of the user's message (English, Kurdish, or Arabic).
                Return ONLY the title text without quotes, markdown, or trailing punctuation.

                User: ${userPrompt.take(300)}
                Assistant: ${modelReply.take(300)}
            """.trimIndent()
            val response = withTimeout(10_000L) {
                flashLiteFallback.generateContent(titlePrompt)
            }
            response.text
                ?.trim()
                ?.removeSurrounding("\"")
                ?.removeSurrounding("'")
                ?.replace("\n", " ")
                ?.take(80)
                ?.takeIf { it.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Auto title generation skipped: ${e.message}")
            null
        }
    }

    private fun sanitizeGeminiHistory(historyMessages: List<ChatMessage>): List<Content> {
        val cleaned = mutableListOf<Pair<String, String>>()
        for (msg in historyMessages.takeLast(14)) {
            val text = msg.content.trim()
            if (text.isEmpty()) continue
            val role = if (msg.role == "model") "model" else "user"
            if (cleaned.isEmpty() && role == "model") continue
            if (cleaned.isNotEmpty() && cleaned.last().first == role) {
                cleaned[cleaned.lastIndex] = role to text
            } else {
                cleaned.add(role to text)
            }
        }
        while (cleaned.isNotEmpty() && cleaned.last().first == "user") {
            cleaned.removeAt(cleaned.lastIndex)
        }
        return cleaned.map { (role, text) ->
            content(role) { text(text) }
        }
    }

    fun streamChatReply(
        modelOption: AiModelOption,
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        attachedBitmap: Bitmap? = null,
        attachedFileText: String? = null,
        userContextInstruction: String = ""
    ): Flow<String> = flow {
        val primary = createChatModel(modelOption.modelId, userContextInstruction)
        val fallback = if (modelOption == AiModelOption.GEMINI_35_FLASH_LITE) {
            primary
        } else {
            createChatModel(AiModelOption.GEMINI_35_FLASH_LITE.modelId, userContextInstruction)
        }
        val sdkHistory: List<Content> = sanitizeGeminiHistory(historyMessages)
        val combinedPrompt = buildString {
            append(userPrompt)
            if (!attachedFileText.isNullOrBlank()) {
                append("\n\n[Attached File Context]:\n")
                append(attachedFileText.take(12000))
            }
        }

        val inputContent = content("user") {
            if (attachedBitmap != null) {
                image(attachedBitmap)
            }
            text(combinedPrompt)
        }

        runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            try {
                chat.sendMessageStream(inputContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        emit(buffer.toString())
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (streamErr: Exception) {
                if (buffer.isNotEmpty() || !isTransientAiFailure(streamErr)) {
                    throw streamErr
                }
                Log.w(TAG, "Chat stream failed, retrying unary sendMessage: ${streamErr.message}")
                val unary = chat.sendMessage(inputContent)
                val full = unary.text.orEmpty()
                if (full.isNotBlank()) {
                    buffer.append(full)
                    emit(full)
                }
            }
            if (buffer.isEmpty()) {
                throw IllegalStateException("Model returned an empty response.")
            }
        }
    }

    fun streamWebsiteHtml(
        prompt: String,
        existingHtml: String? = null,
        usesDatabase: Boolean = false,
        studioHistoryContext: String = ""
    ): Flow<String> = flow {
        val fullPrompt = if (existingHtml.isNullOrBlank()) {
            "Build a complete, responsive, visually polished single-file HTML5 website for:\n$prompt"
        } else {
            buildString {
                if (studioHistoryContext.isNotBlank()) {
                    append("Previous studio conversation:\n")
                    append(studioHistoryContext)
                    append("\n\n")
                }
                append("Modify the following existing single-file HTML5 website according to the user's request.\n")
                append("User edit request: ")
                append(prompt)
                append("\n\nExisting HTML:\n")
                append(existingHtml)
            }
        }

        val primary = createWebsiteModel("gemini-4-hydrogen", ThinkingLevel.LOW, usesDatabase)
        val fallback = createWebsiteModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, usesDatabase)

        runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            try {
                model.generateContentStream(fullPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        emit(sanitizeHtmlOutput(buffer.toString()))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (streamErr: Exception) {
                if (!isTransientAiFailure(streamErr) && buffer.isEmpty()) {
                    throw streamErr
                }
                Log.w(TAG, "Website stream interrupted, retrying unary generateContent: ${streamErr.message}")
                val unary = model.generateContent(fullPrompt)
                val full = sanitizeHtmlOutput(unary.text.orEmpty())
                if (full.isNotBlank()) {
                    buffer.clear()
                    buffer.append(full)
                    emit(full)
                } else if (buffer.isEmpty()) {
                    throw streamErr
                }
            }
            if (buffer.isEmpty()) {
                throw IllegalStateException("Website generation returned empty output.")
            }
        }
    }

    private fun sanitizeHtmlOutput(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("```")) {
            trimmed
                .removePrefix("```html")
                .removePrefix("```HTML")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
        } else {
            trimmed
        }
    }

    private fun mapAspectRatio(ratio: String): AspectRatio = when (ratio) {
        "16:9" -> AspectRatio.LANDSCAPE_16x9
        "9:16" -> AspectRatio.PORTRAIT_9x16
        "4:3" -> AspectRatio.LANDSCAPE_4x3
        "3:4" -> AspectRatio.PORTRAIT_3x4
        else -> AspectRatio.SQUARE_1x1
    }

    suspend fun generateImage(
        prompt: String,
        style: String,
        aspectRatio: String,
        modelName: String = "gemini-nano-banana-2.1"
    ): Bitmap {
        val styledPrompt = if (style == "Default" || style.isBlank()) {
            prompt
        } else {
            "$prompt, in $style style, high detail, crisp composition"
        }

        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(mapAspectRatio(aspectRatio))
                .build()
        }
        val imageModel = Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = config
        )

        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            imageModel.generateContent(styledPrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()

        return imagePart?.image
            ?: throw IllegalStateException("No image was returned by the model.")
    }

    suspend fun generateVideoStoryboard(
        prompt: String,
        duration: String,
        aspectRatio: String,
        style: String
    ): VideoStoryboardPlan {
        val planPrompt = """
            Create a structured $duration video storyboard in $aspectRatio aspect ratio with $style visual style for:
            $prompt
            Return 3 distinct sequential visual scenes with timestamps covering 0s to $duration.
        """.trimIndent()

        val jsonStr = runWithFallback(videoPlanPrimary, videoPlanFallback) { model ->
            val buffer = StringBuilder()
            try {
                model.generateContentStream(planPrompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (streamErr: Exception) {
                if (buffer.isEmpty() && !isTransientAiFailure(streamErr)) throw streamErr
                val unary = model.generateContent(planPrompt)
                val full = unary.text.orEmpty()
                if (full.isNotBlank()) {
                    buffer.clear()
                    buffer.append(full)
                }
            }
            buffer.toString()
        }

        if (jsonStr.isBlank()) {
            throw IllegalStateException("Video storyboard returned empty JSON.")
        }

        val obj = JSONObject(jsonStr)
        val scenesArray = obj.optJSONArray("scenes")
        val scenes = buildList {
            if (scenesArray != null) {
                for (i in 0 until scenesArray.length()) {
                    val item = scenesArray.optJSONObject(i) ?: continue
                    add(
                        VideoSceneItem(
                            timeRange = item.optString("timeRange", "0s-${duration}"),
                            visualDescription = item.optString("visualDescription", ""),
                            cameraMovement = item.optString("cameraMovement", "Smooth pan"),
                            audioCue = item.optString("audioCue", "Ambient score")
                        )
                    )
                }
            }
        }

        return VideoStoryboardPlan(
            title = obj.optString("title", prompt.take(60)),
            veoPrompt = obj.optString("veoPrompt", prompt),
            visualMood = obj.optString("visualMood", style),
            scenes = scenes
        )
    }

    suspend fun generateVideoKeyframes(
        plan: VideoStoryboardPlan,
        aspectRatio: String,
        style: String
    ): List<Bitmap> = coroutineScope {
        val shotPrompts = if (plan.scenes.isNotEmpty()) {
            plan.scenes.take(3).mapIndexed { idx, scene ->
                "${plan.veoPrompt}. Shot ${idx + 1}: ${scene.visualDescription}. ${scene.cameraMovement}. Cinema 720p still"
            }
        } else {
            listOf(
                "${plan.veoPrompt}, opening establishing cinema frame",
                "${plan.veoPrompt}, dynamic closeup cinema frame"
            )
        }

        val jobs = shotPrompts.map { shotPrompt ->
            async {
                try {
                    generateImage(
                        prompt = shotPrompt,
                        style = style,
                        aspectRatio = aspectRatio
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Scene frame skipped: ${e.message}")
                    null
                }
            }
        }
        jobs.awaitAll().filterNotNull()
    }
}
