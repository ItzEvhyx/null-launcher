package com.nullos.launcher.core.domain

import com.nullos.launcher.core.domain.model.AppEntry
import com.nullos.launcher.core.domain.model.ClockStyle
import com.nullos.launcher.core.domain.model.ComponentKey
import com.nullos.launcher.core.domain.model.NullPreferences
import com.nullos.launcher.core.domain.physics.WaveMath
import com.nullos.launcher.core.domain.usecase.BuildAlphabetIndexUseCase
import com.nullos.launcher.core.domain.usecase.SearchAppsUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainCoreTest {

    private fun sampleApp(name: String, hidden: Boolean = false, launches: Int = 0) = AppEntry(
        key = ComponentKey("com.example.${name.lowercase().replace(" ", "")}", "Main"),
        label = name,
        isHidden = hidden,
        launchCount = launches,
    )

    @Test
    fun waveMath_peaksAtTouchCenter_andDecaysSmoothly() {
        val peak = WaveMath.compute(touchY = 200f, itemCenterY = 200f, engagement = 1f, sigmaPx = 80f, maxShiftPx = 62f)
        val near = WaveMath.compute(touchY = 200f, itemCenterY = 260f, engagement = 1f, sigmaPx = 80f, maxShiftPx = 62f)
        val far = WaveMath.compute(touchY = 200f, itemCenterY = 500f, engagement = 1f, sigmaPx = 80f, maxShiftPx = 62f)

        assertEquals(-62f, peak.translationX, 0.01f)
        assertEquals(1.85f, peak.scale, 0.01f)
        assertTrue(near.translationX < 0f && near.translationX > peak.translationX)
        assertTrue(far.influence < 0.01f)
    }

    @Test
    fun waveMath_resetsWhenIdle() {
        val idle = WaveMath.compute(touchY = null, itemCenterY = 200f, engagement = 0f, sigmaPx = 80f, maxShiftPx = 62f)
        assertEquals(0f, idle.translationX, 0.001f)
        assertEquals(1f, idle.scale, 0.001f)
    }

    @Test
    fun alphabetIndex_sortsAtoZ_andPlacesNumbersAtHash() {
        val apps = listOf(
            sampleApp("TikTok"),
            sampleApp("1Password"),
            sampleApp("Camera"),
            sampleApp("HiddenSecret", hidden = true),
            sampleApp("Facebook"),
        )
        val index = BuildAlphabetIndexUseCase()(apps)
        assertEquals(listOf('C', 'F', 'T', '#'), index.letters)
        assertEquals(4, index.flatApps.size)
        assertEquals("Camera", index.flatApps.first().label)
        assertEquals("1Password", index.flatApps.last().label)
    }

    @Test
    fun searchApps_ranksPrefixAcronymAndProvidesWebFallback() {
        val apps = listOf(
            sampleApp("YouTube Music", launches = 4),
            sampleApp("Messages", launches = 12),
            sampleApp("Messenger", launches = 5),
            sampleApp("Maps", launches = 1),
        )
        val useCase = SearchAppsUseCase()

        val msgRes = useCase("mes", apps)
        assertEquals(listOf("Messages", "Messenger"), msgRes.matchedApps.map { it.label })
        assertEquals("mes", msgRes.webSearchQuery)

        val acroRes = useCase("ym", apps)
        assertEquals("YouTube Music", acroRes.matchedApps.first().label)

        val nullRes = useCase("Null", apps)
        assertTrue(nullRes.openNullSettingsHint)
    }

    @Test
    fun quoteSanitizer_stripsQuotesEnforces72CharsAndDefaultsCleanly() {
        assertEquals(NullPreferences.DEFAULT_QUOTE, NullPreferences.sanitizeQuote("   \"\"   "))
        assertEquals("build quietly", NullPreferences.sanitizeQuote("“build   quietly”"))
        val over = "a".repeat(120)
        assertEquals(NullPreferences.MAX_QUOTE_CHARS, NullPreferences.sanitizeQuote(over).length)
        assertEquals(8, ClockStyle.entries.size)
        assertEquals(ClockStyle.SPLIT_FLAP, ClockStyle.fromId("split_flap"))
    }
}
