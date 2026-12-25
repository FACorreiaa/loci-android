package com.fernandocorreia.loci.feature.settings

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.account.Entitlements
import com.fernandocorreia.loci.core.domain.account.ProfileField
import com.fernandocorreia.loci.core.screenshot.ScreenshotHarness
import com.fernandocorreia.proto.loci.gamification.FieldRank
import com.fernandocorreia.proto.loci.gamification.fieldProfile
import com.fernandocorreia.proto.loci.gamification.weekStreak
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w360dp-h800dp-xhdpi")
class SettingsScreensTest {
    @get:Rule val compose = createComposeRule()
    private val opened = mutableListOf<Any>()
    private val free = Entitlements("free", 3, 5, 12, 50)
    private val guide = fieldProfile {
        lifetimeScore = 12_480
        overallRank = FieldRank.FIELD_RANK_GUIDE
        weekStreak = weekStreak { current = 6 }
    }

    @Test fun hub() = captureAll("hub") { Hub() }

    @Test
    fun hubBottom() {
        val harness = ScreenshotHarness(compose)
        harness.show { Hub() }
        compose.onNodeWithText("Sign out").performScrollTo()
        harness.capture("hub_bottom_light")
        harness.dark = true
        harness.fontScale = 2f
        compose.onNodeWithText("Sign out").performScrollTo()
        harness.capture("hub_bottom_dark_x2")
    }

    @Test fun settings() = captureAll("settings") { SettingsScreen(opened::add, onBack = {}) }

    @Test
    fun profile() =
        captureAll("profile") { Profile(ProfileState("ana@example.com", ANA + (ProfileField.City to "Porto"))) }

    @Test
    fun profileRefused() {
        val harness = ScreenshotHarness(compose)
        val message = Message(UiText.Resource(R.string.profile_bad_phone), isError = true)
        harness.show { Profile(ProfileState("ana@example.com", ANA, message = message)) }
        harness.capture("profile_refused_light")
    }

    @Test
    fun profileNotLoaded() {
        val harness = ScreenshotHarness(compose)
        harness.show { Profile(ProfileState(problem = UiText.Resource(R.string.profile_load_failed))) }
        harness.capture("profile_not_loaded_light")
        compose.onNodeWithText("Try again").performClick()
        assertEquals(listOf<Any>("retry"), opened)
    }

    @Test
    fun region() =
        captureAll("region") {
            RegionContent(RegionState(LISBON, LISBON.copy(currency = "USD")), {}, {}, {}, {})
        }

    @Test
    fun timeZones() {
        val harness = ScreenshotHarness(compose)
        harness.show { TimeZoneList("Europe/Lisbon", opened::add, query = TextFieldState("lisb")) }
        harness.capture("time_zones_light")
        compose.onNodeWithText("Europe/Lisbon").performClick()
        assertEquals(listOf<Any>("Europe/Lisbon"), opened)
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun hubTablet() {
        val harness = ScreenshotHarness(compose)
        harness.show { Hub() }
        harness.capture("hub_tablet")
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun settingsTablet() {
        val harness = ScreenshotHarness(compose)
        harness.show { SettingsScreen({}, onBack = {}) }
        harness.capture("settings_tablet")
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun profileTablet() {
        val harness = ScreenshotHarness(compose)
        harness.show { Profile(ProfileState("ana@example.com", ANA)) }
        harness.capture("profile_tablet")
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun regionTablet() {
        val harness = ScreenshotHarness(compose)
        harness.show { RegionContent(RegionState(LISBON, LISBON), {}, {}, {}, {}) }
        harness.capture("region_tablet")
    }

    /** iOS: `EntitlementsTests.chipWording`. */
    @Test
    fun planWording() {
        val plans =
            listOf(
                Entitlements("pro", 9, -1, 140, -1),
                free,
                free.copy(listsLimit = -1),
                free.copy(plan = "", placesLimit = -1),
            )
        val texts = mutableListOf<String>()
        compose.setContent { plans.forEach { texts += it.text() } }
        compose.waitForIdle()
        val expected = listOf("Pro", "Free · 3/5 lists · 12/50 places", "Free · 12/50 places", "Free · 3/5 lists")
        assertEquals(expected, texts.take(plans.size))
    }

    @Test
    fun everyRowOpensItsPage() {
        val harness = ScreenshotHarness(compose)
        harness.show { Hub() }
        YouSection.entries.forEach { section ->
            compose.onNodeWithText(text(section.title)).performScrollTo().performClick()
        }
        compose.onNodeWithText("Invite").performScrollTo().performClick()
        compose.onNodeWithText("Settings").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(YouSection.entries + "invite" + "settings", opened)
    }

    private fun text(id: Int) = ApplicationProvider.getApplicationContext<Application>().getString(id)

    @Composable
    private fun Hub() {
        HubContent(
            username = "ana",
            version = "0.1.0 (1)",
            plan = free,
            rank = guide,
            onOpen = opened::add,
            onInvite = { opened += "invite" },
            onOpenSettings = { opened += "settings" },
            onSignOut = {},
        )
    }

    @Composable
    private fun Profile(state: ProfileState) {
        val fields = ProfileField.entries.associateWith { TextFieldState(ANA.getValue(it)) }
        AccountProfileContent(state, fields, onRetry = { opened += "retry" }, onSave = {}, onBack = {})
    }

    private fun captureAll(name: String, content: @Composable () -> Unit) {
        val harness = ScreenshotHarness(compose)
        harness.show(content)
        harness.capture("${name}_light")
        harness.dark = true
        harness.capture("${name}_dark")
        harness.fontScale = 2f
        harness.capture("${name}_dark_x2")
    }
}
