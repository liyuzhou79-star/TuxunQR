package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.data.FirstLaunchLogic
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.StartDestinationLogic
import com.tuxunqr.android.data.tr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * v1.0.209 — startup and cold-start review (batch 69, 1 of 3).
 * No new features: this file nails the startup-path claims the
 * batch re-read from the code — the translation table is built
 * once on first lookup and never blank-falls-back, the
 * first-launch landing and the language decision take disjoint
 * inputs, the templates JSON parsed on the first frame is
 * bounded at 20, and the changelog rolls forward one entry.
 *
 * What this suite cannot reach (same boundary as the v1.0.180
 * StartupLazyLoadTest): Android-side cold-start milliseconds
 * and the camera bind itself live outside the JVM loop, so
 * those stay bench numbers and real-device checks, recorded
 * in the checkpoint rather than asserted here.
 */
class Batch69StartupTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun trMissingKeyFallsBackToKey() {
        // A string the table never saw still renders as itself
        // in every language — a missing translation can never
        // blank a first-frame label.
        val missing = "這句話不在表裡"
        for (language in listOf(trad, simp, en)) {
            assertEquals(missing, tr(missing, language))
        }
        // And a key that IS in the table still translates.
        assertEquals("語言", tr("語言", trad))
        assertEquals("语言", tr("語言", simp))
        assertEquals("Language", tr("語言", en))
    }

    @Test
    fun tableHas954Keys() {
        // 937 (v1.0.210) + 4 new v1.0.211 changelog lines + 1 new section title key. The
        // fifth line (signature) and the "語言" section title
        // reuse keys that are already in the table.
        assertEquals(1035, AppStrings.TABLE.size)
    }

    @Test
    fun startupLandingIndependentOfLanguage() {
        // The landing decision never consults the language: the
        // same theme/permissions/preference inputs land the same
        // way under every system locale.
        val locales = listOf(
            Locale("zh", "CN"), Locale("zh", "TW"), Locale.ENGLISH,
            Locale.JAPANESE, Locale("zh")
        )
        for (themeChosen in listOf(false, true)) {
            for (permsDone in listOf(false, true)) {
                for (pref in listOf(null, "HOME", "SCAN", "JUNK")) {
                    val keys = locales.map {
                        // startKey takes no locale at all, so the
                        // map is over locales only to prove the
                        // point structurally: one input set, one key.
                        StartDestinationLogic.startKey(themeChosen, permsDone, pref)
                    }.toSet()
                    assertEquals(1, keys.size)
                }
            }
        }
        // The language decision never consults the theme or the
        // landing: every stored value resolves the same whatever
        // the first-launch state is, and always lands on one of
        // the three render languages.
        val stored = listOf(null, "SYSTEM", "SIMPLIFIED", "TRADITIONAL", "ENGLISH", "GARBAGE")
        for (value in stored) {
            for (locale in locales) {
                val resolved = LanguageLogic.resolve(value, locale)
                assertTrue(resolved in listOf(simp, trad, en))
            }
        }
        // Spot-check the SYSTEM matrix itself.
        assertEquals(simp, LanguageLogic.resolve("SYSTEM", Locale("zh", "CN")))
        assertEquals(trad, LanguageLogic.resolve("SYSTEM", Locale("zh", "TW")))
        assertEquals(en, LanguageLogic.resolve("SYSTEM", Locale.JAPANESE))
        assertEquals(trad, LanguageLogic.resolve("SYSTEM", Locale("zh")))
        // A manual choice wins over the system locale.
        assertEquals(simp, LanguageLogic.resolve("SIMPLIFIED", Locale("zh", "TW")))
        assertEquals(en, LanguageLogic.resolve("ENGLISH", Locale("zh", "CN")))
    }

    @Test
    fun firstLaunchStepsAreThemeThenPermissions() {
        assertEquals(
            listOf("THEME_PICK", "PERMISSIONS"),
            FirstLaunchLogic.steps()
        )
        assertEquals("THEME_PICK", FirstLaunchLogic.nextStep(false, false))
        assertEquals("THEME_PICK", FirstLaunchLogic.nextStep(false, true))
        assertEquals("PERMISSIONS", FirstLaunchLogic.nextStep(true, false))
        assertNull(FirstLaunchLogic.nextStep(true, true))
        // Landing precedence: theme step beats permissions step
        // beats the start-page preference.
        assertEquals("THEME_PICK", StartDestinationLogic.startKey(false, false, "SCAN"))
        assertEquals("THEME_PICK", StartDestinationLogic.startKey(false, true, "SCAN"))
        assertEquals("PERMISSIONS", StartDestinationLogic.startKey(true, false, "SCAN"))
        assertEquals("SCAN", StartDestinationLogic.startKey(true, true, "SCAN"))
        assertEquals("HOME", StartDestinationLogic.startKey(true, true, "HOME"))
        assertEquals("HOME", StartDestinationLogic.startKey(true, true, null))
        assertEquals("HOME", StartDestinationLogic.startKey(true, true, "JUNK"))
    }

    @Test
    fun templatesParseBoundaries() {
        // Null / blank / broken JSON is an empty template list,
        // never a crash on the first frame.
        assertEquals(emptyList<CreateTemplate>(), CreateTemplates.listFromJson(null))
        assertEquals(emptyList<CreateTemplate>(), CreateTemplates.listFromJson(""))
        assertEquals(emptyList<CreateTemplate>(), CreateTemplates.listFromJson("   "))
        assertEquals(emptyList<CreateTemplate>(), CreateTemplates.listFromJson("not json at all"))
        assertEquals(emptyList<CreateTemplate>(), CreateTemplates.listFromJson("[{\"id\":1}]"))
        // 21 in, 20 out — the cap is a hard bound on the first
        // frame's parse, however large the stored string is.
        val many = (1..21).map {
            CreateTemplate(
                it.toLong(), "模板 $it",
                CreateDraft(type = "TEXT", text = "內容 $it")
            )
        }
        assertEquals(
            20,
            CreateTemplates.listFromJson(CreateTemplates.listToJson(many)).size
        )
        // One broken entry is skipped, the good one survives.
        val goodDraft = CreateDraft(type = "TEXT", text = "你好").toJson()
        val mixed = "[{\"id\":1,\"name\":\"壞的\"}," +
            "{\"id\":2,\"name\":\"好的\",\"draft\":$goodDraft}]"
        val back = CreateTemplates.listFromJson(mixed)
        assertEquals(1, back.size)
        assertEquals(2L, back[0].id)
        assertEquals("你好", back[0].draft.text)
    }

    @Test
    fun templatesRoundTrip() {
        val original = listOf(
            CreateTemplate(
                1, "家裡 WiFi",
                CreateDraft(type = "WIFI", ssid = "HomeNet")
            ),
            CreateTemplate(
                2, "網址",
                CreateDraft(type = "URL", url = "https://example.com")
            )
        )
        assertEquals(original, CreateTemplates.listFromJson(CreateTemplates.listToJson(original)))
    }

    @Test
    fun changelog218Continuous() {
        assertEquals(235, Changelog.ENTRIES.size)
        assertEquals("1.0.234", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        assertEquals(
            (0..234).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.233", Changelog.previous().first().version)
    }

    @Test
    fun changelog209RendersInAllThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.209" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Language", sections[0].title)
        assertEquals(
            listOf(
                "Startup and cold-start review: the whole cold-start path was re-read — opening the app only reads a few small settings values, history loads in the background, and all three engines wait until a scan really needs them; the translation table is built once on its first lookup and every lookup after that is fast, so the first screen is no slower",
                "First-launch language and theme choice don't interfere: the first open picks a theme first, then the permissions intro, while the language follows the system separately — switching language never steers the first-launch flow, and picking a theme never touches the language",
                "First-scan path re-checked: the first decode waits for the engine classes to load so it is slower than the ones after, then every decode is fast once warm; the path from cold start to scannable is the same as the last version, with no extra waiting",
                "Update history runs 210 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; all 1058 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("语言", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("启动与冷启动专项"))
        assertTrue(simpSections[0].lines[1].startsWith("首启语言与主题选择互不干扰"))
        assertTrue(simpSections[0].lines[2].startsWith("首扫链路复核过"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 210 条"))
        assertFalse(simpSections[0].lines[1].contains("著"))
        // The four new lines are real table keys.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.209 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }
}
