package app.chirkut

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Keeps sizes, colours and visible text in their one home, as docs/design-system.md
 * requires: tokens in ui/theme, text in res/values/strings.xml.
 */
class DesignGateTest {
    @Test
    fun rawColoursStayInTheTheme() {
        assertEquals(emptyList<String>(), linesMatching(Regex("""Color\(0x""")))
    }

    @Test
    fun rawSizesStayInTheTheme() {
        // 2, 4, 6 and 10 are the small steps Material 3 allows outside the tokens.
        val rawSize = Regex("""\b(?!(?:2|4|6|10)\.(?:dp|sp)\b)\d+\.(?:dp|sp)\b""")
        assertEquals(emptyList<String>(), linesMatching(rawSize))
    }

    @Test
    fun visibleTextComesFromStringResources() {
        val literalText = Regex(
            """(Text\(\s*|text = |contentDescription = |label = |placeholder = )""""
        )
        assertEquals(emptyList<String>(), linesMatching(literalText))
    }

    private fun linesMatching(pattern: Regex): List<String> {
        val found = mutableListOf<String>()
        for (file in File("src/main/kotlin").walk()) {
            val isScreenCode = file.extension == "kt" && "ui/theme" !in file.invariantSeparatorsPath
            if (!isScreenCode) continue
            file.readLines().forEachIndexed { index, line ->
                if (pattern.containsMatchIn(line)) found += "${file.path}:${index + 1}"
            }
        }
        return found
    }
}
