package fr.soustitresvoix.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.DataReader
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.Consumer
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.DefaultExtractorInput
import androidx.media3.extractor.DiscardingTrackOutput
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleParser
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Real Media3 parsers behind the lossless repairs; all fixtures are synthetic. */
@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SubtitleRepairRobolectricTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun sidecar(text: String, mime: String = MimeTypes.APPLICATION_SUBRIP): CueAheadIndex {
        val index = CueAheadIndex()
        val factory = CueAheadFactory { track, group -> index.add(track, group) }
            .setOccurrenceListener { track, group, origins -> index.add(track, group, origins) }
        val bytes = text.toByteArray()
        factory.sidecarParsers().create(Format.Builder().setSampleMimeType(mime).build())
            .parse(bytes, 0, bytes.size, SubtitleParser.OutputOptions.allCues(), Consumer { })
        assertFalse(factory.truncated)
        assertFalse(index.truncated)
        return index
    }
    private fun texts(index: CueAheadIndex) = index.selected("external-subtitle").map { it.raw }

    @Test fun blankLineInsideASubripCueNoLongerHidesItsEnd() {
        val index = sidecar("1\n00:00:01,000 --> 00:00:02,000\nAvant.\n\nAprès la ligne vide.\n\n2\n00:00:03,000 --> 00:00:04,000\nSuivante.\n")
        assertEquals(listOf("Avant.\nAprès la ligne vide.", "Suivante."), texts(index))
    }

    @Test fun missingSeparatorKeepsTwoOccurrencesWithoutSpeakingTheTiming() {
        val index = sidecar("1\n00:00:01,000 --> 00:00:02,000\nUn.\n2\n00:00:03,000 --> 00:00:04,000\nDeux.\n")
        assertEquals(listOf("Un.", "Deux."), texts(index))
        assertEquals(3_000_000L, index.selected("external-subtitle")[1].startUs)
    }

    @Test fun angleBracketWordsSurviveAndroidHtmlButMarkupStillStyles() {
        val index = sidecar("1\n00:00:01,000 --> 00:00:02,000\n<Jean> Tu viens ? <i>Oui</i> <3\n")
        assertEquals(listOf("<Jean> Tu viens ? Oui <3"), texts(index))
    }

    @Test fun dotMillisecondsAndIndexSpacesAreRead() {
        val index = sidecar("1 \n00:00:01.500 --> 00:00:02.250\nPoint décimal.\n")
        assertEquals(listOf("Point décimal."), texts(index))
        assertEquals(1_500_000L, index.selected("external-subtitle").single().startUs)
    }

    @Test fun validFilesKeepTheirExactNativeRendering() {
        val text = "1\n00:00:01,000 --> 00:00:02,000\n<i>Bonjour</i>\n\n2\n00:00:02,000 --> 00:00:03,000\n{\\an8}Haut\n"
        val bytes = text.toByteArray()
        val native = mutableListOf<CuesWithTiming>()
        val format = Format.Builder().setSampleMimeType(MimeTypes.APPLICATION_SUBRIP).build()
        DefaultSubtitleParserFactory().create(format).parse(bytes, 0, bytes.size, SubtitleParser.OutputOptions.allCues(), Consumer { native += it })
        val repaired = mutableListOf<CuesWithTiming>()
        CueAheadFactory { _, _ -> }.sidecarParsers().create(format)
            .parse(bytes, 0, bytes.size, SubtitleParser.OutputOptions.allCues(), Consumer { repaired += it })
        assertEquals(native.map { it.startTimeUs to it.durationUs }, repaired.map { it.startTimeUs to it.durationUs })
        assertEquals(native.map { it.cues }, repaired.map { it.cues })
    }

    @Test fun webvttCommaTimestampIsNoLongerDropped() {
        val index = sidecar("WEBVTT\n\n00:00:01,000 --> 00:00:02,000\nVirgule.\n\n00:00:03.000-->00:00:04.000\nFlèche collée.\n", MimeTypes.TEXT_VTT)
        assertEquals(listOf("Virgule.", "Flèche collée."), texts(index))
    }

    @Test fun sidecarIntegrityReportsSkippedVttAndAssBlocks() {
        val vtt = File(context.cacheDir, "repair.vtt").apply { writeText("WEBVTT\n\n00:00:01.000 --> 00:00:02.000\nUn\n\n00:00:03,5 --> 00:00:04.000\nDeux\n") }
        SrtSourceIntegrity.checkSidecar(vtt, MimeTypes.TEXT_VTT, 2)
        val ass = File(context.cacheDir, "repair.ass").apply { writeText("[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n" +
            "Dialogue: 0,0:00:01.00,0:00:02.00,Default,,0,0,0,,Lu\nDialogue: 0,0:00:03.00,0:00:04.00,Default,0,0,0,,Champ manquant\n") }
        try { SrtSourceIntegrity.checkSidecar(ass, MimeTypes.TEXT_SSA, 1); fail("A skipped ASS dialogue must be reported") }
        catch (_: SrtSourceIntegrity.InvalidSource) { }
        val emptyBlock = File(context.cacheDir, "repair.srt").apply { writeText("1\n00:00:01,000 --> 00:00:02,000\n\n2\n00:00:03,000 --> 00:00:04,000\nSeule réplique.\n") }
        SrtSourceIntegrity.checkSidecar(emptyBlock, MimeTypes.APPLICATION_SUBRIP, 1)
    }

    @Test fun completeIndexOfARepairedSidecarIsCertified() {
        val file = File.createTempFile("repaired-", ".srt", context.cacheDir).apply {
            writeText("1\n00:00:01,000 --> 00:00:02,000\nUn.\n\nsuite\n2\n00:00:03.000 --> 00:00:04.000\n<Deux>\n")
        }
        val index = FullSubtitleIndexer(context).scan(SavedMedia("content://synthetic/video", "fixture",
            subtitlePath = file.path, subtitleMime = MimeTypes.APPLICATION_SUBRIP)) { }
        assertEquals(listOf("Un.\nsuite", "<Deux>"), texts(index))
    }

    @Test fun embeddedMatroskaBlankLinesKeepEveryWord() {
        val texts = extract("embedded_blank_lines.mkv").map { it.raw }
        assertEquals(listOf("Avant la ligne vide.\nAprès la ligne vide.", "Réplique précédée d'une ligne vide."), texts)
    }

    @Test fun embeddedIdenticalSimultaneousSamplesStayTwoOccurrences() {
        val items = extract("embedded_identical_simultaneous.mkv")
        assertEquals(3, items.size)
        assertEquals(2, items.count { it.startUs == 1_000_000L && it.raw == "Oui." })
        assertEquals(3, items.map { it.identity }.distinct().size)
    }

    private fun extract(name: String): List<CueAheadIndex.Item> {
        val content = requireNotNull(javaClass.classLoader!!.getResourceAsStream("subrip/$name")).use { it.readBytes() }
        var cursor = 0
        val reader = DataReader { buffer, offset, length ->
            if (cursor == content.size) C.RESULT_END_OF_INPUT else {
                val count = minOf(length, content.size - cursor)
                content.copyInto(buffer, offset, cursor, cursor + count); cursor += count; count
            }
        }
        var input = DefaultExtractorInput(reader, 0, content.size.toLong())
        val index = CueAheadIndex()
        val factory = CueAheadFactory { track, group -> index.add(track, group) }
            .setOccurrenceListener { track, group, origins -> index.add(track, group, origins) }
        val candidates = factory.createExtractors(Uri.parse("file:///$name"), emptyMap())
        var chosen: Extractor? = null
        for (candidate in candidates) {
            val match = try { candidate.sniff(input) } catch (_: java.io.EOFException) { false }
            input.resetPeekPosition()
            if (match) { chosen = candidate; break }
        }
        candidates.filter { it !== chosen }.forEach { it.release() }
        val extractor = requireNotNull(chosen)
        var track: String? = null
        extractor.init(object : ExtractorOutput {
            override fun track(id: Int, type: Int): TrackOutput = object : TrackOutput by DiscardingTrackOutput() {
                override fun format(format: Format) { if (type == C.TRACK_TYPE_TEXT) track = format.id }
            }
            override fun endTracks() = Unit
            override fun seekMap(seekMap: SeekMap) = Unit
        })
        val position = PositionHolder()
        while (true) {
            val result = extractor.read(input, position)
            if (result == Extractor.RESULT_END_OF_INPUT) break
            if (result == Extractor.RESULT_SEEK) {
                cursor = position.position.toInt()
                input = DefaultExtractorInput(reader, position.position, content.size.toLong())
            }
        }
        extractor.release()
        assertFalse(factory.truncated)
        assertFalse(index.truncated)
        return index.selected(track)
    }
}
