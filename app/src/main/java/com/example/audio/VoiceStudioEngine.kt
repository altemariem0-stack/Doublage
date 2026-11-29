package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Base64
import com.example.model.VoiceEffect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real Android AudioRecord + DSP Voice Effect Processor + IMA-ADPCM Compressor + AudioTrack Player.
 */
class VoiceStudioEngine {
    companion object {
        const val SAMPLE_RATE_RECORD = 16000
        const val SAMPLE_RATE_ADPCM = 8000
        private const val MAX_RECORD_SECONDS = 12

        // IMA-ADPCM step table and index adjustments
        private val IMA_INDEX_TABLE = intArrayOf(
            -1, -1, -1, -1, 2, 4, 6, 8,
            -1, -1, -1, -1, 2, 4, 6, 8
        )
        private val IMA_STEP_TABLE = intArrayOf(
            7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31,
            34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143,
            157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658,
            724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024,
            3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899,
            15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767
        )
    }

    private val _liveAmplitude = MutableStateFlow(0f)
    val liveAmplitude: StateFlow<Float> = _liveAmplitude.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    @Volatile
    private var stopRecordingFlag = false

    @Volatile
    private var stopPlaybackFlag = false

    @SuppressLint("MissingPermission")
    suspend fun recordClip(noiseGateEnabled: Boolean): ShortArray = withContext(Dispatchers.IO) {
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE_RECORD,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE_RECORD,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2
        )

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            throw IllegalStateException("Microphone initialization failed")
        }

        val collected = ArrayList<Short>(SAMPLE_RATE_RECORD * 4)
        val buffer = ShortArray(minBuf / 2)
        val maxSamples = SAMPLE_RATE_RECORD * MAX_RECORD_SECONDS

        stopRecordingFlag = false
        _isRecording.value = true
        _liveAmplitude.value = 0f

        try {
            recorder.startRecording()
            while (currentCoroutineContext().isActive && !stopRecordingFlag && collected.size < maxSamples) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val s = buffer[i].toDouble()
                        sumSq += s * s
                    }
                    val rms = sqrt(sumSq / read) / 32768.0
                    val normAmp = (rms * 4.2).toFloat().coerceIn(0f, 1f)
                    _liveAmplitude.value = normAmp

                    // Simple noise gate when enabled
                    val gateThreshold = if (noiseGateEnabled) 260 else 0
                    for (i in 0 until read) {
                        val sample = buffer[i]
                        if (abs(sample.toInt()) < gateThreshold) {
                            collected.add((sample / 4).toShort())
                        } else {
                            collected.add(sample)
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } finally {
            try {
                if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    recorder.stop()
                }
            } catch (_: Exception) { }
            recorder.release()
            _isRecording.value = false
            _liveAmplitude.value = 0f
        }

        if (collected.isEmpty()) ShortArray(0) else collected.toShortArray()
    }

    fun stopRecording() {
        stopRecordingFlag = true
    }

    fun stopPlayback() {
        stopPlaybackFlag = true
    }

    suspend fun playProcessedClip(
        pcm16k: ShortArray,
        effect: VoiceEffect,
        onProgress: (Float) -> Unit = {}
    ) = withContext(Dispatchers.IO) {
        if (pcm16k.isEmpty()) return@withContext
        val processed = applyVoiceEffect(pcm16k, effect)
        if (processed.isEmpty()) return@withContext

        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE_RECORD,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE_RECORD)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        stopPlaybackFlag = false
        _isPlaying.value = true

        try {
            track.play()
            val chunkSize = 1024
            var offset = 0
            while (currentCoroutineContext().isActive && !stopPlaybackFlag && offset < processed.size) {
                val count = min(chunkSize, processed.size - offset)
                track.write(processed, offset, count)

                var sumSq = 0.0
                for (i in offset until offset + count) {
                    val s = processed[i].toDouble()
                    sumSq += s * s
                }
                val rms = sqrt(sumSq / count) / 32768.0
                _liveAmplitude.value = (rms * 4.5).toFloat().coerceIn(0f, 1f)
                onProgress((offset + count).toFloat() / processed.size.toFloat())
                offset += count
            }
            // Wait briefly for hardware buffer drain if not stopped
            if (!stopPlaybackFlag) {
                delay(120)
            }
        } catch (e: CancellationException) {
            throw e
        } finally {
            try {
                track.stop()
            } catch (_: Exception) { }
            track.release()
            _isPlaying.value = false
            _liveAmplitude.value = 0f
            onProgress(1f)
        }
    }

    fun applyVoiceEffect(input: ShortArray, effect: VoiceEffect): ShortArray {
        if (input.isEmpty()) return input
        return when (effect) {
            VoiceEffect.NORMAL -> normalizeGain(input, 1.15f)
            VoiceEffect.CHIPMUNK -> normalizeGain(resampleLinear(input, 1.48f), 1.1f)
            VoiceEffect.MONSTER -> {
                val pitched = resampleLinear(input, 0.72f)
                // Add subtle growl saturation
                ShortArray(pitched.size) { i ->
                    val v = pitched[i] * 1.35f
                    val saturated = (v / (1f + abs(v) / 26000f))
                    saturated.roundToInt().coerceIn(-32767, 32767).toShort()
                }
            }
            VoiceEffect.ROBOT -> {
                val out = ShortArray(input.size)
                val modFreq = 68.0
                val delaySamples = 95
                for (i in input.indices) {
                    val carrier = sin(2.0 * PI * modFreq * i / SAMPLE_RATE_RECORD)
                    val dry = input[i].toDouble()
                    val delayed = if (i >= delaySamples) input[i - delaySamples].toDouble() * 0.45 else 0.0
                    val mixed = (dry * (0.4 + 0.6 * carrier)) + delayed
                    out[i] = mixed.roundToInt().coerceIn(-32767, 32767).toShort()
                }
                normalizeGain(out, 1.15f)
            }
            VoiceEffect.ECHO -> {
                val tap1 = (SAMPLE_RATE_RECORD * 0.18).toInt()
                val tap2 = (SAMPLE_RATE_RECORD * 0.36).toInt()
                val out = ShortArray(input.size + tap2)
                for (i in out.indices) {
                    var sum = if (i < input.size) input[i].toDouble() else 0.0
                    if (i >= tap1 && i - tap1 < input.size) sum += input[i - tap1] * 0.52
                    if (i >= tap2 && i - tap2 < input.size) sum += input[i - tap2] * 0.28
                    out[i] = sum.roundToInt().coerceIn(-32767, 32767).toShort()
                }
                normalizeGain(out, 1.0f)
            }
            VoiceEffect.PHONE -> {
                // Simple 1-pole high-pass + low-pass bandpass + crisp lo-fi crunch
                val out = ShortArray(input.size)
                var prevIn = 0.0
                var hp = 0.0
                var lp = 0.0
                for (i in input.indices) {
                    val x = input[i].toDouble()
                    hp = 0.85 * (hp + x - prevIn)
                    prevIn = x
                    lp = lp + 0.42 * (hp - lp)
                    // Slight quantization grit
                    val grit = ((lp / 512.0).roundToInt() * 512).toDouble()
                    out[i] = (grit * 1.45).roundToInt().coerceIn(-32767, 32767).toShort()
                }
                out
            }
        }
    }

    private fun resampleLinear(input: ShortArray, speedFactor: Float): ShortArray {
        val outLen = max(1, (input.size / speedFactor).toInt())
        val out = ShortArray(outLen)
        for (i in 0 until outLen) {
            val srcPos = i * speedFactor
            val idx0 = srcPos.toInt().coerceIn(0, input.lastIndex)
            val idx1 = (idx0 + 1).coerceIn(0, input.lastIndex)
            val frac = srcPos - idx0
            val val0 = input[idx0].toFloat()
            val val1 = input[idx1].toFloat()
            out[i] = (val0 + (val1 - val0) * frac).roundToInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun normalizeGain(input: ShortArray, boost: Float): ShortArray {
        var peak = 1
        for (s in input) {
            val a = abs(s.toInt())
            if (a > peak) peak = a
        }
        val targetScale = min(3.2f, (26000f / peak) * boost).coerceAtLeast(1f)
        return ShortArray(input.size) { i ->
            (input[i] * targetScale).roundToInt().coerceIn(-32767, 32767).toShort()
        }
    }

    /**
     * Downsamples 16kHz PCM -> 8kHz IMA-ADPCM Base64 (~4 KB/sec) so takes fit comfortably in Firestore.
     */
    fun encodePcm16kToAdpcmBase64(pcm16k: ShortArray): String {
        if (pcm16k.isEmpty()) return ""
        val pcm8k = ShortArray(max(1, pcm16k.size / 2)) { i ->
            pcm16k[(i * 2).coerceIn(0, pcm16k.lastIndex)]
        }
        val out = ByteArrayOutputStream(pcm8k.size / 2 + 8)
        var predictor = 0
        var stepIndex = 0
        var packedByte = 0
        var highNibble = false

        for (sample in pcm8k) {
            var step = IMA_STEP_TABLE[stepIndex]
            var diff = sample.toInt() - predictor
            var nibble = 0
            if (diff < 0) {
                nibble = 8
                diff = -diff
            }
            if (diff >= step) {
                nibble = nibble or 4
                diff -= step
            }
            step = step shr 1
            if (diff >= step) {
                nibble = nibble or 2
                diff -= step
            }
            step = step shr 1
            if (diff >= step) {
                nibble = nibble or 1
            }

            // Reconstruct predictor
            step = IMA_STEP_TABLE[stepIndex]
            var diffQ = step shr 3
            if ((nibble and 4) != 0) diffQ += step
            if ((nibble and 2) != 0) diffQ += step shr 1
            if ((nibble and 1) != 0) diffQ += step shr 2
            predictor = if ((nibble and 8) != 0) predictor - diffQ else predictor + diffQ
            predictor = predictor.coerceIn(-32768, 32767)

            stepIndex = (stepIndex + IMA_INDEX_TABLE[nibble]).coerceIn(0, 88)

            if (!highNibble) {
                packedByte = nibble and 0x0F
                highNibble = true
            } else {
                packedByte = packedByte or ((nibble and 0x0F) shl 4)
                out.write(packedByte)
                highNibble = false
            }
        }
        if (highNibble) {
            out.write(packedByte)
        }
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    /**
     * Decodes 8kHz IMA-ADPCM Base64 back to 16kHz PCM ShortArray for AudioTrack + DSP playback.
     */
    fun decodeAdpcmBase64ToPcm16k(b64: String): ShortArray {
        if (b64.isBlank()) return ShortArray(0)
        val bytes = try {
            Base64.decode(b64, Base64.DEFAULT)
        } catch (_: Exception) {
            return ShortArray(0)
        }
        if (bytes.isEmpty()) return ShortArray(0)

        val pcm8k = ShortArray(bytes.size * 2)
        var predictor = 0
        var stepIndex = 0
        var outIdx = 0

        for (byteVal in bytes) {
            val unsigned = byteVal.toInt() and 0xFF
            for (shift in intArrayOf(0, 4)) {
                val nibble = (unsigned shr shift) and 0x0F
                val step = IMA_STEP_TABLE[stepIndex]
                var diffQ = step shr 3
                if ((nibble and 4) != 0) diffQ += step
                if ((nibble and 2) != 0) diffQ += step shr 1
                if ((nibble and 1) != 0) diffQ += step shr 2
                predictor = if ((nibble and 8) != 0) predictor - diffQ else predictor + diffQ
                predictor = predictor.coerceIn(-32768, 32767)
                stepIndex = (stepIndex + IMA_INDEX_TABLE[nibble]).coerceIn(0, 88)
                pcm8k[outIdx++] = predictor.toShort()
            }
        }

        // Upsample 8kHz -> 16kHz with linear interpolation
        val pcm16k = ShortArray(pcm8k.size * 2)
        for (i in pcm8k.indices) {
            val cur = pcm8k[i].toInt()
            val next = if (i + 1 < pcm8k.size) pcm8k[i + 1].toInt() else cur
            pcm16k[i * 2] = cur.toShort()
            pcm16k[i * 2 + 1] = ((cur + next) / 2).toShort()
        }
        return pcm16k
    }
}
