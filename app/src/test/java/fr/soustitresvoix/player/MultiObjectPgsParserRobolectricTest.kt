package fr.soustitresvoix.player

import androidx.media3.common.util.Consumer
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.extractor.text.pgs.PgsParser
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Synthetic Blu-ray display sets; no disc content is used. */
@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultiObjectPgsParserRobolectricTest {
    private fun segment(out: ByteArrayOutputStream, type: Int, body: ByteArray) {
        out.write(type); out.write(body.size shr 8); out.write(body.size and 255); out.write(body)
    }
    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }
    private fun short(value: Int) = intArrayOf(value shr 8, value and 255)

    private fun composition(state: Int, vararg placements: Triple<Int, Int, Int>): ByteArray =
        bytes(*short(1920), *short(1080), 0x10, *short(0), state, 0, 0, placements.size,
            *placements.flatMap { (id, x, y) -> (short(id).toList() + listOf(0, 0) + short(x).toList() + short(y).toList()) }.toIntArray())

    private fun palette() = bytes(0, 0, 1, 235, 128, 128, 255)
    private fun objectData(id: Int): ByteArray {
        val rle = intArrayOf(1, 1, 0, 0) // Two opaque pixels, then end of line.
        return bytes(*short(id), 0, 0xC0, 0, 0, 4 + rle.size, *short(2), *short(1), *rle)
    }

    private fun parse(parser: SubtitleParser, data: ByteArray): CuesWithTiming {
        var result: CuesWithTiming? = null
        parser.parse(data, 0, data.size, SubtitleParser.OutputOptions.allCues(), Consumer { result = it })
        return requireNotNull(result)
    }

    @Test fun everyCompositionObjectBecomesACueFromTopToBottom() {
        val display = ByteArrayOutputStream().apply {
            segment(this, 0x16, composition(0x80, Triple(0, 100, 900), Triple(1, 100, 50)))
            segment(this, 0x14, palette())
            segment(this, 0x15, objectData(0))
            segment(this, 0x15, objectData(1))
            segment(this, 0x80, ByteArray(0))
        }.toByteArray()
        val cues = parse(MultiObjectPgsParser(), display).cues
        assertEquals(2, cues.size)
        cues.forEach { assertNotNull(it.bitmap) }
        assertEquals(50f / 1080, cues[0].line, 1e-6f)
        assertEquals(900f / 1080, cues[1].line, 1e-6f)
        // Media3's own parser keeps a single bitmap for the same display set.
        assertEquals(1, parse(PgsParser(), display).cues.size)
    }

    @Test fun aPlacementWrittenDespiteAZeroCountIsStillRead() {
        val display = ByteArrayOutputStream().apply {
            segment(this, 0x14, palette())
            segment(this, 0x15, objectData(0))
            segment(this, 0x16, bytes(*short(1920), *short(1080), 0x10, 0, 0, 0, 0, 0, 0, *short(0), 0, 0, *short(0), *short(0)))
            segment(this, 0x80, ByteArray(0))
        }.toByteArray()
        assertEquals(1, parse(MultiObjectPgsParser(), display).cues.size)
    }

    @Test fun objectsDefinedEarlierInTheEpochAreReused() {
        val parser = MultiObjectPgsParser()
        val first = ByteArrayOutputStream().apply {
            segment(this, 0x16, composition(0x80, Triple(0, 10, 10)))
            segment(this, 0x14, palette())
            segment(this, 0x15, objectData(0))
            segment(this, 0x80, ByteArray(0))
        }.toByteArray()
        assertEquals(1, parse(parser, first).cues.size)
        val normal = ByteArrayOutputStream().apply {
            segment(this, 0x16, composition(0x00, Triple(0, 10, 500)))
            segment(this, 0x80, ByteArray(0))
        }.toByteArray()
        assertEquals(1, parse(parser, normal).cues.size)
        val clear = ByteArrayOutputStream().apply {
            segment(this, 0x16, composition(0x00))
            segment(this, 0x80, ByteArray(0))
        }.toByteArray()
        assertEquals(0, parse(parser, clear).cues.size)
    }
}
