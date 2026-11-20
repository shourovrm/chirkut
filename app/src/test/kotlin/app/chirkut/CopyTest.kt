package app.chirkut

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fails when a string file uses a word that docs/copy.md keeps off the screen. */
class CopyTest {
    private val bannedWords = Regex(
        "\\b(server|key|key pair|relay|node|sync|token|session|payload|protocol|push)\\b",
        RegexOption.IGNORE_CASE
    )

    // "Turn" is an ordinary word, so the acronyms are matched in their exact case.
    private val bannedAcronyms = Regex("\\b(MLS|WebRTC|TURN|error code)\\b")

    @Test
    fun stringsUseTheProductVocabulary() {
        // Each area of the app keeps its text in its own file: strings.xml, strings_calls.xml, ...
        val stringFiles = File("src/main/res").walk()
            .filter { it.name.startsWith("strings") && it.extension == "xml" }
            .toList()
        assertTrue("no strings file found under src/main/res", stringFiles.isNotEmpty())

        val found = mutableListOf<String>()
        for (file in stringFiles) {
            file.readLines().forEachIndexed { index, line ->
                val text = line.substringAfter('>', "").substringBeforeLast("</string>", "")
                if (bannedWords.containsMatchIn(text) || bannedAcronyms.containsMatchIn(text)) {
                    found += "${file.path}:${index + 1}"
                }
            }
        }
        assertEquals(emptyList<String>(), found)
    }
}
