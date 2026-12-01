package fr.soustitresvoix.player

import android.graphics.Bitmap
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.text.Cue
import androidx.media3.common.util.Consumer
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.SubtitleParser
import java.util.zip.Inflater

/**
 * PGS (Blu-ray) display sets with every composition object.
 *
 * Adapted from Media3 1.11.1 PgsParser (Apache License 2.0), which keeps a
 * single bitmap per display set: a second object (a sign at the top and the
 * dialogue at the bottom, or forced text plus dialogue) overwrote the first,
 * and objects or palettes defined earlier in the same epoch were forgotten.
 * Both losses removed text from OCR preparation without any warning.
 *
 * Objects and palettes persist for the epoch, as the format specifies, and each
 * composition object becomes its own Cue, ordered from top to bottom.
 */
@UnstableApi
internal class MultiObjectPgsParser : SubtitleParser {
    private class PgsObject(val width: Int, val height: Int, val data: ByteArray, var filled: Int)
    private data class Placement(val objectId: Int, val x: Int, val y: Int,
        val cropX: Int, val cropY: Int, val cropWidth: Int, val cropHeight: Int, val cropped: Boolean)

    private val buffer = ParsableByteArray()
    private val inflated = ParsableByteArray()
    private var inflater: Inflater? = null
    private val palettes = HashMap<Int, IntArray>()
    private val objects = HashMap<Int, PgsObject>()
    private var planeWidth = 0
    private var planeHeight = 0
    private var paletteId = 0
    private var placements = emptyList<Placement>()

    override fun getCueReplacementBehavior(): Int = Format.CUE_REPLACEMENT_BEHAVIOR_REPLACE

    override fun reset() {
        palettes.clear(); objects.clear(); placements = emptyList(); planeWidth = 0; planeHeight = 0; paletteId = 0
    }

    override fun parse(data: ByteArray, offset: Int, length: Int, outputOptions: SubtitleParser.OutputOptions,
        output: Consumer<CuesWithTiming>) {
        buffer.reset(data, offset + length)
        buffer.position = offset
        val decompressor = inflater ?: Inflater().also { inflater = it }
        if (Util.maybeInflate(buffer, inflated, decompressor)) buffer.reset(inflated.data, inflated.limit())
        val cues = ArrayList<Cue>()
        while (buffer.bytesLeft() >= 3) {
            val type = buffer.readUnsignedByte()
            val sectionLength = buffer.readUnsignedShort()
            val next = buffer.position + sectionLength
            if (next > buffer.limit()) { buffer.position = buffer.limit(); break }
            when (type) {
                PALETTE -> parsePalette(sectionLength)
                OBJECT -> parseObject(sectionLength)
                COMPOSITION -> parseComposition(sectionLength)
                END -> { cues += build(); placements = emptyList() }
            }
            buffer.position = next
        }
        output.accept(CuesWithTiming(cues, C.TIME_UNSET, C.TIME_UNSET))
    }

