package fr.soustitresvoix.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleRepairTest {
    @Test fun blankLineInsideOrBeforeTextKeepsEveryLine() {
        val repaired = SubripRepair.document("1\n00:00:01,000 --> 00:00:02,000\n\nAvant.\n\nAprès la ligne vide.\n")
        assertEquals("1\n00:00:01,000 --> 00:00:02,000\nAvant.\nAprès la ligne vide.\n", repaired)
    }

    @Test fun embeddedMatroskaSampleWithLeadingBlankLineKeepsItsText() {
        val sample = "1\n00:00:00,000 --> 00:00:01,500\n\nPremière ligne\n\nSeconde ligne"
        val block = SubripRepair.blocks(sample).single()
        assertEquals(listOf("Première ligne", "Seconde ligne"), block.lines)
        assertEquals(1_500L, block.endMs)
    }

    @Test fun missingSeparatorStartsANewBlockInsteadOfMergingTimingIntoText() {
        val blocks = SubripRepair.blocks("1\n00:00:01,000 --> 00:00:02,000\nUn.\n2\n00:00:03,000 --> 00:00:04,000\nDeux.\n")
        assertEquals(2, blocks.size)
        assertEquals(listOf("Un."), blocks[0].lines)
        assertEquals(3_000L, blocks[1].startMs)
        assertEquals(listOf("Deux."), blocks[1].lines)
    }

    @Test fun timingVariantsAreNormalisedForMedia3() {
        val repaired = SubripRepair.document("1 \n0:0:1.5 -> 00:00:02.25 X1:10 Y1:20\nTexte\n")
        assertEquals("1\n00:00:01,500 --> 00:00:02,250\nTexte\n", repaired)
    }

    @Test fun reversedOrZeroDurationKeepsTheOccurrenceWithAPositiveDuration() {
        val block = SubripRepair.blocks("7\n00:00:05,000 --> 00:00:05,000\nBref.\n").single()
        assertTrue(block.endMs > block.startMs)
    }

    @Test fun identicalRepeatedBlocksStayDistinct() {
        val text = "1\n00:00:01,000 --> 00:00:02,000\nOui.\n\n2\n00:00:01,000 --> 00:00:02,000\nOui.\n\n3\n00:00:05,000 --> 00:00:06,000\nOui.\n"
        assertEquals(3, SubripRepair.blocks(text).size)
        assertEquals(3, SubtitleSourceIntegrity.expectedOccurrences(SubtitleImport.Kind.SRT, text))
    }

    @Test fun literalAngleWordsAreEscapedButMarkupIsKept() {
        assertEquals("&lt;Jean> Tu viens ?", SubripRepair.escapeLiteralAngles("<Jean> Tu viens ?"))
        assertEquals("je t'aime &lt;3", SubripRepair.escapeLiteralAngles("je t'aime <3"))
        assertEquals("<i>Il crie</i> &lt;AU SECOURS>", SubripRepair.escapeLiteralAngles("<i>Il crie</i> <AU SECOURS>"))
        assertEquals("<font color=\"red\">Rouge</font>", SubripRepair.escapeLiteralAngles("<font color=\"red\">Rouge</font>"))
        assertEquals("a &lt; b et c > d", SubripRepair.escapeLiteralAngles("a < b et c > d"))
    }

    @Test fun blocksWithoutVisibleTextAreNotExpectedOccurrences() {
        val text = "1\n00:00:01,000 --> 00:00:02,000\n{\\an8}\n\n2\n00:00:03,000 --> 00:00:04,000\n\n3\n00:00:05,000 --> 00:00:06,000\n<i></i>\n\n4\n00:00:07,000 --> 00:00:08,000\n{\\an8}Haut\n"
        assertEquals(1, SubtitleSourceIntegrity.expectedOccurrences(SubtitleImport.Kind.SRT, text))
        assertEquals("1\n00:00:07,000 --> 00:00:08,000\n{\\an8}Haut\n", SubripRepair.document(text))
    }

    @Test fun webvttTimingVariantsAreRepaired() {
        val text = "WEBVTT\n\nNOTE commentaire\n\nid1\n00:01,5-->00:02,250 line:10%\nUn\n\n00:00:03,000 --> 00:00:04.000\nDeux\n"
        val repaired = WebvttRepair.document(text)
        assertTrue(repaired.contains("00:01.500 --> 00:02.250 line:10%"))
        assertTrue(repaired.contains("00:00:03.000 --> 00:00:04.000"))
        assertEquals(2, SubtitleSourceIntegrity.expectedOccurrences(SubtitleImport.Kind.VTT, text))
    }

    @Test fun assDialoguesAreCountedEvenWhenAFieldIsMissing() {
        val text = "[Script Info]\nTitle: x\n\n[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n" +
            "Dialogue: 0,0:00:01.00,0:00:02.00,Default,,0,0,0,,Bonjour, toi\n" +
            "Comment: 0,0:00:01.00,0:00:02.00,Default,,0,0,0,,Ignoré\n" +
            "Dialogue: 0,0:00:03.00,0:00:04.00,Default,,0,0,0,,{\\an8}\n" +
            "Dialogue: 0,0:00:05.00,0:00:06.00,Default,0,0,0,,Champ manquant\n"
        assertEquals(2, SubtitleSourceIntegrity.expectedOccurrences(SubtitleImport.Kind.ASS, text))
    }

    @Test fun styleCleanupKeepsLiteralTextThatOnlyResemblesTags() {
        assertEquals("a<b et c>d", SubtitleText.clean("a<b et c>d"))
        assertEquals("<b nom> et <span>", SubtitleText.clean("<b nom> et <span>"))
        assertEquals("Gras rouge voix", SubtitleText.clean("<b>Gras</b> <font color=\"red\">rouge</font> <v Roger>voix</v>"))
        assertEquals("<i\nx>", SubtitleText.clean("<i\nx>"))
        assertEquals("classe langue", SubtitleText.clean("<c.yellow>classe</c> <lang en>langue</lang>"))
    }

    @Test fun refusedPunctuationOnlySegmentDoesNotBlockLaterPlay() {
        val machine = NarrationMachine()
        machine.setSpeechReady(true); machine.setMediaReady(true); machine.play()
        val speak = machine.cues(0, listOf("..."), identities = listOf("t:0:1000:a"))
            .filterIsInstance<NarrationMachine.Effect.Speak>().single()
        assertTrue(machine.failureIsUnspeakable(speak.id))
        val effects = machine.speechFailed(speak.id, "refus")
        assertFalse(effects.any { it is NarrationMachine.Effect.Message })
        assertTrue(machine.snapshot().wantsPlayback)
        assertEquals(NarrationLedger.State.COMPLETED, machine.narrationEntry("t:0:1000:a")?.state)
        val next = machine.cues(1_000_000, listOf("Bonjour."), identities = listOf("t:1000:2000:b"))
        assertTrue(next.any { it is NarrationMachine.Effect.Speak })
    }

    @Test fun refusedWordsStillPauseExplicitly() {
        val machine = NarrationMachine()
        machine.setSpeechReady(true); machine.setMediaReady(true); machine.play()
        val speak = machine.cues(0, listOf("Bonjour."), identities = listOf("t:0:1000:a"))
            .filterIsInstance<NarrationMachine.Effect.Speak>().single()
        assertFalse(machine.failureIsUnspeakable(speak.id))
        val effects = machine.speechFailed(speak.id, "refus")
        assertTrue(effects.any { it is NarrationMachine.Effect.Message && it.error })
        assertFalse(machine.snapshot().wantsPlayback)
    }

    @Test fun reviewFlagsADroppedSpeakerLine() {
        val source = listOf(TranslationCue("1", 0, 1_000_000, "- Come with me now.\n- No, I am staying here."))
        val dropped = listOf(TranslationCue("1", 0, 1_000_000, "- Viens avec moi maintenant."))
        val kept = listOf(TranslationCue("1", 0, 1_000_000, "- Viens avec moi.\n- Non, je reste ici."))
        assertTrue(TranslationReview.inspect(source, dropped).single().reasons.any { "interlocuteur" in it })
        assertTrue(TranslationReview.inspect(source, kept).none { hint -> hint.reasons.any { "interlocuteur" in it } })
    }

    @Test fun malformedSubripBlocksAreReportedInsteadOfMerged() {
        for (invalid in listOf("not a timing", "00:00:02,000 --> invalid")) {
            val text = "1\n00:00:00,000 --> 00:00:01,000\nUn.\n\n2\n$invalid\nPerdu ?\n\n3\n00:00:04,000 --> 00:00:05,000\nTrois.\n"
            val analysis = SubripRepair.analyse(text)
            assertEquals(2, analysis.blocks.size)
            assertTrue(analysis.malformed > 0)
            assertTrue(SubtitleSourceIntegrity.expectedOccurrences(SubtitleImport.Kind.SRT, text) > 2)
            // No text disappears from a direct, unverified playback either.
            assertTrue(SubripRepair.document(text).contains("Perdu ?"))
        }
    }

    @Test fun webvttOrphanParagraphIsReattachedToItsCue() {
        val text = "WEBVTT\n\n00:00:01.000 --> 00:00:02.000\nAvant\n\nAprès la ligne vide\n\nNOTE fin\n"
        val repaired = WebvttRepair.document(text)
        assertTrue(repaired.contains("Avant\nAprès la ligne vide"))
        assertTrue(repaired.contains("\n\nNOTE fin"))
        assertEquals(1, SubtitleSourceIntegrity.expectedOccurrences(SubtitleImport.Kind.VTT, text))
    }
}
