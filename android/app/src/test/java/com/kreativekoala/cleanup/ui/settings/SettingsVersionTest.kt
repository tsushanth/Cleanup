package com.kreativekoala.cleanup.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Settings shows the real app version. It used to show a hardcoded "Version 1.1 (2)" in every locale; the string is now a
 * format filled with BuildConfig.VERSION_NAME and VERSION_CODE (SettingsScreen).
 */
class SettingsVersionTest {

    private val resDir = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }
    private val pattern = Regex("""<string name="settings_version">(.*?)</string>""")

    private fun versionStrings(): Map<String, String> = resDir.listFiles { f -> f.isDirectory && f.name.startsWith("values") }!!
        .mapNotNull { dir -> File(dir, "strings.xml").takeIf { it.isFile }?.let { f -> pattern.find(f.readText())?.let { dir.name to it.groupValues[1] } } }
        .toMap()

    @Test
    fun everyLocaleFormatsTheBuildVersionInsteadOfAHardcodedOne() {
        val all = versionStrings()
        assertTrue("expected the default and translated strings, got ${all.keys}", all.size >= 30)
        for ((locale, text) in all) {
            assertTrue("$locale: $text", text.contains("%1\$s") && text.contains("%2\$d"))
            assertFalse("$locale still hardcodes 1.1 (2): $text", text.contains("1.1 (2)"))
        }
    }

    @Test
    fun theEnglishStringFillsInVersionNameAndCode() {
        val english = versionStrings().getValue("values")
        assertEquals("Version 1.1.12 (21)", String.format(english, "1.1.12", 21))
    }
}
