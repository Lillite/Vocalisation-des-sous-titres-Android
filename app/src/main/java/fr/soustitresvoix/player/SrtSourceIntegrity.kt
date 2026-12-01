package fr.soustitresvoix.player

import androidx.media3.common.MimeTypes
import fr.soustitresvoix.core.SubtitleImport
import fr.soustitresvoix.core.SubtitleSourceIntegrity
import fr.soustitresvoix.core.TranslationPlan
import java.io.File
import java.io.IOException

/**
 * A non-loss guard around Media3, which remains the timing/parser authority.
 * SubRip and WebVTT are repaired losslessly before parsing; this independent
 * count still catches any block a parser skips without reporting a truncated
 * index. Standalone preparation, the complete playback index and the player's
 * translation route share this check.
 */
internal object SrtSourceIntegrity {
    const val FAILURE_MESSAGE = "Le fichier de sous-titres contient un bloc incomplet ou illisible. Lecture intégrale et traduction refusées pour ne perdre aucune réplique ; corrige le fichier puis réimporte-le."
    class InvalidSource : IOException(FAILURE_MESSAGE)

    fun check(file: File, indexedCount: Int) = checkCount(expectedCount(file), indexedCount)

    /** Sidecar files of every supported text format; other MIME types are not counted here. */
    fun checkSidecar(file: File, mime: String?, indexedCount: Int) {
        val kind = when (mime) {
            MimeTypes.APPLICATION_SUBRIP -> SubtitleImport.Kind.SRT
            MimeTypes.TEXT_VTT -> SubtitleImport.Kind.VTT
            MimeTypes.TEXT_SSA -> SubtitleImport.Kind.ASS
            else -> return
        }
        checkCount(expectedCount(file, kind), indexedCount)
    }

    fun expectedCount(file: File): Int = expectedCount(file, SubtitleImport.Kind.SRT)

    private fun expectedCount(file: File, kind: SubtitleImport.Kind): Int {
        if (!file.isFile || file.length() !in 1..SubtitleImport.MAX_BYTES.toLong()) throw InvalidSource()
        val count = SubtitleSourceIntegrity.expectedOccurrences(kind, file.readText(Charsets.UTF_8))
        if (count == 0 || count > TranslationPlan.MAX_CUES) throw InvalidSource()
        return count
    }

    fun checkCount(expectedCount: Int, indexedCount: Int) {
        if (indexedCount != expectedCount) throw InvalidSource()
    }
}
