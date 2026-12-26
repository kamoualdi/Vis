package com.vis.morsetorche.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VoiceLanguage(val bcp47: String, val label: String) {
    FRENCH("fr-FR", "Français (FR)"),
    ARABIC_MA("ar-MA", "العربية (المغرب)"),
    ARABIC_SA("ar-SA", "العربية (فصحى)")
}

data class VoiceState(
    val isAvailable: Boolean = true,
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val finalTranscript: String = "",
    val rmsDb: Float = 0f,
    val statusMessage: String = "Appuyez sur le micro pour dicter",
    val errorMessage: String? = null
)

class VoiceTranscriber(
    private val context: Context,
    private val onFinalResult: (String) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow(
        VoiceState(
            isAvailable = SpeechRecognizer.isRecognitionAvailable(context),
            statusMessage = if (SpeechRecognizer.isRecognitionAvailable(context)) {
                "Prêt pour la reconnaissance vocale"
            } else {
                "Service de reconnaissance vocale indisponible sur cet appareil"
            }
        )
    )
    val state: StateFlow<VoiceState> = _state.asStateFlow()

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = _state.value.copy(
                isAvailable = false,
                errorMessage = "Aucun service de reconnaissance vocale détecté (vérifiez Google Speech Services)."
            )
            return null
        }

        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _state.value = _state.value.copy(
                            isListening = true,
                            errorMessage = null,
                            statusMessage = "Parlez maintenant…"
                        )
                    }

                    override fun onBeginningOfSpeech() {
                        _state.value = _state.value.copy(statusMessage = "Écoute en cours…")
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        _state.value = _state.value.copy(rmsDb = rmsdB.coerceIn(0f, 12f))
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _state.value = _state.value.copy(
                            isListening = false,
                            rmsDb = 0f,
                            statusMessage = "Transcription en cours…"
                        )
                    }

                    override fun onError(error: Int) {
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Erreur d'enregistrement audio"
                            SpeechRecognizer.ERROR_CLIENT -> "Erreur interne du client vocal"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permission microphone requise"
                            SpeechRecognizer.ERROR_NETWORK -> "Erreur réseau pour la reconnaissance vocale"
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Délai réseau dépassé"
                            SpeechRecognizer.ERROR_NO_MATCH -> "Aucune parole reconnue, réessayez"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Service vocal occupé, réessayez"
                            SpeechRecognizer.ERROR_SERVER -> "Erreur du serveur vocal"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Aucune parole détectée"
                            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "Langue non prise en charge sur cet appareil"
                            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Pack de langue indisponible"
                            else -> "Erreur de reconnaissance vocale ($error)"
                        }
                        _state.value = _state.value.copy(
                            isListening = false,
                            rmsDb = 0f,
                            errorMessage = msg,
                            statusMessage = msg
                        )
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull().orEmpty().trim()
                        _state.value = _state.value.copy(
                            isListening = false,
                            rmsDb = 0f,
                            partialTranscript = "",
                            finalTranscript = text,
                            errorMessage = null,
                            statusMessage = if (text.isNotEmpty()) {
                                "Texte transcrit avec succès"
                            } else {
                                "Aucun texte reconnu"
                            }
                        )
                        if (text.isNotEmpty()) {
                            onFinalResult(text)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val partial = matches?.firstOrNull().orEmpty()
                        if (partial.isNotEmpty()) {
                            _state.value = _state.value.copy(partialTranscript = partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
        return speechRecognizer
    }

    fun startListening(language: VoiceLanguage) {
        val recognizer = ensureRecognizer() ?: return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.bcp47)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        _state.value = _state.value.copy(
            isListening = true,
            partialTranscript = "",
            errorMessage = null,
            statusMessage = "Initialisation du micro (${language.label})…"
        )
        recognizer.startListening(intent)
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _state.value = _state.value.copy(
            isListening = false,
            rmsDb = 0f,
            statusMessage = "Écoute arrêtée"
        )
    }

    fun release() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }
}
