package com.fernandocorreia.loci

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.link.OpenedLink
import com.fernandocorreia.loci.core.session.SessionPhase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, qualifiers = "w360dp-h800dp-xhdpi")
class RootScreenTest {
    @get:Rule val compose = createComposeRule()
    private val restoration by lazy { StateRestorationTester(compose) }
    private var phase by mutableStateOf<SessionPhase>(SessionPhase.Launching)
    private var link by mutableStateOf(OpenedLink.parse("loci://trips/t1"))

    private fun show() {
        restoration.setContent {
            LociTheme(false) {
                RootScreen(phase, link, { link = null }, onSignOut = {}) { username, _ -> Text("hub of $username") }
            }
        }
    }

    @Test
    fun aWaitingLinkOpensOnceAfterTheSignIn() {
        show()
        compose.onNodeWithText("Trip").assertDoesNotExist()
        signIn("u1", "ana")
        compose.onNodeWithText("Calendar").assertExists()
        compose.onAllNodesWithText("Trip")[0].assertExists()
        assertEquals(null, link)
        restoration.emulateSavedInstanceStateRestore()
        compose.onAllNodesWithText("Trip")[0].assertExists()
    }

    @Test
    fun aNewUsernameKeepsThePagesAndAnotherAccountDoesNotGetThem() {
        show()
        signIn("u1", "ana")
        signIn("u1", "anna")
        compose.onAllNodesWithText("Trip")[0].assertExists()
        signIn("u2", "ben")
        compose.onNodeWithText("Trip").assertDoesNotExist()
        compose.onNodeWithText("Profile").performClick()
        compose.onNodeWithText("hub of ben").assertExists()
    }

    private fun signIn(id: String, name: String) {
        compose.runOnIdle { phase = SessionPhase.SignedIn(id, name) }
        compose.waitForIdle()
    }
}
