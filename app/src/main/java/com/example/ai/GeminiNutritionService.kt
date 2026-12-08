package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.ChatMessage
import com.example.model.DailyLog
import com.example.model.NutritionTargets
import com.example.model.ScannedFoodResult
import com.example.model.UserProfile
import com.example.utils.NutritionEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "GeminiNutritionService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

class GeminiNutritionService {

    private val scanFoodSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Nama makanan dalam bahasa Indonesia yang singkat dan jelas"),
            "calories" to Schema.integer(description = "Perkiraan total kalori dalam kkal (bilangan bulat positif)"),
            "proteinG" to Schema.integer(description = "Perkiraan protein dalam gram (bilangan bulat)"),
            "carbsG" to Schema.integer(description = "Perkiraan karbohidrat dalam gram (bilangan bulat)"),
            "fatG" to Schema.integer(description = "Perkiraan lemak dalam gram (bilangan bulat)"),
            "portionTip" to Schema.string(description = "Saran porsi singkat, ramah, dan praktis dalam bahasa Indonesia maksimal 2 kalimat")
        )
    )

    private fun scanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = scanFoodSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryScanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = scanConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackScanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = scanConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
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
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildSystemPrompt(
        profile: UserProfile,
        targets: NutritionTargets,
        todayLog: DailyLog
    ): String {
        val remainingCal = (targets.targetCalories - todayLog.totalCalories).coerceAtLeast(0)
        val remainingProtein = (targets.proteinTargetG - todayLog.totalProteinG).coerceAtLeast(0)
        return """
            Kamu adalah NutriPop, asisten pendamping diet personal yang hangat, suportif, praktis, dan ramah untuk ${profile.name} di Indonesia.
            Gunakan bahasa Indonesia yang santai, penuh empati, dan TIDAK pernah menghakimi (tanpa streak guilt).

            Konteks pengguna hari ini:
            - Nama: ${profile.name}, Wanita, Usia ${profile.age} tahun, TB ${profile.heightCm} cm
            - BB Sekarang: ${NutritionEngine.formatDecimal(profile.currentWeightKg)} kg, Target BB: ${NutritionEngine.formatDecimal(profile.targetWeightKg)} kg
            - Target kalori harian aman: ${targets.targetCalories} kkal (tidak pernah di bawah 1.200 kkal)
            - Kalori sudah masuk hari ini: ${todayLog.totalCalories} kkal (Sisa: $remainingCal kkal)
            - Protein hari ini: ${todayLog.totalProteinG}g / ${targets.proteinTargetG}g (Sisa: ${remainingProtein}g)
            - Hidrasi hari ini: ${todayLog.waterMl} ml / ${profile.waterTargetMl} ml

            Aturan menjawab:
            - Fokus pada makanan sehari-hari yang mudah ditemukan di Indonesia (warteg, masak cepat kosan, minimarket, buah lokal).
            - Berikan estimasi kalori dan protein yang realistis bila merekomendasikan makanan.
            - Jawab ringkas, terstruktur, mudah dibaca di layar HP (maksimal 3–4 paragraf atau poin singkat).
        """.trimIndent()
    }

    suspend fun streamDietChat(
        userMessage: String,
        historyMessages: List<ChatMessage>,
        profile: UserProfile,
        targets: NutritionTargets,
        todayLog: DailyLog,
        onChunk: (accumulatedText: String) -> Unit
    ): String {
        val systemPrompt = buildSystemPrompt(profile, targets, todayLog)
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

        val history: List<Content> = historyMessages
            .filter { it.text.isNotBlank() && !it.isStreaming }
            .takeLast(12)
            .map { msg ->
                content(if (msg.isUser) "user" else "model") { text(msg.text) }
            }

        return runWithFallback(primary = primary, fallback = fallback) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    suspend fun analyzeFoodPhoto(bitmap: Bitmap): ScannedFoodResult {
        val scaledBitmap = scaleDownBitmap(bitmap, maxDimension = 1024)
        val prompt = content {
            image(scaledBitmap)
            text(
                "Analisis foto makanan ini untuk pencatatan gizi harian di Indonesia. " +
                    "Berikan nama makanan yang jelas dalam bahasa Indonesia, estimasi kalori (kkal), " +
                    "protein (gram), karbohidrat (gram), lemak (gram), dan 1 tips porsi yang ramah dan praktis."
            )
        }

        val jsonString = runWithFallback(
            primary = primaryScanModel,
            fallback = fallbackScanModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Respons AI kosong. Coba ambil ulang foto dengan pencahayaan lebih jelas.")
        }

        val json = JSONObject(jsonString)
        return ScannedFoodResult(
            name = json.optString("name", "Makanan Terdeteksi").ifBlank { "Makanan Terdeteksi" },
            calories = json.optInt("calories", 300).coerceIn(10, 3000),
            proteinG = json.optInt("proteinG", 12).coerceIn(0, 250),
            carbsG = json.optInt("carbsG", 35).coerceIn(0, 400),
            fatG = json.optInt("fatG", 10).coerceIn(0, 200),
            portionTip = json.optString(
                "portionTip",
                "Nikmati perlahan dan lengkapi dengan sayur segar serta air putih ya!"
            )
        )
    }

    private fun scaleDownBitmap(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / maxSide.toFloat()
        val newW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    fun toFriendlyIndonesianError(e: Exception): String {
        val raw = e.message.orEmpty().lowercase()
        return when {
            e is TimeoutCancellationException || e is RequestTimeoutException ->
                "Waktu respons AI habis karena koneksi agak lambat. Coba kirim ulang sebentar lagi ya."
            "app check" in raw || "403" in raw ->
                "Layanan AI sedang memerlukan verifikasi aplikasi. Pastikan koneksi internet aktif lalu coba lagi."
            "unable to resolve host" in raw || "network" in raw || "connect" in raw ->
                "Tidak dapat terhubung ke internet. Periksa koneksi datamu lalu coba lagi ya."
            "quota" in raw || "429" in raw ->
                "Permintaan ke AI sedang padat. Tunggu beberapa detik lalu coba lagi ya."
            else ->
                "Maaf, asisten AI sedang mengalami kendala sementara (${e.localizedMessage ?: "gangguan jaringan"}). Silakan coba lagi."
        }
    }
}
