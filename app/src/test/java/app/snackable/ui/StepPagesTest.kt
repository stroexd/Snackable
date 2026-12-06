package app.snackable.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepPagesTest {
    private fun sentences(text: String) = sentenceCuts(text).zipWithNext { a, b -> text.substring(a, b).trim() }.filter { it.isNotEmpty() }

    /** Runs [stepPages] with "fits = at most [max] characters" and checks what must always hold. */
    private fun pages(step: String, max: Int): List<String> {
        val pages = stepPages(step) { it.length <= max }
        // Snackable invents nothing: the same words in the same order, none cut, nothing added or dropped.
        val ws = Regex("\\s+")
        assertEquals(step.trim().split(ws), pages.flatMap { it.split(ws) })
        pages.forEach { assertEquals(it.trim(), it) }
        return pages
    }

    @Test fun shortStepIsOnePage() {
        var calls = 0
        assertEquals(listOf("Feta und Tomaten in eine Form geben."), stepPages("  Feta und Tomaten in eine Form geben.\n") { calls++; true })
        assertEquals(1, calls)
    }

    @Test fun sentenceEndsAndLineBreaks() {
        assertEquals(
            listOf("Ofen vorheizen.", "Teig kneten!", "Ist er glatt?", "form füllen", "und backen."),
            sentences("Ofen vorheizen. Teig kneten! Ist er glatt? \nform füllen\nund backen."),
        )
        // No capital after the period: not a sentence end.
        assertEquals(listOf("Rühren. dann ruhen lassen."), sentences("Rühren. dann ruhen lassen."))
    }

    @Test fun abbreviationsDoNotEndSentences() {
        for (text in listOf(
            "Mit ca. Zwei Löffeln Mehl bestäuben.",
            "Etwas Käse, z. B. Feta oder Gouda, darüber streuen.",
            "Milch bzw. Sahne angießen.",
            "Evtl. Salz und ggf. Pfeffer dazugeben.",
            "Gemüse, Kräuter usw. Alles klein schneiden.",
            "10 Min. Backen lassen und 1 Std. Ruhen lassen.",
            "2 EL. Öl und 1 TL. Zucker verrühren.",
            "Tülle Nr. Sechs nehmen.",
        )) assertEquals(text, listOf(text), sentences(text))
    }

    @Test fun numbersDoNotEndSentences() {
        assertEquals(listOf("1. Schritt: Ofen an."), sentences("1. Schritt: Ofen an."))
        assertEquals(listOf("Im 2. Schritt Wasser dazu."), sentences("Im 2. Schritt Wasser dazu."))
        assertEquals(listOf("2.5 kg Kartoffeln schälen.", "Dann kochen."), sentences("2.5 kg Kartoffeln schälen. Dann kochen."))
        // A real sentence end before a number cannot be told from "Schritt 1. Dann": the spec keeps it together.
        assertEquals(listOf("Bei 200 °C backen. 25 Minuten warten."), sentences("Bei 200 °C backen. 25 Minuten warten."))
    }

    @Test fun abbreviationIsNotUsedAsCut() {
        // As two "sentences" it would take three pages; as one sentence the word fallback needs two.
        assertEquals(listOf("Mit ca. Zwei Löffeln", "Mehl bestäuben."), pages("Mit ca. Zwei Löffeln Mehl bestäuben.", 20))
    }

    @Test fun fewestPagesThenShortestLongest() {
        val step = "Aaaa aaaa. Bbbb bbbb. Cccc cccc. Dddd dddd." // four sentences of 10 characters
        // 32 characters hold three sentences; greedy would give 3 + 1, balanced is 2 + 2.
        assertEquals(listOf("Aaaa aaaa. Bbbb bbbb.", "Cccc cccc. Dddd dddd."), pages(step, 32))
        assertEquals(listOf(step), pages(step, step.length))
        assertEquals(4, pages(step, 15).size)
    }

    @Test fun longSentenceFallsBackToWordsPreferringClauses() {
        val step = "Die Zwiebeln in feine Würfel schneiden, den Knoblauch hacken und alles in heißem Öl glasig anbraten."
        val pages = pages(step, 50)
        assertEquals(3, pages.size)
        assertEquals("Die Zwiebeln in feine Würfel schneiden,", pages.first())
        pages.forEach { assertTrue(it, it.length <= 50) }
    }

    @Test fun wordLongerThanAPageStaysWhole() {
        assertEquals(listOf("Donaudampfschifffahrtsgesellschaftskapitänsmütze"), pages("Donaudampfschifffahrtsgesellschaftskapitänsmütze", 10))
        assertEquals(listOf("Eine", "Donaudampfschifffahrtsgesellschaft", "kaufen."), pages("Eine Donaudampfschifffahrtsgesellschaft kaufen.", 10))
    }

    @Test fun realProseStep() {
        val step = "Den Backofen auf 200 °C Ober-/Unterhitze vorheizen. Die Kartoffeln schälen, in ca. 2 cm große Würfel schneiden " +
            "und in einer Schüssel mit 2 EL Olivenöl, Salz, Pfeffer und dem Rosmarin mischen. Auf einem Blech verteilen und " +
            "ca. 25 Min. backen, dabei einmal wenden. In der Zwischenzeit den Feta zerbröseln, die Frühlingszwiebeln in Ringe " +
            "schneiden und z. B. mit etwas Zitronensaft vermengen.\nAlles zusammen servieren."
        val pages = pages(step, 160)
        pages.forEach { assertTrue(it, it.length <= 160) }
        assertEquals(4, pages.size)
        assertTrue(pages.all { it.endsWith(".") }) // whole sentences, no word fallback needed
        assertEquals("In der Zwischenzeit den Feta zerbröseln, die Frühlingszwiebeln in Ringe schneiden und z. B. mit etwas Zitronensaft vermengen.\nAlles zusammen servieren.", pages.last())
    }
}
