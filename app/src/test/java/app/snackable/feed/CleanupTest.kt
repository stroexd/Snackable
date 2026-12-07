package app.snackable.feed

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** AC 10: the Custom Tab and "Entdecken" of Sprint 7 are gone (no code, no dependency), and the feed adds no dependency. */
class CleanupTest {
    @Test fun `no Discover or Custom Tab code and no browser dependency in main`() {
        val hits = File("src/main").walkTopDown().filter { it.isFile && it.extension in setOf("kt", "xml") }
            .filter { f -> f.readText().let { "Discover" in it || "CustomTabs" in it || "androidx.browser" in it } }
            .map { it.path }.toList()
        assertEquals(emptyList<String>(), hits)
        val build = File("build.gradle.kts").readText() + File("../gradle/libs.versions.toml").readText()
        assertEquals(false, "browser" in build)
    }
}
