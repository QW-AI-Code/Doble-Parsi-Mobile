/*
 * Doble Parsi V1.3.0 - JVM unit tests
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 */
package com.qwaicode.dobleparsi

import com.qwaicode.dobleparsi.captions.CaptionTrack
import com.qwaicode.dobleparsi.captions.Cue
import com.qwaicode.dobleparsi.captions.CueTiming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class CueTimingTest {

    private fun assertNoOverlap(cues: List<Cue>) {
        for (i in 0 until cues.size - 1) {
            assertTrue("cue $i ends after cue ${i + 1} starts: $cues", cues[i].end <= cues[i + 1].start)
        }
        for (cue in cues) {
            assertTrue("negative start: $cue", cue.start >= 0)
            assertTrue("empty cue: $cue", cue.end > cue.start)
        }
    }

    @Test
    fun openingCuesClampedToZeroNoLongerOverlap() {
        val cues = listOf(
            Cue(300, 1000, "a"),
            Cue(900, 1600, "b"),
            Cue(1100, 1900, "c"),
            Cue(4000, 5000, "d")
        )
        val out = CueTiming.arrange(cues, 1200)
        assertEquals(listOf("a", "b", "c", "d"), out.map { it.text })
        assertNoOverlap(out)
        assertEquals(0L, out[0].start)
        // Opening cues keep a readable length instead of collapsing to 200 ms.
        assertTrue(out[1].end - out[1].start >= 700)
        assertTrue(out[2].end - out[2].start >= 700)
        assertEquals(2800L, out[3].start)
    }

    @Test
    fun ordinaryOverlapTrimsThePreviousCue() {
        val out = CueTiming.arrange(listOf(Cue(2000, 2700, "x"), Cue(2500, 3200, "y")), 0)
        assertEquals(Cue(2000, 2460, "x"), out[0])
        assertEquals(Cue(2500, 3200, "y"), out[1])
    }

    @Test
    fun aCueThatWouldBecomeUnreadablePushesTheNextOne() {
        val out = CueTiming.arrange(listOf(Cue(2000, 2700, "x"), Cue(2100, 2800, "y")), 0)
        assertEquals(Cue(2000, 2200, "x"), out[0])
        assertEquals(2240L, out[1].start)
        assertNoOverlap(out)
    }

    @Test
    fun randomTracksNeverOverlap() {
        val random = Random(1234)
        repeat(300) {
            val list = ArrayList<Cue>()
            var at = random.nextInt(2000).toLong()
            repeat(1 + random.nextInt(25)) { index ->
                val length = 100L + random.nextInt(3000)
                list.add(Cue(at, at + length, "t$index"))
                at += random.nextInt(1500)
            }
            assertNoOverlap(CueTiming.arrange(list, random.nextInt(3000).toLong()))
        }
    }

    @Test
    fun captionTrackFinalizeUsesTheSameTiming() {
        val track = CaptionTrack()
        track.push("first sentence here.", 200)
        track.push("second sentence here.", 400)
        track.push("third sentence is here.", 600)
        val out = track.finalize(1200)
        assertEquals(3, out.size)
        assertNoOverlap(out)
    }
}
