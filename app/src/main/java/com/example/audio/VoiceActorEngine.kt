package com.example.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Collections
import java.util.Locale
import java.util.UUID

enum class VoiceCastRole {
    NARRATOR,
    VEX,
    KAELEN,
    LYRA,
    NYX,
    EVELYN,
    ARIS,
    DOCKWORKER,
    DISPATCH,
    STREET_MALE,
    STREET_FEMALE
}

enum class SpeechPriority {
    AMBIENT,
    INTERACTION,
    STORY_COMMS
}

data class SpeechBeat(
    val text: String,
    val isDialogueQuote: Boolean,
    val pauseAfterMs: Long,
    val pitchOffset: Float = 0f,
    val rateOffset: Float = 0f
)

data class CharacterVoiceProfile(
    val role: VoiceCastRole,
    val basePitch: Float,
    val baseRate: Float,
    val volume: Float,
    val isRadioComms: Boolean
)

/**
 * Offline, non-AI voice performance & dialogue director inspired by GTA IV / GTA V.
 * - Casts highest-quality offline regional/gendered voices per character personality.
 * - Separates narrative descriptions from spoken lines with breathing & hesitation pauses.
 * - Prevents ambient chatter from stepping on mission cutscenes or direct player interactions.
 * - Emits beat-synchronized real-time subtitles (`activeSubtitleSpeaker`, `activeSubtitleText`).
 */
