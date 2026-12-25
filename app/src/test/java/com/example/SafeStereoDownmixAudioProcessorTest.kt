package com.example

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessingPipeline
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.ui.screens.SafeStereoDownmixAudioProcessor
import com.google.common.collect.ImmutableList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

@OptIn(UnstableApi::class)
class SafeStereoDownmixAudioProcessorTest {

    @Test
    fun monoAndStereoPassThroughInactiveWithoutThrowing() {
        val processor = SafeStereoDownmixAudioProcessor()
        val pipeline = AudioProcessingPipeline(ImmutableList.of<AudioProcessor>(processor))

        val monoIn = AudioProcessor.AudioFormat(48_000, 1, C.ENCODING_PCM_16BIT)
        val monoOut = pipeline.configure(monoIn)
        pipeline.flush()
        assertEquals(monoIn, monoOut)
        assertFalse(pipeline.isOperational)

        val stereoIn = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)
        val stereoOut = pipeline.configure(stereoIn)
        pipeline.flush()
        assertEquals(stereoIn, stereoOut)
        assertFalse(pipeline.isOperational)

        val floatIn = AudioProcessor.AudioFormat(48_000, 6, C.ENCODING_PCM_FLOAT)
        val floatOut = pipeline.configure(floatIn)
        pipeline.flush()
        assertEquals(floatIn, floatOut)
        assertFalse(pipeline.isOperational)
    }

    @Test
    fun surround51DownmixesCleanlyToStereoPcm16() {
        val processor = SafeStereoDownmixAudioProcessor()
        val pipeline = AudioProcessingPipeline(ImmutableList.of<AudioProcessor>(processor))

        val inFormat = AudioProcessor.AudioFormat(48_000, 6, C.ENCODING_PCM_16BIT)
        val outFormat = pipeline.configure(inFormat)
        pipeline.flush()

        assertTrue(pipeline.isOperational)
        assertEquals(2, outFormat.channelCount)
        assertEquals(48_000, outFormat.sampleRate)
        assertEquals(C.ENCODING_PCM_16BIT, outFormat.encoding)

        // 2 frames of 6ch 16-bit PCM (FL=10000, FR=2000, C=4000, LFE=0, BL=0, BR=0)
        val input = ByteBuffer.allocateDirect(2 * 6 * 2).order(ByteOrder.nativeOrder())
        repeat(2) {
            input.putShort(10_000)
            input.putShort(2_000)
            input.putShort(4_000)
            input.putShort(0)
            input.putShort(0)
            input.putShort(0)
        }
        input.flip()

        pipeline.queueInput(input)
        val output = pipeline.output
        assertEquals(2 * 2 * 2, output.remaining())
        val left = output.short.toInt()
        val right = output.short.toInt()
        // Expected: L = 10000*0.55 + 4000*0.39 = 7060; R = 2000*0.55 + 4000*0.39 = 2660
        assertEquals(7060, left)
        assertEquals(2660, right)
    }

    @Test
    fun switchingFromSurroundBackToStereoWorksCleanly() {
        val processor = SafeStereoDownmixAudioProcessor()
        val pipeline = AudioProcessingPipeline(ImmutableList.of<AudioProcessor>(processor))

        val surroundOut = pipeline.configure(AudioProcessor.AudioFormat(48_000, 8, C.ENCODING_PCM_16BIT))
        pipeline.flush()
        assertTrue(pipeline.isOperational)
        assertEquals(2, surroundOut.channelCount)

        val stereoIn = AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_16BIT)
        val stereoOut = pipeline.configure(stereoIn)
        pipeline.flush()
        assertFalse(pipeline.isOperational)
        assertEquals(stereoIn, stereoOut)
    }
}
