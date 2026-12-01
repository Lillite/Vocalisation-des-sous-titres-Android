package fr.soustitresvoix.core

/**
 * Lossless SubRip normalisation applied before Media3's strict SubripParser.
 *
 * Media3 drops a block silently when its index has spaces, its milliseconds use
 * a dot or fewer than three digits, its text contains an empty line, or the blank
 * separator before the next block is missing (the next index and timing are then
 * read as text). Its Html.fromHtml step also deletes literal words written
 * between angle brackets, for example "<Jean>" or "<3".
 *
 * This rewrite keeps every timing line as a block boundary and every non-blank
 * text line of that block, then emits canonical blocks. Empty lines carry no
 * text, so removing them inside a block loses nothing. Known markup tags stay
 * markup; any other "<" is escaped so that it remains readable text.
 */
object SubripRepair {
    data class Block(val startMs: Long, val endMs: Long, val lines: List<String>)

    private val timing = Regex(
        "^\\s*(?:(\\d+):)?(\\d{1,2}):(\\d{1,2})(?:[,.](\\d{1,3}))?\\s*-+>\\s*" +
            "(?:(\\d+):)?(\\d{1,2}):(\\d{1,2})(?:[,.](\\d{1,3}))?(?:\\s.*)?$"
    )
    private val index = Regex("^\\s*\\d{1,9}\\s*$")
    private val assTag = Regex("\\{\\\\[^}]*\\}")
    private val markupTag = Regex("</?[^<>]*>")
    private val knownTagStart = Regex(
        "^</?(?:b|i|u|s|font|br|em|strong|big|small|sup|sub|tt|strike|del|span|p|div|a|blockquote|cite|dfn|h[1-6])(?=[\\s/>])",
        RegexOption.IGNORE_CASE
    )

    /** True when [line] is a SubRip timing line that this repair understands. */
    fun isTiming(line: String): Boolean = timing.matches(line)

    /** Blocks of a whole SubRip document, in source order, including blocks without text. */
    fun blocks(text: String): List<Block> = analyse(text).blocks

    /**
     * [malformed] counts block starts that cannot be read: an index followed by
     * an unreadable timing, or an arrow line that is not a valid timing. Their
     * lines stay in the previous block so no text disappears, and integrity
     * checks report them instead of accepting a silently altered occurrence.
     */
    data class Analysis(val blocks: List<Block>, val malformed: Int)

    fun analyse(text: String): Analysis {
        val lines = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val out = mutableListOf<Block>()
        var malformed = 0
        var start = 0L
        var end = 0L
        var body: MutableList<String>? = null
        fun finish() {
            val current = body ?: return
            out += Block(start, end, current.toList())
            body = null
        }
        for ((position, line) in lines.withIndex()) {
            val match = timing.matchEntire(line)
            if (match != null) {
                // The integer directly above a timing line is that block's index,
                // even when the blank separator was forgotten.
                body?.let { current ->
                    if (current.isNotEmpty() && index.matches(current.last())) current.removeAt(current.lastIndex)
                }
                finish()
                val values = match.groupValues
                start = millis(values[1], values[2], values[3], values[4])
                end = millis(values[5], values[6], values[7], values[8])
                if (end <= start) end = start + 1
                body = mutableListOf()
            } else if (line.isNotBlank()) {
                val next = lines.getOrNull(position + 1)
                val previousBlank = position == 0 || lines[position - 1].isBlank()
                if ("-->" in line || (previousBlank && index.matches(line) && next != null && next.isNotBlank() &&
                        !timing.matches(next))) malformed++
                body?.add(line.trim())
            }
        }
        finish()
        return Analysis(out, malformed)
    }

    /** Text that Media3 would render for [block], used to count expected occurrences. */
    fun visibleText(block: Block): String = block.lines.joinToString("\n") { line ->
        markupTag.replace(assTag.replace(escapeLiteralAngles(line), ""), "")
    }.replace("&lt;", "<").trim()

    /** Canonical document; blocks without any visible text are omitted. */
    fun document(text: String): String = buildString {
        var ordinal = 0
        for (block in blocks(text)) {
            if (visibleText(block).isBlank()) continue
            if (isNotEmpty()) append('\n')
            append(++ordinal).append('\n')
            append(timecode(block.startMs)).append(" --> ").append(timecode(block.endMs)).append('\n')
            block.lines.forEach { append(escapeLiteralAngles(it)).append('\n') }
        }
    }

    /** Escape "<" when it does not start a markup tag understood by Android Html. */
    fun escapeLiteralAngles(line: String): String {
        if ('<' !in line) return line
        val out = StringBuilder(line.length + 8)
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '<') {
                val close = line.indexOf('>', i + 1)
                val nextOpen = line.indexOf('<', i + 1)
                val candidate = if (close > i && (nextOpen < 0 || close < nextOpen)) line.substring(i, close + 1) else null
                if (candidate != null && knownTagStart.containsMatchIn(candidate)) {
                    out.append(candidate); i = close + 1; continue
                }
                out.append("&lt;")
            } else out.append(c)
            i++
        }
        return out.toString()
    }

    private fun millis(hours: String, minutes: String, seconds: String, fraction: String): Long {
        val ms = if (fraction.isEmpty()) 0L else fraction.padEnd(3, '0').toLong()
        return ((hours.ifEmpty { "0" }.toLong() * 60 + minutes.toLong()) * 60 + seconds.toLong()) * 1000 + ms
    }

    private fun timecode(value: Long): String {
        val ms = value % 1000
        val totalSeconds = value / 1000
        return "%02d:%02d:%02d,%03d".format(totalSeconds / 3600, totalSeconds / 60 % 60, totalSeconds % 60, ms)
    }
}
