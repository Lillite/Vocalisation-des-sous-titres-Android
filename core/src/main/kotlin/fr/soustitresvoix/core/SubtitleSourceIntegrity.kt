package fr.soustitresvoix.core

/**
 * Lossless WebVTT timing repair before Media3's strict cue parser, which drops
 * a cue whose timestamp uses a comma, fewer than three decimals, or an arrow
 * without surrounding spaces.
 */
object WebvttRepair {
    private val timestamp = Regex("(?<![\\d:])((?:\\d+:)?\\d{1,2}:\\d{2})(?:[,.](\\d{1,3}))?(?![\\d:.,])")
    private val arrow = Regex("\\s*-+>\\s*")

    fun isTiming(line: String): Boolean = "->" in line && timestamp.containsMatchIn(line.substringBefore("->"))

    /**
     * Timing lines are normalised. A text paragraph separated from its cue by an
     * empty line is re-attached to that cue: WebVTT would otherwise end the cue
     * at the empty line and silently ignore the orphan paragraph.
     */
    fun document(text: String): String {
        val lines = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val blocks = mutableListOf<MutableList<String>>()
        var current = mutableListOf<String>()
        for (line in lines) {
            if (line.isBlank()) { if (current.isNotEmpty()) { blocks += current; current = mutableListOf() } }
            else current += if (isTiming(line)) timingLine(line) else line
        }
        if (current.isNotEmpty()) blocks += current
        val merged = mutableListOf<MutableList<String>>()
        for ((position, block) in blocks.withIndex()) {
            val first = block.first().trim()
            val meta = position == 0 && first.startsWith("WEBVTT") || first == "STYLE" || first.startsWith("NOTE") || first == "REGION"
            val cue = block.take(2).any(::isTiming)
            val previous = merged.lastOrNull()
            if (!meta && !cue && previous != null && previous.take(2).any(::isTiming)) previous += block
            else merged += block
        }
        return merged.joinToString("\n\n", postfix = "\n") { it.joinToString("\n") }
    }

    private fun timingLine(line: String): String {
        val split = arrow.find(line) ?: return line
        val start = line.substring(0, split.range.first)
        val rest = line.substring(split.range.last + 1)
        val endToken = rest.takeWhile { !it.isWhitespace() }
        val settings = rest.substring(endToken.length)
        return "${normalize(start.trim())} --> ${normalize(endToken)}$settings"
    }

    private fun normalize(value: String): String = timestamp.replace(value) { match ->
        val fraction = match.groupValues[2]
        "${match.groupValues[1]}.${if (fraction.isEmpty()) "000" else fraction.padEnd(3, '0')}"
    }
}

/**
 * Independent count of the text occurrences a sidecar file must yield. The
 * parsed index is compared with it so that a block Media3 skips becomes an
 * explicit error instead of a silent omission.
 */
object SubtitleSourceIntegrity {
    private val markup = Regex("</?[^<>\\n]*>")
    private val assOverride = Regex("\\{[^}]*\\}")

    fun expectedOccurrences(kind: SubtitleImport.Kind, text: String): Int = when (kind) {
        SubtitleImport.Kind.SRT -> SubripRepair.analyse(text).let { analysis ->
            // An unreadable block start is added on purpose: the parsed count can
            // then never match, and the source is refused instead of altered.
            analysis.blocks.count { SubripRepair.visibleText(it).isNotBlank() } + analysis.malformed
        }
        SubtitleImport.Kind.VTT -> vttCues(WebvttRepair.document(text))
        SubtitleImport.Kind.ASS -> assDialogues(text)
    }

    private fun vttCues(text: String): Int {
        var count = 0
        val block = mutableListOf<String>()
        fun finish() {
            if (block.isEmpty()) return
            val first = block.first().trim()
            val timingAt = block.indexOfFirst { WebvttRepair.isTiming(it) }
            val isMeta = first.startsWith("WEBVTT") || first == "STYLE" || first.startsWith("NOTE") || first == "REGION"
            if (!isMeta && timingAt in 0..1) {
                val body = block.drop(timingAt + 1).joinToString("\n")
                if (decode(markup.replace(body, "")).isNotBlank()) count++
            }
            block.clear()
        }
        for (line in text.split('\n')) {
            if (line.isBlank()) finish() else block += line
        }
        finish()
        return count
    }

    private fun assDialogues(text: String): Int {
        var inEvents = false
        var fields = 10
        var count = 0
        for (raw in text.replace("\r\n", "\n").replace('\r', '\n').split('\n')) {
            val line = raw.trim()
            if (line.startsWith("[")) { inEvents = line.equals("[Events]", ignoreCase = true); continue }
            if (!inEvents) continue
            if (line.startsWith("Format:", ignoreCase = true)) {
                fields = line.substringAfter(':').split(',').size.coerceAtLeast(1)
                continue
            }
            if (!line.startsWith("Dialogue:", ignoreCase = true)) continue
            val parts = line.substringAfter(':').split(',', limit = fields)
            // A line with missing fields still counts: Media3 skips it, and the
            // mismatch must then be reported instead of hidden.
            val body = if (parts.size == fields) parts.last() else parts.joinToString(",")
            val visible = assOverride.replace(body, "").replace("\\N", "\n").replace("\\n", "\n").replace("\\h", " ")
            if (visible.isNotBlank()) count++
        }
        return count
    }

    private fun decode(value: String) = value.replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
        .replace("&nbsp;", " ").trim()
}
