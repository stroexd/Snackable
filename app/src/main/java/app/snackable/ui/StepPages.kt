package app.snackable.ui

// Cook mode never scrolls (DESIGN.md §4.4.5): a step that does not fit even at the smallest size is spread over
// several pages. Plain Kotlin, no android.*: the measuring is passed in as `fits`, so the rules are unit-testable.

/** A period after these words never ends a sentence. "z. B." is "z" plus the "B" after it. Compared case-blind. */
private val ABBREVIATIONS = setOf("ca", "z", "bzw", "evtl", "ggf", "usw", "min", "std", "el", "tl", "nr")

/**
 * Splits [step] into as few pages as possible that each satisfy [fits], sentences in order, the longest page as short
 * as possible. Cuts at sentence ends and line breaks; a sentence that does not fit alone is cut at the last word
 * boundary that fits (after a comma or semicolon if there is one in the second half), never inside a word.
 * Nothing is added or dropped: the pages joined give the step back, up to whitespace.
 */
fun stepPages(step: String, fits: (String) -> Boolean): List<String> {
    val text = step.trim()
    if (text.isEmpty() || fits(text)) return listOf(text)
    val pieces = mutableListOf<IntRange>() // [first, last + 1) as first until end
    val cuts = sentenceCuts(text)
    for ((s, e) in cuts.zipWithNext()) {
        if (text.substring(s, e).isBlank()) continue
        if (fits(text.substring(s, e).trim())) pieces += s until e else pieces += wordPieces(text, s, e, fits)
    }
    // Fewest pages first, then the shortest longest page: dynamic programming over the pieces.
    // Adding text in front never makes a page fit again, so each backward scan stops at the first miss.
    val n = pieces.size
    fun page(a: Int, b: Int) = text.substring(pieces[a].first, pieces[b].last + 1).trim()
    val count = IntArray(n + 1) { Int.MAX_VALUE }.also { it[0] = 0 }
    val longest = IntArray(n + 1)
    val from = IntArray(n + 1)
    for (i in 1..n) {
        for (j in i - 1 downTo 0) {
            val p = page(j, i - 1)
            if (j < i - 1 && !fits(p)) break // a single piece is always taken: it is already as small as it gets
            val c = count[j] + 1
            val l = maxOf(longest[j], p.length)
            if (c < count[i] || c == count[i] && l < longest[i]) { count[i] = c; longest[i] = l; from[i] = j }
        }
    }
    val pages = ArrayDeque<String>()
    var i = n
    while (i > 0) { pages.addFirst(page(from[i], i - 1)); i = from[i] }
    return pages
}

/** 0, every sentence end and line break, text.length. */
internal fun sentenceCuts(text: String): List<Int> {
    val cuts = mutableListOf(0)
    for (i in text.indices) {
        val c = text[i]
        if (c == '\n') { cuts += i + 1; continue }
        if (c != '.' && c != '!' && c != '?') continue
        if (i + 1 >= text.length || !text[i + 1].isWhitespace()) continue
        val next = (i + 1 until text.length).firstOrNull { !text[it].isWhitespace() } ?: continue
        if (!text[next].isUpperCase()) continue
        if (c == '.' && !endsSentence(text, i)) continue
        cuts += i + 1
    }
    if (cuts.last() != text.length) cuts += text.length
    return cuts.distinct()
}

/** The period at [dot]: not after a digit ("1. Schritt") and not after an abbreviation ("ca. 3 EL", "z. B. Feta"). */
private fun endsSentence(text: String, dot: Int): Boolean {
    if (dot > 0 && text[dot - 1].isDigit()) return false
    var s = dot
    while (s > 0 && text[s - 1].isLetter()) s--
    val word = text.substring(s, dot)
    if (word.lowercase() in ABBREVIATIONS) return false
    if (word.equals("b", ignoreCase = true) && text.substring(0, s).trimEnd().endsWith("z.", ignoreCase = true)) return false
    return true
}

/** A sentence too long for one page, cut at word boundaries. A single word longer than a page stays whole. */
private fun wordPieces(text: String, start: Int, end: Int, fits: (String) -> Boolean): List<IntRange> {
    val pieces = mutableListOf<IntRange>()
    var s = start
    while (s < end) {
        if (text.substring(s, end).isBlank()) break
        if (fits(text.substring(s, end).trim())) { pieces += s until end; break }
        // Word ends: a non-space followed by a space.
        val ends = (s + 1 until end).filter { !text[it - 1].isWhitespace() && text[it].isWhitespace() }
        var best = -1
        var clause = -1
        for (k in ends) {
            if (!fits(text.substring(s, k).trim())) break
            best = k
            if (text[k - 1] == ',' || text[k - 1] == ';') clause = k
        }
        val cut = when {
            best < 0 -> ends.firstOrNull { text.substring(s, it).isNotBlank() } ?: end
            clause > s && clause - s >= (best - s) / 2 -> clause // a clause end, unless it leaves a stub page
            else -> best
        }
        pieces += s until cut
        s = cut
    }
    return pieces
}