class VoiceActorEngine(
    context: Context,
    private val onCommsStart: () -> Unit = {},
    private val onCommsEnd: () -> Unit = {}
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false
    private var pendingLine: Triple<String, String, SpeechPriority>? = null
    private var activeVoiceCast: Map<VoiceCastRole, Voice> = emptyMap()
    private val activeUtteranceIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())
    private val utteranceSubtitles: MutableMap<String, Pair<String, String>> = Collections.synchronizedMap(mutableMapOf())
    private var currentLineIsRadio = false
    private var currentPriority = SpeechPriority.AMBIENT

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _activeDeliveryLabel = MutableStateFlow("STANDBY")
    val activeDeliveryLabel: StateFlow<String> = _activeDeliveryLabel.asStateFlow()

    private val _activeSubtitleSpeaker = MutableStateFlow("")
    val activeSubtitleSpeaker: StateFlow<String> = _activeSubtitleSpeaker.asStateFlow()

    private val _activeSubtitleText = MutableStateFlow("")
    val activeSubtitleText: StateFlow<String> = _activeSubtitleText.asStateFlow()

    @Volatile
    var narrateStageDirections: Boolean = true

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            castOfflineVoices()
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                    if (utteranceId != null) {
                        utteranceSubtitles[utteranceId]?.let { (spk, txt) ->
                            _activeSubtitleSpeaker.value = spk
                            _activeSubtitleText.value = txt
                        }
                    }
                }

                override fun onDone(utteranceId: String?) {
                    if (utteranceId != null) {
                        activeUtteranceIds.remove(utteranceId)
                        utteranceSubtitles.remove(utteranceId)
                    }
                    if (activeUtteranceIds.isEmpty()) {
                        _isSpeaking.value = false
                        _activeDeliveryLabel.value = "STANDBY"
                        _activeSubtitleSpeaker.value = ""
                        _activeSubtitleText.value = ""
                        if (currentLineIsRadio) {
                            currentLineIsRadio = false
                            onCommsEnd()
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId != null) {
                        activeUtteranceIds.remove(utteranceId)
                        utteranceSubtitles.remove(utteranceId)
                    }
                    if (activeUtteranceIds.isEmpty()) {
                        _isSpeaking.value = false
                        _activeDeliveryLabel.value = "STANDBY"
                        _activeSubtitleSpeaker.value = ""
                        _activeSubtitleText.value = ""
                    }
                }
            })
            isReady = true
            pendingLine?.let { (speaker, text, prio) ->
                pendingLine = null
                speak(speaker, text, prio)
            }
        }
    }

    private fun castOfflineVoices() {
        val allVoices = try {
            tts?.voices?.filter {
                it.locale.language.equals("en", ignoreCase = true) && !it.isNetworkConnectionRequired
            }?.sortedByDescending { it.quality } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }

        if (allVoices.isEmpty()) return

        val femaleHints = listOf("sfg", "tpf", "iol", "sfb", "fis", "gba", "gbc", "female", "f1", "f2", "f3")
        val maleHints = listOf("tpd", "iom", "rjs", "gbd", "gbb", "male", "m1", "m2", "m3")

        val femalePool = allVoices.filter { v ->
            val n = v.name.lowercase(Locale.US)
            femaleHints.any { n.contains(it) }
        }.ifEmpty { allVoices }

        val malePool = allVoices.filter { v ->
            val n = v.name.lowercase(Locale.US)
            maleHints.any { n.contains(it) }
        }.ifEmpty { allVoices.reversed() }

        val ukVoices = allVoices.filter { it.locale.country.equals("GB", ignoreCase = true) }

        val map = mutableMapOf<VoiceCastRole, Voice>()
        map[VoiceCastRole.NARRATOR] = allVoices.first()
        map[VoiceCastRole.VEX] = malePool[0 % malePool.size]
        map[VoiceCastRole.KAELEN] = malePool[1 % malePool.size]
        map[VoiceCastRole.ARIS] = malePool[2 % malePool.size]
        map[VoiceCastRole.DOCKWORKER] = malePool[(malePool.size - 1).coerceAtLeast(0)]
        map[VoiceCastRole.LYRA] = femalePool[0 % femalePool.size]
        map[VoiceCastRole.NYX] = femalePool[1 % femalePool.size]
        // Evelyn uses crisp British/executive tone if available offline
        map[VoiceCastRole.EVELYN] = ukVoices.firstOrNull() ?: femalePool[2 % femalePool.size]
        map[VoiceCastRole.DISPATCH] = femalePool[(femalePool.size - 1).coerceAtLeast(0)]
        map[VoiceCastRole.STREET_MALE] = malePool[(malePool.size / 2).coerceIn(0, malePool.lastIndex)]
        map[VoiceCastRole.STREET_FEMALE] = femalePool[(femalePool.size / 2).coerceIn(0, femalePool.lastIndex)]

        activeVoiceCast = map
    }

    fun speak(speaker: String, rawText: String, priority: SpeechPriority = SpeechPriority.STORY_COMMS) {
        if (_isMuted.value) return
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return

        // Never allow ambient street chatter to cut off story dialogue or direct conversations
        if (_isSpeaking.value && priority.ordinal < currentPriority.ordinal) {
            return
        }

        if (!isReady) {
            pendingLine = Triple(speaker, cleaned, priority)
            return
        }

        val charProfile = profileForSpeaker(speaker)
        val narratorProfile = CharacterVoiceProfile(
            role = VoiceCastRole.NARRATOR,
            basePitch = 0.94f,
            baseRate = 0.95f,
            volume = 0.85f,
            isRadioComms = false
        )

        val beats = parseScriptBeats(cleaned, narrateStageDirections)
        if (beats.isEmpty()) return

        tts?.stop()
        activeUtteranceIds.clear()
        utteranceSubtitles.clear()
        currentPriority = priority
        currentLineIsRadio = charProfile.isRadioComms
        if (charProfile.isRadioComms && priority != SpeechPriority.AMBIENT) {
            onCommsStart()
        }

        _activeDeliveryLabel.value = if (charProfile.isRadioComms) "COMMS: $speaker" else "VOICE: $speaker"

        beats.forEachIndexed { idx, beat ->
            val profile = if (beat.isDialogueQuote) charProfile else narratorProfile
            val voice = activeVoiceCast[profile.role]
            if (voice != null) {
                try {
                    tts?.voice = voice
                } catch (_: Exception) {
                }
            }

            val pitch = (profile.basePitch + beat.pitchOffset).coerceIn(0.72f, 1.28f)
            val rate = (profile.baseRate + beat.rateOffset).coerceIn(0.78f, 1.22f)
            tts?.setPitch(pitch)
            tts?.setSpeechRate(rate)

            val uttId = "ng_${idx}_${UUID.randomUUID()}"
            activeUtteranceIds.add(uttId)
            utteranceSubtitles[uttId] = (if (beat.isDialogueQuote) speaker else "SCENE") to beat.text

            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, profile.volume)
            }
            val queueMode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(beat.text, queueMode, params, uttId)

            if (beat.pauseAfterMs > 0L) {
                val silenceId = "ng_sil_${idx}_${UUID.randomUUID()}"
                activeUtteranceIds.add(silenceId)
                tts?.playSilentUtterance(beat.pauseAfterMs, TextToSpeech.QUEUE_ADD, silenceId)
            }
        }
    }

    fun stop() {
        activeUtteranceIds.clear()
        utteranceSubtitles.clear()
        currentLineIsRadio = false
        currentPriority = SpeechPriority.AMBIENT
        tts?.stop()
        _isSpeaking.value = false
        _activeDeliveryLabel.value = "STANDBY"
        _activeSubtitleSpeaker.value = ""
        _activeSubtitleText.value = ""
    }

    fun toggleMute(currentSpeaker: String? = null, currentBody: String? = null) {
        val nextMuted = !_isMuted.value
        _isMuted.value = nextMuted
        if (nextMuted) {
            stop()
        } else if (currentSpeaker != null && currentBody != null) {
            speak(currentSpeaker, currentBody, SpeechPriority.STORY_COMMS)
        }
    }

    fun shutdown() {
        activeUtteranceIds.clear()
        utteranceSubtitles.clear()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun profileForSpeaker(speaker: String): CharacterVoiceProfile {
        return when {
            speaker.contains("Lyra", ignoreCase = true) -> CharacterVoiceProfile(
                role = VoiceCastRole.LYRA,
                basePitch = 1.11f,
                baseRate = 0.90f,
                volume = 0.96f,
                isRadioComms = true
            )
            speaker.contains("NYX", ignoreCase = true) -> CharacterVoiceProfile(
                role = VoiceCastRole.NYX,
                basePitch = 1.04f,
                baseRate = 1.02f,
                volume = 0.96f,
                isRadioComms = true
            )
            speaker.contains("Evelyn", ignoreCase = true) -> CharacterVoiceProfile(
                role = VoiceCastRole.EVELYN,
                basePitch = 0.95f,
                baseRate = 0.89f,
                volume = 0.95f,
                isRadioComms = speaker.contains("hologram", ignoreCase = true)
            )
            speaker.contains("Kaelen", ignoreCase = true) -> CharacterVoiceProfile(
                role = VoiceCastRole.KAELEN,
                basePitch = 0.84f,
                baseRate = 0.96f,
                volume = 0.98f,
                isRadioComms = true
            )
            speaker.contains("Aris", ignoreCase = true) -> CharacterVoiceProfile(
                role = VoiceCastRole.ARIS,
                basePitch = 1.02f,
                baseRate = 1.05f,
                volume = 0.96f,
                isRadioComms = false
            )
            speaker.contains("Dockworker", ignoreCase = true) -> CharacterVoiceProfile(
                role = VoiceCastRole.DOCKWORKER,
                basePitch = 0.81f,
                baseRate = 0.89f,
                volume = 0.95f,
                isRadioComms = false
            )
            speaker.contains("NCPD", ignoreCase = true) || speaker.contains("Dispatch", ignoreCase = true) -> CharacterVoiceProfile(
                role = VoiceCastRole.DISPATCH,
                basePitch = 0.98f,
                baseRate = 1.06f,
                volume = 0.92f,
                isRadioComms = true
            )
            speaker.contains("Vex", ignoreCase = true) -> CharacterVoiceProfile(
                role = VoiceCastRole.VEX,
                basePitch = 0.89f,
                baseRate = 0.97f,
                volume = 0.96f,
                isRadioComms = false
            )
            speaker.hashCode() % 2 == 0 -> CharacterVoiceProfile(
                role = VoiceCastRole.STREET_MALE,
                basePitch = 0.91f,
                baseRate = 0.99f,
                volume = 0.86f,
                isRadioComms = false
            )
            else -> CharacterVoiceProfile(
                role = VoiceCastRole.STREET_FEMALE,
                basePitch = 1.06f,
                baseRate = 1.01f,
                volume = 0.86f,
                isRadioComms = false
            )
        }
    }

    companion object {
        fun parseScriptBeats(rawText: String, includeNarration: Boolean = true): List<SpeechBeat> {
            val normalized = rawText
                .replace("“", "\"")
                .replace("”", "\"")
                .replace("\r", "")
                .trim()
            if (normalized.isEmpty()) return emptyList()

            val hasQuotes = normalized.contains('"')
            if (!hasQuotes) {
                return splitIntoEmotionalSentences(normalized, isQuote = true)
            }

            val result = mutableListOf<SpeechBeat>()
            val quoteRegex = Regex("\"([^\"]+)\"")
            var cursor = 0
            for (match in quoteRegex.findAll(normalized)) {
                val narrationBefore = normalized.substring(cursor, match.range.first)
                    .replace("\n", " ")
                    .trim()
                if (includeNarration && narrationBefore.length > 2) {
                    result.addAll(splitIntoEmotionalSentences(narrationBefore, isQuote = false))
                }
                val quoted = match.groupValues[1].trim()
                if (quoted.isNotEmpty()) {
                    result.addAll(splitIntoEmotionalSentences(quoted, isQuote = true))
                }
                cursor = match.range.last + 1
            }

            if (cursor < normalized.length) {
                val trailing = normalized.substring(cursor).replace("\n", " ").trim()
                if (includeNarration && trailing.length > 2) {
                    result.addAll(splitIntoEmotionalSentences(trailing, isQuote = false))
                }
            }

            return if (result.isEmpty()) {
                splitIntoEmotionalSentences(normalized.replace("\"", ""), isQuote = true)
            } else {
                result
            }
        }

        private fun splitIntoEmotionalSentences(text: String, isQuote: Boolean): List<SpeechBeat> {
            val clean = text.replace(Regex("\\s+"), " ").trim()
            if (clean.isEmpty()) return emptyList()

            val parts = clean.split(Regex("(?<=[.!?…])\\s+"))
            return parts.mapNotNull { part ->
                val p = part.trim()
                if (p.isEmpty()) return@mapNotNull null

                val pause = when {
                    p.endsWith("...") || p.endsWith("…") -> 340L
                    p.endsWith("!") -> 220L
                    p.endsWith("?") -> 260L
                    else -> 180L
                }
                val pitchDelta = when {
                    p.endsWith("?") -> 0.04f
                    p.endsWith("!") -> 0.03f
                    p.contains("whisper", ignoreCase = true) || p.startsWith("...") -> -0.04f
                    else -> 0f
                }
                val rateDelta = when {
                    p.endsWith("!") -> 0.04f
                    p.startsWith("...") || p.endsWith("...") -> -0.05f
                    else -> 0f
                }

                SpeechBeat(
                    text = p.replace("—", ", "),
                    isDialogueQuote = isQuote,
                    pauseAfterMs = pause,
                    pitchOffset = pitchDelta,
                    rateOffset = rateDelta
                )
            }
        }
    }
}
