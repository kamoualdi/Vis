package com.vis.morsetorche.torch

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.vis.morsetorche.morse.MorseToken

data class TorchState(
    val hasFlashHardware: Boolean = false,
    val isTransmitting: Boolean = false,
    val isTorchOn: Boolean = false,
    val currentTokenIndex: Int = -1,
    val progress: Float = 0f,
    val statusMessage: String = "Prêt à diffuser"
)

class MorseTorchController(context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var transmitJob: Job? = null
    private var toneGenerator: ToneGenerator? = null

    private val flashCameraId: String? = findFlashCameraId()

    private val _state = MutableStateFlow(
        TorchState(
            hasFlashHardware = flashCameraId != null,
            statusMessage = if (flashCameraId != null) {
                "Torche détectée et prête"
            } else {
                "Aucun flash détecté — mode simulation écran actif"
            }
        )
    )
    val state: StateFlow<TorchState> = _state.asStateFlow()

    private fun findFlashCameraId(): String? {
        return try {
            cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun setTorch(on: Boolean) {
        if (flashCameraId != null) {
            try {
                cameraManager.setTorchMode(flashCameraId, on)
            } catch (_: Exception) {
                // Ignore if camera is temporarily unavailable; visual indicator still updates
            }
        }
        _state.value = _state.value.copy(isTorchOn = on)
    }

    private fun startBeep(enabled: Boolean) {
        if (!enabled) return
        try {
            if (toneGenerator == null) {
                toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            }
            toneGenerator?.startTone(ToneGenerator.TONE_DTMF_1)
        } catch (_: Exception) {
            // Audio optional
        }
    }

    private fun stopBeep() {
        try {
            toneGenerator?.stopTone()
        } catch (_: Exception) {
            // Ignore
        }
    }

    fun startTransmission(
        tokens: List<MorseToken>,
        wpm: Int,
        loop: Boolean,
        beepEnabled: Boolean
    ) {
        if (tokens.isEmpty()) return
        stop()

        // Standard PARIS timing: 1 dot unit in ms = 1200 / WPM
        val unitMs = (1200L / wpm.coerceIn(5, 25))

        transmitJob = scope.launch {
            _state.value = _state.value.copy(
                isTransmitting = true,
                currentTokenIndex = 0,
                progress = 0f,
                statusMessage = "Diffusion Morse en cours ($wpm WPM)…"
            )

            try {
                do {
                    for ((index, token) in tokens.withIndex()) {
                        _state.value = _state.value.copy(
                            currentTokenIndex = index,
                            progress = (index.toFloat() / tokens.size.coerceAtLeast(1))
                        )

                        if (token.isWordSeparator) {
                            // Already waited 3 units after previous letter; add 4 more = 7 units total
                            delay(unitMs * 4)
                            continue
                        }

                        val symbols = token.morse
                        for ((sIdx, symbol) in symbols.withIndex()) {
                            val onDuration = if (symbol == '-') unitMs * 3 else unitMs
                            setTorch(true)
                            startBeep(beepEnabled)
                            delay(onDuration)
                            stopBeep()
                            setTorch(false)

                            if (sIdx < symbols.lastIndex) {
                                delay(unitMs) // Intra-character gap: 1 unit
                            }
                        }

                        if (index < tokens.lastIndex && !tokens[index + 1].isWordSeparator) {
                            delay(unitMs * 3) // Inter-character gap: 3 units
                        }
                    }

                    if (loop) {
                        delay(unitMs * 7)
                    }
                } while (loop)

                _state.value = _state.value.copy(
                    isTransmitting = false,
                    isTorchOn = false,
                    currentTokenIndex = -1,
                    progress = 1f,
                    statusMessage = "Diffusion terminée"
                )
            } finally {
                stopBeep()
                setTorch(false)
            }
        }
    }

    fun toggleManualTorch() {
        if (_state.value.isTransmitting) {
            stop()
            return
        }
        val next = !_state.value.isTorchOn
        setTorch(next)
        _state.value = _state.value.copy(
            statusMessage = if (next) "Torche allumée manuellement" else "Torche éteinte"
        )
    }

    fun stop() {
        transmitJob?.cancel()
        transmitJob = null
        stopBeep()
        setTorch(false)
        _state.value = _state.value.copy(
            isTransmitting = false,
            isTorchOn = false,
            currentTokenIndex = -1,
            progress = 0f,
            statusMessage = "Diffusion arrêtée"
        )
    }

    fun release() {
        stop()
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }
}
