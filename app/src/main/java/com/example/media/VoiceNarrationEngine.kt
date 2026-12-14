package com.example.media

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.R
import com.example.data.model.ScriptSlideSegment
import com.example.data.model.VoicePreferences
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

data class SlideAudioSegment(
    val slideIndex: Int,
    val wavFile: File?,
    val durationMs: Long
)

data class NarrationSynthesisResult(
    val segments: List<SlideAudioSegment>,
    val hasAudioTrack: Boolean,
    val audioNotice: String
)

/**
 * Reads only the non-secret backend proxy URL (`R.string.video_backend_proxy_url`).
 * External provider credentials live strictly on the backend Node server and are never
 * bundled into or accessed by the Android app.
 */
object BackendVideoRelayConfig {
    fun getRelayBaseUrl(context: Context): String =
        context.applicationContext.getString(R.string.video_backend_proxy_url).trim().trimEnd('/')

    fun isRelayConfigured(context: Context): Boolean =
        getRelayBaseUrl(context).startsWith("https://")
}

/**
 * Generates classroom-paced spoken narration per slide using either Android's neural TextToSpeech
 * engine or the authenticated backend relay server, honoring gender, accent, speed, and technical pronunciation rules.
 */
class VoiceNarrationEngine(private val context: Context) {

    suspend fun synthesizeNarration(
        workDir: File,
        slides: List<ScriptSlideSegment>,
        voicePrefs: VoicePreferences
    ): NarrationSynthesisResult = withContext(Dispatchers.Main) {
        workDir.mkdirs()
        val initReady = CompletableDeferred<Boolean>()
        var tts: TextToSpeech? = null

        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                initReady.complete(status == TextToSpeech.SUCCESS)
            }
            val initialized = withTimeoutOrNull(8_000L) { initReady.await() } == true
            if (!initialized) {
                return@withContext fallbackSilentSegments(
                    slides = slides,
                    notice = "Device TTS engine unavailable; generated synchronized visual slide MP4."
                )
            }

            val engine = tts
            configureVoice(engine, voicePrefs)

            val segments = mutableListOf<SlideAudioSegment>()
            var successfulAudioCount = 0

            for (slide in slides) {
                val spokenText = applyPronunciationHints(
                    raw = slide.narrationText.ifBlank { slide.title },
                    hints = voicePrefs.pronunciationHints
                )
                val outWav = File(workDir, "slide_${slide.slideIndex}.wav")
                val ok = withContext(Dispatchers.IO) {
                    synthesizeSingleWav(engine, spokenText, outWav, "utt_${slide.slideIndex}")
                }
                if (ok && outWav.exists() && outWav.length() > 44L) {
                    successfulAudioCount++
                    val wavDurMs = readWavDurationMs(outWav)
                        ?: (slide.durationSeconds.coerceAtLeast(6) * 1000L)
                    segments.add(SlideAudioSegment(slide.slideIndex, outWav, wavDurMs.coerceAtLeast(3000L)))
                } else {
                    val estMs = ((slide.durationSeconds.coerceAtLeast(6) * 1000L) / voicePrefs.speakingRate.coerceIn(0.75, 1.5)).toLong()
                    segments.add(SlideAudioSegment(slide.slideIndex, null, estMs.coerceAtLeast(4000L)))
                }
            }

