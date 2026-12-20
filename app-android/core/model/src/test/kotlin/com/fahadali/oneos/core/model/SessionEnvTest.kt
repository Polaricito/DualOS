package com.fahadali.oneos.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class SessionEnvTest {
    @Test
    fun goldenA53() {
        assertEquals(
            """
            ONEOS_APP=1
            ONEOS_PROFILE=a53
            ONEOS_SPLASH_COMPONENT=com.dualos.a53/com.fahadali.oneos.ui.GapSplashActivity
            ONEOS_WALLPAPER_PROBE=0
            ONEOS_RECORD=0
            ONEOS_LOGCAT=1
            ONEOS_GUEST_FORM=phone
            ONEOS_GUEST_FOLD=off
            ONEOS_COVER_TSP=0
            ONEOS_GUEST_FOLD_CONTINUE=0
            ONEOS_GUEST_UNFOLD_PORTRAIT=0
            ONEOS_GUEST_COMPACT_WINDOW=0
            ONEOS_GUEST_WALLPAPER_GRID=0
            ONEOS_GUEST_HIDE_GMS=0
            ONEOS_HEAT_CAP=1
            ONEOS_GUEST_SEC_IMS=0
            ONEOS_GUEST_EDM_STUB=0
            ONEOS_VERBOSE_BOOT=0
            ONEOS_FULL_LOGS=1
            ONEOS_GUEST_NFC=1
            ONEOS_GUEST_SDCARD=ro
            ONEOS_GUEST_BLUR=1
            ONEOS_RETURN_MODE=inplace

            """.trimIndent(),
            SessionEnv.generate(Profiles.A53),
        )
    }

    @Test
    fun a53GetsTheBarSet() {
        val text = SessionEnv.generate(Profiles.A53)
        val v = SessionEnv.values(Profiles.A53)
        assertEquals("a53", v["ONEOS_PROFILE"])
        assertEquals(SessionEnv.BAR_FORM, v.filterKeys { it in SessionEnv.BAR_FORM })
        assertEquals(emptyList<String>(), SessionEnv.validate(text))
    }

    @Test
    fun forbiddenKeysAreNeverEmitted() {
        for (p in Profiles.BUILT_IN.filter { it.enabled }) {
            val text = SessionEnv.generate(p)
            val keys = text.lines().filter { it.isNotEmpty() }.map { it.substringBefore('=') }
            assertEquals(SessionEnv.ALLOWED.keys.toList(), keys)
            for (k in SessionEnv.FORBIDDEN.keys) assertFalse("${p.id} $k", text.contains(k))
            assertFalse(text.contains(SessionEnv.FORBIDDEN_PREFIX))
            assertFalse(text.contains("ONEOS_LOGCAT=0"))
            // The only return key: in place, never MAX/KEYS (0.4.7).
            assertEquals(listOf("ONEOS_RETURN_MODE=inplace"), text.lines().filter { "RETURN" in it })
            assertFalse(text.contains("PREPARE_ONLY"))
            // Only characters that need no quoting when root sources the file.
            assertTrue(text.all { it == '\n' || it.isLetterOrDigit() || it in "=_./-" })
        }
    }

    @Test
    fun allowListValuesCannotTurnTheWayBackOff() {
        val allowed = SessionEnv.ALLOWED
        assertFalse(allowed.containsKey("ONEOS_RETURN_MAX"))
        assertFalse(allowed.containsKey("ONEOS_RETURN_KEYS"))
        assertFalse(allowed.getValue("ONEOS_RETURN_MODE").matches("reboot"))
        assertFalse(allowed.getValue("ONEOS_LOGCAT").matches("0"))
        assertFalse(allowed.getValue("ONEOS_GUEST_FORM").matches("tablet"))
        assertFalse(allowed.getValue("ONEOS_SPLASH_COMPONENT").matches("com.wewaffles.onelineage/.SplashActivity"))
        assertTrue(SessionEnv.FORBIDDEN.keys.none { it in allowed })
    }

    @Test
    fun validateFailsClosed() {
        val good = SessionEnv.generate(Profiles.A53)
        assertEquals(emptyList<String>(), SessionEnv.validate(good))

        fun problems(text: String) = SessionEnv.validate(text)

        assertTrue(problems(good + "ONEOS_RETURN_MAX=0\n").contains("forbidden key ONEOS_RETURN_MAX"))
        assertTrue(good.contains("ONEOS_HEAT_CAP=1\n"))
        assertEquals(emptyList<String>(), problems(good.replace("ONEOS_HEAT_CAP=1", "ONEOS_HEAT_CAP=0")))
        assertTrue(problems(good.replace("ONEOS_HEAT_CAP=1", "ONEOS_HEAT_CAP=2")).isNotEmpty())
        assertTrue(problems(good + "ONEOS_RETURN_KEYS=0\n").contains("forbidden key ONEOS_RETURN_KEYS"))
        assertTrue(good.contains("ONEOS_RETURN_MODE=inplace\n"))
        assertTrue(problems(good.replace("ONEOS_RETURN_MODE=inplace", "ONEOS_RETURN_MODE=reboot")).isNotEmpty())
        assertTrue(problems(good.replace("ONEOS_RETURN_MODE=inplace\n", "")).contains("ONEOS_RETURN_MODE missing"))
        assertTrue(problems(good + "ONEOS_STOCK_SF=1\n").contains("forbidden key ONEOS_STOCK_SF"))
        assertTrue(problems(good + "ONEOS_KEEP_FOLD_LAYOUT=1\n").contains("forbidden key ONEOS_KEEP_FOLD_LAYOUT"))
        assertTrue(problems(good + "ONEOS_PREPARE_ONLY=1\n").contains("forbidden key ONEOS_PREPARE_ONLY"))
        assertTrue(problems(good + "ONEOS_TUNNEL_HOST=x\n").contains("forbidden key ONEOS_TUNNEL_HOST"))
        assertTrue(problems(good + "ONEOS_GUEST_5G=1\n").contains("key 'ONEOS_GUEST_5G' is not allowed"))
        assertTrue(problems(good.replace("ONEOS_LOGCAT=1", "ONEOS_LOGCAT=0")).contains("ONEOS_LOGCAT='0' is not allowed"))
        assertTrue(problems(good + "ONEOS_RECORD=0\n").contains("ONEOS_RECORD set twice"))
        assertTrue(problems(good.replace("ONEOS_GUEST_FORM=phone\n", "")).contains("ONEOS_GUEST_FORM missing"))
        assertTrue(problems(good.removeSuffix("\n")).contains("must end with a newline"))
        assertTrue(problems(good.replace("\n", "\r\n")).isNotEmpty())
        assertTrue(problems("# comment\n$good").contains("line 1 is not KEY=VALUE"))
        assertTrue(problems("$good\n").contains("line 24 is not KEY=VALUE"))
        assertTrue(problems(good.replace("ONEOS_APP=1", "export ONEOS_APP=1")).isNotEmpty())
        assertTrue(problems(good.replace("ONEOS_GUEST_FOLD=off", "ONEOS_GUEST_FOLD=\$(reboot)")).isNotEmpty())
        assertTrue(problems(good.replace("ONEOS_COVER_TSP=0", "ONEOS_COVER_TSP=1")).contains("ONEOS_COVER_TSP=1 does not match profile a53 (0)"))
        assertTrue(problems(good.replace("ONEOS_GUEST_FORM=phone", "ONEOS_GUEST_FORM=fold")).isNotEmpty())
        assertTrue(problems(good.replace("=a53\n", "=unknown\n")).contains("unknown profile unknown"))
        assertTrue(problems("").isNotEmpty())
        assertTrue(problems("A".repeat(SessionEnv.MAX_BYTES + 1)).isNotEmpty())
    }

    @Test
    fun googleServicesMayBeHiddenOnlyWhereASessionCanHideThem() {
        val unhideable = Images.LINEAGE23.copy(id = "gms-present", shortName = "GMSPresent", presentsGms = true)
        val noGms = Images.LINEAGE23.copy(id = "no-gms", shortName = "NoGMS", googleServices = false, presentsGms = false)
        for (p in Profiles.BUILT_IN.filter { it.enabled }) {
            val text = SessionEnv.generate(p)
            assertTrue(p.id, text.lines().contains("${SessionEnv.HIDE_GMS}=0"))
            val hidden = text.replace("${SessionEnv.HIDE_GMS}=0", "${SessionEnv.HIDE_GMS}=1")
            for (i in Images.ALL + unhideable + noGms) {
                assertEquals("${p.id} ${i.id}", emptyList<String>(), SessionEnv.validate(text, image = i))
                val v = SessionEnv.validate(hidden, image = i)
                when {
                    i.gmsHideable -> assertEquals("${p.id} ${i.id}", emptyList<String>(), v)
                    i.googleServices -> assertEquals(
                        listOf("${SessionEnv.HIDE_GMS}=1, but the ${i.shortName} image's sessions present Google services, which cannot be hidden"),
                        v,
                    )
                    else -> assertEquals(listOf("${SessionEnv.HIDE_GMS}=1, but the ${i.shortName} image has no Google services"), v)
                }
            }
            assertTrue(SessionEnv.validate(hidden, image = unhideable).single().contains("cannot be hidden"))
            assertEquals(emptyList<String>(), SessionEnv.validate(hidden, image = Images.LINEAGE23))
            assertEquals(1, SessionEnv.validate(hidden).size)
            for (bad in listOf("2", "", "yes")) {
                assertTrue(bad, SessionEnv.validate(text.replace("${SessionEnv.HIDE_GMS}=0", "${SessionEnv.HIDE_GMS}=$bad"), image = Images.LINEAGE23).isNotEmpty())
            }
            assertTrue(SessionEnv.validate(text.replace("${SessionEnv.HIDE_GMS}=0\n", ""), image = Images.LINEAGE23).contains("${SessionEnv.HIDE_GMS} missing"))
        }
        assertEquals(listOf(Images.LINEAGE23, Images.INFINITYX35, Images.EVOX), Images.ALL.filter { it.gmsHideable })
        assertEquals(
            listOf(
                "ONEOS_GUEST_HIDE_GMS", "ONEOS_HEAT_CAP", "ONEOS_GUEST_SEC_IMS", "ONEOS_GUEST_EDM_STUB",
                "ONEOS_VERBOSE_BOOT", "ONEOS_FULL_LOGS", "ONEOS_GUEST_NFC", "ONEOS_GUEST_SDCARD",
                "ONEOS_GUEST_BLUR", "ONEOS_RETURN_MODE",
            ),
            SessionEnv.ALLOWED.keys.toList().takeLast(10),
        )
        assertEquals("ONEOS_GUEST_BLUR", SessionEnv.ALLOWED.keys.toList().dropLast(1).last())
        for (p in Profiles.BUILT_IN.filter { it.enabled }) {
            val text = SessionEnv.generate(p)
            assertTrue(p.id, text.lines().contains("${SessionEnv.SEC_IMS}=0"))
            for (i in Images.ALL) assertEquals(emptyList<String>(), SessionEnv.validate(text.replace("${SessionEnv.SEC_IMS}=0", "${SessionEnv.SEC_IMS}=1"), image = i))
            assertEquals(emptyList<String>(), SessionEnv.validate(text.replace("${SessionEnv.SEC_IMS}=0", "${SessionEnv.SEC_IMS}=1")))
            for (bad in listOf("2", "", "on")) assertTrue(bad, SessionEnv.validate(text.replace("${SessionEnv.SEC_IMS}=0", "${SessionEnv.SEC_IMS}=$bad")).isNotEmpty())
            assertTrue(SessionEnv.validate(text.replace("${SessionEnv.SEC_IMS}=0\n", "")).contains("${SessionEnv.SEC_IMS} missing"))
            assertTrue(p.id, text.lines().contains("${SessionEnv.EDM_STUB}=0"))
            assertEquals(emptyList<String>(), SessionEnv.validate(text.replace("${SessionEnv.EDM_STUB}=0", "${SessionEnv.EDM_STUB}=1")))
            for (bad in listOf("2", "", "on")) assertTrue(bad, SessionEnv.validate(text.replace("${SessionEnv.EDM_STUB}=0", "${SessionEnv.EDM_STUB}=$bad")).isNotEmpty())
            assertTrue(SessionEnv.validate(text.replace("${SessionEnv.EDM_STUB}=0\n", "")).contains("${SessionEnv.EDM_STUB} missing"))
        }
    }

    @Test
    fun verboseBootIsOffByDefaultAndStrictlyBoolean() {
        for (profile in Profiles.BUILT_IN.filter { it.enabled }) {
            val text = SessionEnv.generate(profile)
            assertTrue(text.contains("ONEOS_VERBOSE_BOOT=0\n"))
            assertEquals(emptyList<String>(), SessionEnv.validate(text.replace("ONEOS_VERBOSE_BOOT=0", "ONEOS_VERBOSE_BOOT=1")))
            for (bad in listOf("2", "true", "", "1;reboot"))
                assertTrue(SessionEnv.validate(text.replace("ONEOS_VERBOSE_BOOT=0", "ONEOS_VERBOSE_BOOT=$bad")).isNotEmpty())
        }
    }

    @Test
    fun fullLogsIsOnByDefaultAndStrictlyBoolean() {
        for (profile in Profiles.BUILT_IN.filter { it.enabled }) {
            val text = SessionEnv.generate(profile)
            assertTrue(text.contains("ONEOS_FULL_LOGS=1\n"))
            assertEquals(emptyList<String>(), SessionEnv.validate(text.replace("ONEOS_FULL_LOGS=1", "ONEOS_FULL_LOGS=0")))
            assertEquals(emptyList<String>(), SessionEnv.validate(text))
            for (bad in listOf("2", "true", "", "1;reboot"))
                assertTrue(SessionEnv.validate(text.replace("ONEOS_FULL_LOGS=1", "ONEOS_FULL_LOGS=$bad")).isNotEmpty())
            // ONEOS_LOGCAT stays locked to 1.
            assertTrue(SessionEnv.validate(text.replace("ONEOS_LOGCAT=1", "ONEOS_LOGCAT=0")).isNotEmpty())
        }
    }

    @Test
    fun dualOsGuestCapabilitiesAreStrictlyValidated() {
        for (profile in Profiles.BUILT_IN.filter { it.enabled }) {
            val text = SessionEnv.generate(profile)
            assertTrue(text.contains("ONEOS_GUEST_NFC=1\n"))
            assertTrue(text.contains("ONEOS_GUEST_SDCARD=ro\n"))
            assertTrue(text.contains("ONEOS_GUEST_BLUR=1\n"))
            assertEquals(emptyList<String>(), SessionEnv.validate(text.replace("ONEOS_GUEST_NFC=1", "ONEOS_GUEST_NFC=0")))
            assertEquals(emptyList<String>(), SessionEnv.validate(text.replace("ONEOS_GUEST_SDCARD=ro", "ONEOS_GUEST_SDCARD=rw")))
            assertEquals(emptyList<String>(), SessionEnv.validate(text.replace("ONEOS_GUEST_SDCARD=ro", "ONEOS_GUEST_SDCARD=off")))
            assertEquals(emptyList<String>(), SessionEnv.validate(text.replace("ONEOS_GUEST_BLUR=1", "ONEOS_GUEST_BLUR=0")))
            for (bad in listOf("2", "yes", "", "1;reboot")) {
                assertTrue(SessionEnv.validate(text.replace("ONEOS_GUEST_NFC=1", "ONEOS_GUEST_NFC=$bad")).isNotEmpty())
                assertTrue(SessionEnv.validate(text.replace("ONEOS_GUEST_BLUR=1", "ONEOS_GUEST_BLUR=$bad")).isNotEmpty())
            }
            for (bad in listOf("0", "1", "full", "", "ro;id")) {
                assertTrue(SessionEnv.validate(text.replace("ONEOS_GUEST_SDCARD=ro", "ONEOS_GUEST_SDCARD=$bad")).isNotEmpty())
            }
        }
    }

    /** Every knob the file sets is read by the session scripts under that exact name. */
    @Test
    fun knobNamesMatchTheScripts() {
        val dir = System.getProperty("oneos.switcherAssets")?.let(::File)
        assumeTrue("switcher/assets not found", dir != null && dir.isDirectory)
        val scripts = dir!!.listFiles { f -> f.name.endsWith(".sh") }!!.joinToString("\n") { it.readText() }
        for (k in SessionEnv.ALLOWED.keys) {
            assertTrue("$k not read by switcher/assets/*.sh", Regex("""\$\{$k:-""").containsMatchIn(scripts))
        }
        // The scripts' default splash is the app's.
        assertTrue(scripts.contains("\${ONEOS_SPLASH_COMPONENT:-${SessionEnv.SPLASH_COMPONENT}}"))
        // The form defaults the FOLD set writes out are the scripts' own defaults.
        for ((k, v) in SessionEnv.FOLD_FORM) {
            assertTrue("$k default is not $v", scripts.contains("\${$k:-$v}"))
        }
    }
}