    private fun parsePalette(sectionLength: Int) {
        if (sectionLength % 5 != 2) return
        val id = buffer.readUnsignedByte()
        buffer.skipBytes(1) // Version.
        val colors = palettes.getOrPut(id) { IntArray(256) }
        repeat(sectionLength / 5) {
            val index = buffer.readUnsignedByte()
            val y = buffer.readUnsignedByte()
            val cr = buffer.readUnsignedByte()
            val cb = buffer.readUnsignedByte()
            val a = buffer.readUnsignedByte()
            val r = (y + 1.40200 * (cr - 128)).toInt()
            val g = (y - 0.34414 * (cb - 128) - 0.71414 * (cr - 128)).toInt()
            val b = (y + 1.77200 * (cb - 128)).toInt()
            colors[index] = (a shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
        }
    }

    private fun parseObject(sectionLength: Int) {
        if (sectionLength < 4) return
        val id = buffer.readUnsignedShort()
        buffer.skipBytes(1) // Version.
        val first = buffer.readUnsignedByte() and 0x80 != 0
        var remaining = sectionLength - 4
        if (first) {
            if (remaining < 7) return
            val total = buffer.readUnsignedInt24()
            val width = buffer.readUnsignedShort()
            val height = buffer.readUnsignedShort()
            remaining -= 7
            if (total < 4 || total - 4 > MAX_OBJECT_BYTES || width == 0 || height == 0) { objects.remove(id); return }
            objects[id] = PgsObject(width, height, ByteArray(total - 4), 0)
        }
        val target = objects[id] ?: return
        val count = minOf(remaining, target.data.size - target.filled)
        if (count > 0) {
            buffer.readBytes(target.data, target.filled, count)
            target.filled += count
        }
    }

    private fun parseComposition(sectionLength: Int) {
        if (sectionLength < 11) return
        planeWidth = buffer.readUnsignedShort()
        planeHeight = buffer.readUnsignedShort()
        buffer.skipBytes(3) // Frame rate, composition number.
        val state = buffer.readUnsignedByte()
        buffer.skipBytes(1) // Palette update flag.
        paletteId = buffer.readUnsignedByte()
        val declared = buffer.readUnsignedByte()
        if (state and 0x80 != 0) { objects.clear(); palettes.clear() } // Epoch start: earlier definitions end.
        var remaining = sectionLength - 11
        // A clearing composition has no placement bytes. When a placement is
        // present despite a zero count, read it as Media3 did instead of losing it.
        val count = if (declared == 0 && remaining >= 8) 1 else declared
        val read = ArrayList<Placement>(count)
        repeat(count) {
            if (remaining < 8) return@repeat
            val objectId = buffer.readUnsignedShort()
            buffer.skipBytes(1) // Window.
            val cropped = buffer.readUnsignedByte() and 0x80 != 0
            val x = buffer.readUnsignedShort()
            val y = buffer.readUnsignedShort()
            remaining -= 8
            if (cropped && remaining >= 8) {
                val cropX = buffer.readUnsignedShort(); val cropY = buffer.readUnsignedShort()
                val cropWidth = buffer.readUnsignedShort(); val cropHeight = buffer.readUnsignedShort()
                remaining -= 8
                read += Placement(objectId, x, y, cropX, cropY, cropWidth, cropHeight, true)
            } else read += Placement(objectId, x, y, 0, 0, 0, 0, false)
        }
        placements = read
    }

    private fun build(): List<Cue> {
        val colors = palettes[paletteId] ?: return emptyList()
        if (planeWidth == 0 || planeHeight == 0) return emptyList()
        return placements.mapNotNull { placement ->
            val source = objects[placement.objectId]?.takeIf { it.filled == it.data.size } ?: return@mapNotNull null
            var bitmap = decode(source, colors) ?: return@mapNotNull null
            var x = placement.x
            var y = placement.y
            if (placement.cropped && placement.cropWidth > 0 && placement.cropHeight > 0 &&
                placement.cropX + placement.cropWidth <= bitmap.width && placement.cropY + placement.cropHeight <= bitmap.height) {
                bitmap = Bitmap.createBitmap(bitmap, placement.cropX, placement.cropY, placement.cropWidth, placement.cropHeight)
            }
            x = x.coerceIn(0, planeWidth); y = y.coerceIn(0, planeHeight)
            y to Cue.Builder()
                .setBitmap(bitmap)
                .setPosition(x.toFloat() / planeWidth)
                .setPositionAnchor(Cue.ANCHOR_TYPE_START)
                .setLine(y.toFloat() / planeHeight, Cue.LINE_TYPE_FRACTION)
                .setLineAnchor(Cue.ANCHOR_TYPE_START)
                .setSize(bitmap.width.toFloat() / planeWidth)
                .setBitmapHeight(bitmap.height.toFloat() / planeHeight)
                .build()
        }.sortedBy { it.first }.map { it.second }
    }

    /** Run-length decoding identical to Media3's; a malformed object yields no bitmap. */
    private fun decode(source: PgsObject, colors: IntArray): Bitmap? {
        val pixels = IntArray(source.width * source.height)
        val data = source.data
        var read = 0
        var index = 0
        fun next(): Int = if (read < data.size) data[read++].toInt() and 255 else -1
        while (index < pixels.size) {
            val color = next()
            if (color < 0) return null
            if (color != 0) { pixels[index++] = colors[color]; continue }
            val switches = next()
            if (switches < 0) return null
            if (switches == 0) continue // End of line.
            val run = if (switches and 0x40 == 0) switches and 0x3F else {
                val low = next(); if (low < 0) return null
                ((switches and 0x3F) shl 8) or low
            }
            val value = if (switches and 0x80 == 0) colors[0] else { val c = next(); if (c < 0) return null; colors[c] }
            val end = minOf(pixels.size, index + run)
            pixels.fill(value, index, end)
            index = end
        }
        return Bitmap.createBitmap(pixels, source.width, source.height, Bitmap.Config.ARGB_8888)
    }

    private companion object {
        const val PALETTE = 0x14
        const val OBJECT = 0x15
        const val COMPOSITION = 0x16
        const val END = 0x80
        const val MAX_OBJECT_BYTES = 16 * 1024 * 1024
    }
}