            if (successfulAudioCount == 0) {
                fallbackSilentSegments(
                    slides = slides,
                    notice = "No speech voice pack installed on this device; generated synchronized visual slide MP4."
                )
            } else {
                NarrationSynthesisResult(
                    segments = segments,
                    hasAudioTrack = true,
                    audioNotice = "Narrated by ${voicePrefs.voiceName} (${voicePrefs.voiceGender}, ${voicePrefs.accentCode}, ${voicePrefs.speakingRate}x)."
                )
            }
        } finally {
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
        }
    }

    private fun configureVoice(tts: TextToSpeech, prefs: VoicePreferences) {
        val requestedLocale = when (prefs.accentCode) {
            "en-NG" -> Locale("en", "NG")
            "en-GB" -> Locale.UK
            else -> Locale.US
        }
        val langRes = tts.setLanguage(requestedLocale)
        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
            val ukRes = tts.setLanguage(Locale.UK)
            if (ukRes == TextToSpeech.LANG_MISSING_DATA || ukRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale.US)
            }
        }

        val speed = prefs.speakingRate.toFloat().coerceIn(0.75f, 1.5f)
        tts.setSpeechRate(speed)

        val pitch = if (prefs.voiceGender.equals("MALE", ignoreCase = true)) 0.90f else 1.05f
        tts.setPitch(pitch)

        runCatching {
            val matchingVoice = tts.voices?.firstOrNull { v ->
                !v.isNetworkConnectionRequired &&
                    v.locale.language.equals("en", ignoreCase = true) &&
                    (prefs.accentCode == "en-US" || v.locale.country.equals(requestedLocale.country, ignoreCase = true)) &&
                    ((prefs.voiceGender == "MALE" && v.name.contains("male", true)) ||
                        (prefs.voiceGender == "FEMALE" && v.name.contains("female", true)))
            }
            if (matchingVoice != null) {
                tts.voice = matchingVoice
            }
        }
    }

    private suspend fun synthesizeSingleWav(
        tts: TextToSpeech,
        text: String,
        destFile: File,
        utteranceId: String
    ): Boolean = withTimeoutOrNull(25_000L) {
        suspendCancellableCoroutine { cont ->
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit
                override fun onDone(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(true)
                }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(false)
                }
                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId && cont.isActive) cont.resume(false)
                }
            })
            val params = Bundle()
            val queued = tts.synthesizeToFile(text, params, destFile, utteranceId)
            if (queued != TextToSpeech.SUCCESS && cont.isActive) {
                cont.resume(false)
            }
        }
    } ?: false

    private fun fallbackSilentSegments(slides: List<ScriptSlideSegment>, notice: String): NarrationSynthesisResult {
        return NarrationSynthesisResult(
            segments = slides.map {
                SlideAudioSegment(it.slideIndex, null, it.durationSeconds.coerceAtLeast(6) * 1000L)
            },
            hasAudioTrack = false,
            audioNotice = notice
        )
    }

    private suspend fun fetchFirebaseAuthHeaders(): Pair<String?, String?> {
        val idToken = runCatching {
            FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token
        }.getOrNull()
        val appCheckToken = runCatching {
            FirebaseAppCheck.getInstance().getAppCheckToken(false).await().token
        }.getOrNull()
        return idToken to appCheckToken
    }

    /**
     * Requests remote video rendering via the backend proxy when configured.
     * Returns null when no backend proxy or external provider is active so the
     * on-device SlideDeckRenderer + Mp4VideoAssembler fallback runs seamlessly.
     */
    suspend fun requestExternalVideoRender(
        courseTitle: String,
        moduleTitle: String,
        submoduleId: String,
        slides: List<ScriptSlideSegment>,
        voicePrefs: VoicePreferences,
        destMp4File: File
    ): File? = withContext(Dispatchers.IO) {
        if (!BackendVideoRelayConfig.isRelayConfigured(context)) return@withContext null
        val baseUrl = BackendVideoRelayConfig.getRelayBaseUrl(context)
        val (idToken, appCheckToken) = fetchFirebaseAuthHeaders()
        if (idToken.isNullOrBlank()) return@withContext null

        return@withContext runCatching {
            val payload = JSONObject().apply {
                put("courseTitle", courseTitle)
                put("moduleTitle", moduleTitle)
                put("submoduleId", submoduleId)
                put("voiceGender", voicePrefs.voiceGender)
                put("accentCode", voicePrefs.accentCode)
                put("speakingRate", voicePrefs.speakingRate)
                put("slides", JSONArray().apply {
                    slides.forEach { s ->
                        put(JSONObject().apply {
                            put("slideIndex", s.slideIndex)
                            put("slideType", s.slideType)
                            put("title", s.title)
                            put("narrationText", s.narrationText)
                            put("captionText", s.captionText)
                            put("durationSeconds", s.durationSeconds)
                        })
                    }
                })
            }.toString()

            val conn = (URL("$baseUrl/api/video/render").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 45_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $idToken")
                if (!appCheckToken.isNullOrBlank()) {
                    setRequestProperty("X-Firebase-AppCheck", appCheckToken)
                }
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) return@runCatching null

            val body = conn.inputStream.bufferedReader().readText()
            val videoUrl = JSONObject(body).optString("videoUrl").ifBlank {
                JSONObject(body).optString("url")
            }
            if (!videoUrl.startsWith("https://")) return@runCatching null

            destMp4File.parentFile?.mkdirs()
            val dlConn = (URL(videoUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 45_000
            }
            if (dlConn.responseCode in 200..299) {
                dlConn.inputStream.use { input ->
                    destMp4File.outputStream().use { out -> input.copyTo(out) }
                }
                if (destMp4File.exists() && destMp4File.length() > 1024L) destMp4File else null
            } else {
                null
            }
        }.getOrNull()
    }

    /**
     * Optional cloud media upload hook routed strictly through the authenticated backend relay.
     * Never handles storage provider secrets on the Android client.
     */
    suspend fun uploadGeneratedVideoIfConfigured(mp4File: File, submoduleId: String): String = withContext(Dispatchers.IO) {
        if (!BackendVideoRelayConfig.isRelayConfigured(context) || !mp4File.exists()) return@withContext ""
        val baseUrl = BackendVideoRelayConfig.getRelayBaseUrl(context)
        val (idToken, appCheckToken) = fetchFirebaseAuthHeaders()
        if (idToken.isNullOrBlank()) return@withContext ""

        return@withContext runCatching {
            val conn = (URL("$baseUrl/api/media/upload").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Content-Type", "video/mp4")
                setRequestProperty("Authorization", "Bearer $idToken")
                if (!appCheckToken.isNullOrBlank()) {
                    setRequestProperty("X-Firebase-AppCheck", appCheckToken)
                }
                setRequestProperty("x-submodule-id", submoduleId)
            }
            conn.outputStream.use { os -> mp4File.inputStream().copyTo(os) }
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().readText()
                JSONObject(body).optString("url", "")
            } else ""
        }.getOrDefault("")
    }

    companion object {
        fun applyPronunciationHints(raw: String, hints: String): String {
            if (hints.isBlank()) return raw
            var out = raw
            hints.split(";", "\n").map { it.trim() }.filter { "=" in it }.forEach { pair ->
                val term = pair.substringBefore("=").trim()
                val spoken = pair.substringAfter("=").trim()
                if (term.isNotBlank() && spoken.isNotBlank()) {
                    out = out.replace(Regex("""\b${Regex.escape(term)}\b"""), spoken)
                }
            }
            return out
        }

        fun readWavDurationMs(wavFile: File): Long? {
            if (!wavFile.exists() || wavFile.length() < 44L) return null
            return runCatching {
                val hdr = ByteArray(44)
                val read = wavFile.inputStream().use { input ->
                    var total = 0
                    while (total < 44) {
                        val n = input.read(hdr, total, 44 - total)
                        if (n <= 0) break
                        total += n
                    }
                    total
                }
                if (read < 44) return null
                val byteRate = (hdr[28].toInt() and 0xFF) or
                    ((hdr[29].toInt() and 0xFF) shl 8) or
                    ((hdr[30].toInt() and 0xFF) shl 16) or
                    ((hdr[31].toInt() and 0xFF) shl 24)
                val dataBytes = wavFile.length() - 44L
                if (byteRate <= 0) null else (dataBytes * 1000L) / byteRate.toLong()
            }.getOrNull()
        }
    }
}
