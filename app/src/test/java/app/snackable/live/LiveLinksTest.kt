package app.snackable.live

import app.snackable.data.display
import app.snackable.extract.NeedsManualText
import app.snackable.extract.fetchSource
import app.snackable.extract.recipeFrom
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Manual check against real links (T3), not part of CI: needs network and the platforms change without notice.
 * Run: SNACK_LIVE=$PWD/docs/live-links.txt ./gradlew testDebugUnitTest --tests '*LiveLinksTest*'
 * The list: one URL per line (# comments allowed). Report: app/build/live-report.md (not versioned: third-party text).
 */
class LiveLinksTest {
    @Test fun report() {
        val list = System.getenv("SNACK_LIVE")?.let(::File)
        assumeTrue("SNACK_LIVE not set", list != null)
        val out = StringBuilder("| Link | Ergebnis | Zutaten (mit Menge) | Schritte | Quelle |\n|---|---|---|---|---|\n")
        val details = StringBuilder()
        list!!.readLines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.forEach { url ->
            val row = runCatching {
                val source = fetchSource(url)
                val r = recipeFrom(source)
                details.append("\n## ${r.title}\n$url\n\n**Zutaten**\n")
                r.ingredients.forEach { details.append("- `${it.display()}` | ${it.name} | ← ${it.sourceLine}\n") }
                details.append("\n**Schritte**\n")
                r.steps.forEachIndexed { i, s -> details.append("${i + 1}. ${s.take(160)}\n") }
                details.append("\n<details><summary>Quelltext</summary>\n\n```\n${source.rawText.take(4000)}\n```\n</details>\n")
                val ok = if (r.ingredients.isEmpty() && r.steps.isEmpty()) "kein Rezept" else "ok"
                "| $url | $ok | ${r.ingredients.size} (${r.ingredients.count { it.amount != null }}) | ${r.steps.size} | ${if (r.websiteUrl != null) "Webseite" else "Beschreibung"}${if (source.transcript != null) " + Untertitel" else ""} |"
            }.getOrElse { e -> "| $url | ${if (e is NeedsManualText) "manuell" else "Fehler: ${e.javaClass.simpleName} ${e.message?.take(60)}"} | | | |" }
            out.append(row).append('\n')
        }
        File("build/live-report.md").writeText(out.toString() + "\n" + details)
        println(out)
    }
}
