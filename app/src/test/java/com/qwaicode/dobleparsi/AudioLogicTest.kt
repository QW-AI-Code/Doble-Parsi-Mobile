/*
 * Doble Parsi V1.3.0 - JVM unit tests
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 */
package com.qwaicode.dobleparsi

import com.qwaicode.dobleparsi.audio.FloatRingBuffer
import com.qwaicode.dobleparsi.audio.Int16StreamReader
import com.qwaicode.dobleparsi.audio.Pcm
import com.qwaicode.dobleparsi.audio.VolumeKeyBridge
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioLogicTest {

    @Test
    fun ringBufferWrapsAround() {
        val ring = FloatRingBuffer(8)
        ring.write(floatArrayOf(1f, 2f, 3f, 4f, 5f))
        val first = FloatArray(3)
        assertEquals(3, ring.read(first))
        assertArrayEquals(floatArrayOf(1f, 2f, 3f), first, 0f)
        ring.write(floatArrayOf(6f, 7f, 8f, 9f))
        assertEquals(6, ring.available)
        val rest = FloatArray(6)
        assertEquals(6, ring.read(rest))
        assertArrayEquals(floatArrayOf(4f, 5f, 6f, 7f, 8f, 9f), rest, 0f)
    }

    @Test
    fun ringBufferDropsTheOldestOnOverflow() {
        val ring = FloatRingBuffer(8)
        ring.write(floatArrayOf(1f, 2f, 3f, 4f), max = 4)
        val dropped = ring.write(floatArrayOf(5f, 6f), max = 4)
        assertEquals(2, dropped)
        val out = FloatArray(4)
        ring.read(out)
        assertArrayEquals(floatArrayOf(3f, 4f, 5f, 6f), out, 0f)
    }

    @Test
    fun readingMoreThanAvailablePadsWithSilence() {
        val ring = FloatRingBuffer(8)
        ring.write(floatArrayOf(0.5f))
        val out = floatArrayOf(9f, 9f, 9f)
        assertEquals(1, ring.read(out))
        assertArrayEquals(floatArrayOf(0.5f, 0f, 0f), out, 0f)
    }

    @Test
    fun oddByteIsCarriedToTheNextChunk() {
        val reader = Int16StreamReader()
        assertEquals(0, reader.push(byteArrayOf(0x01)).size)
        val out = reader.push(byteArrayOf(0x00, 0xFF.toByte(), 0x7F))
        assertEquals(2, out.size)
        assertEquals(1f / 32768f, out[0], 1e-7f)
        assertEquals(32767f / 32768f, out[1], 1e-7f)
    }

    @Test
    fun floatToShortClampsAndSilencesNaN() {
        val target = ShortArray(4)
        Pcm.floatToShort(floatArrayOf(2f, -2f, Float.NaN, 0.5f), 4, target)
        assertEquals(32767.toShort(), target[0])
        assertEquals((-32768).toShort(), target[1])
        assertEquals(0.toShort(), target[2])
        assertEquals(16384.toShort(), target[3])
    }

    @Test
    fun volumeKeyPressesAreTellableFromResets() {
        // muted original (0), one key press up
        assertTrue(VolumeKeyBridge.isKeyPress(previous = 0, current = 1, expected = 0))
        assertTrue(VolumeKeyBridge.isKeyPress(previous = -1, current = 1, expected = 0))
        assertTrue(VolumeKeyBridge.isKeyPress(previous = 3, current = 2, expected = 5))
        // our own write
        assertFalse(VolumeKeyBridge.isKeyPress(previous = 4, current = 0, expected = 0))
        // a player / Bluetooth jumping the volume is not a key press
        assertFalse(VolumeKeyBridge.isKeyPress(previous = 0, current = 10, expected = 0))
        assertFalse(VolumeKeyBridge.isKeyPress(previous = -1, current = 3, expected = -1))
    }
}
