package com.fernandocorreia.loci

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.core.screenshot.ScreenshotHarness
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w360dp-h800dp-xhdpi")
class SignedInScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun signedIn() {
        val harness = ScreenshotHarness(compose)
        harness.show { SignedInScreen("ana", onSignOut = {}) }
        harness.capture("signed_in_light")
        harness.dark = true
        harness.capture("signed_in_dark")
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun tablet() {
        val harness = ScreenshotHarness(compose)
        harness.show { SignedInScreen("ana", onSignOut = {}) }
        harness.capture("signed_in_tablet")
    }
}
