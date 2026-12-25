package com.fernandocorreia.loci.shell

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.link.OpenedLink
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** With a real activity: `StateRestorationTester` drops the view models a rotation keeps. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, qualifiers = "w360dp-h800dp-port-xhdpi")
class RotationTest {
    @get:Rule val compose = createEmptyComposeRule()

    class ShellActivity : ComponentActivity() {
        internal lateinit var state: ShellState

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContent {
                state = rememberShellState()
                LociTheme(false) { Shell(state) { Probe(it) } }
            }
        }
    }

    @Test
    fun turningThePhoneKeepsAnEmailLinksPageAndWhatWasTyped() {
        val controller = Robolectric.buildActivity(ShellActivity::class.java).setup()
        compose.runOnIdle {
            controller.get().state.open(requireNotNull(OpenedLink.parse("loci://auth/reset-password?token=secret")))
        }
        compose.onNodeWithText("taps 0").performClick()
        val model = Counter.count
        RuntimeEnvironment.setQualifiers("w800dp-h360dp-land-xhdpi")
        controller.recreate()
        compose.onNodeWithText("page page-1").assertExists()
        compose.onNodeWithText("taps 1").assertExists()
        compose.onNodeWithText("model $model").assertExists()
        controller.pause().stop().destroy()
    }
}
