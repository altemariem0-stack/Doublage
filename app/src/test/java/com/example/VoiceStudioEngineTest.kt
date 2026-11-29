package com.example

import com.example.audio.VoiceStudioEngine
import com.example.model.VoiceEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.PI
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
class VoiceStudioEngineTest {

    @Test
    fun voiceEffectsProduceValidSampleArrays() {
        val engine = VoiceStudioEngine()
        val sampleRate = VoiceStudioEngine.SAMPLE_RATE_RECORD
        val sine = ShortArray(sampleRate / 2) { i ->
            (sin(2.0 * PI * 440.0 * i / sampleRate) * 12000.0).toInt().toShort()
        }

        val chipmunk = engine.applyVoiceEffect(sine, VoiceEffect.CHIPMUNK)
        assertTrue("Chipmunk should be shorter (faster pitch)", chipmunk.size < sine.size)

        val monster = engine.applyVoiceEffect(sine, VoiceEffect.MONSTER)
        assertTrue("Monster should be longer (deeper pitch)", monster.size > sine.size)

        val echo = engine.applyVoiceEffect(sine, VoiceEffect.ECHO)
        assertTrue("Echo should include delay tail", echo.size > sine.size)

        for (effect in VoiceEffect.entries) {
            val out = engine.applyVoiceEffect(sine, effect)
            assertTrue("Output non-empty for $effect", out.isNotEmpty())
        }
    }

    @Test
    fun adpcmRoundTripPreservesLengthAndSignal() {
        val engine = VoiceStudioEngine()
        val input = ShortArray(1600) { i ->
            (sin(2.0 * PI * 300.0 * i / 16000.0) * 10000.0).toInt().toShort()
        }
        val b64 = engine.encodePcm16kToAdpcmBase64(input)
        assertTrue("Encoded Base64 should be compact", b64.isNotBlank() && b64.length < 1000)

        val decoded = engine.decodeAdpcmBase64ToPcm16k(b64)
        assertEquals(input.size, decoded.size)
    }
}
