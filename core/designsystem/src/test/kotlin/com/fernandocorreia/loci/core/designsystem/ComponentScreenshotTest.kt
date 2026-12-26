package com.fernandocorreia.loci.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.core.designsystem.component.ChipGrid
import com.fernandocorreia.loci.core.designsystem.component.EmptyState
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociButtonStyle
import com.fernandocorreia.loci.core.designsystem.component.LociCard
import com.fernandocorreia.loci.core.designsystem.component.LociChoiceRow
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociPasswordField
import com.fernandocorreia.loci.core.designsystem.component.LociQrCode
import com.fernandocorreia.loci.core.designsystem.component.LociRadioRow
import com.fernandocorreia.loci.core.designsystem.component.LociRow
import com.fernandocorreia.loci.core.designsystem.component.LociStepperRow
import com.fernandocorreia.loci.core.designsystem.component.LociSwitchRow
import com.fernandocorreia.loci.core.designsystem.component.LociTextArea
import com.fernandocorreia.loci.core.designsystem.component.LociTextField
import com.fernandocorreia.loci.core.designsystem.component.Lockup
import com.fernandocorreia.loci.core.designsystem.component.Logo
import com.fernandocorreia.loci.core.designsystem.component.MessageBanner
import com.fernandocorreia.loci.core.designsystem.component.SegmentedTabs
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.screenshot.ScreenshotHarness
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Each component light and dark, and at font scale 2. Record with `recordRoborazziDebug`. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class ComponentScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun captureAll(name: String, content: @Composable () -> Unit) {
        val harness = ScreenshotHarness(compose)
        harness.show {
            Column(
                Modifier.width(360.dp).background(LociTheme.colors.background).padding(LociTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.md),
            ) {
                content()
            }
        }
        harness.capture("${name}_light")
        harness.dark = true
        harness.capture("${name}_dark")
        harness.fontScale = 2f
        harness.capture("${name}_dark_x2")
    }

    @Test
    fun typeAndCard() =
        captureAll("type_and_card") {
            Logo()
            Text("Three days in Porto", style = MaterialTheme.typography.displaySmall)
            Text("PORTO · ÉVORA", style = LociTheme.textStyles.placeTitle)
            LociCard {
                Text("Livraria Lello", style = MaterialTheme.typography.titleMedium)
                Text("A bookshop from 1906.", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "41.15° N 8.61° W",
                    style = LociTheme.textStyles.coordinate,
                    color = LociTheme.colors.mutedForeground,
                )
            }
            Button(onClick = {}) { Text("Plan it") }
        }

    @Test
    fun form() =
        captureAll("form") {
            SegmentedTabs(listOf("Sign in", "Create account"), selected = 1, onSelect = {})
            MessageBanner("That code is not valid.", isError = true)
            MessageBanner("Account created.", isError = false)
            LociTextField(TextFieldState(), "Email", R.drawable.ic_mail, placeholder = "you@example.com")
            LociPasswordField(TextFieldState("secret"), "Password")
            LociButton("Sign in", onClick = {})
            LociButton("Sign in", onClick = {}, isLoading = true)
            LociButton("Verify", onClick = {}, enabled = false)
            LociButton("Sign out", onClick = {}, style = LociButtonStyle.Secondary)
        }

    @Test
    fun rows() =
        captureAll("rows") {
            LociGroup(title = "Account", footer = "Used for trip days.") {
                LociRow("Profile", icon = R.drawable.ic_person, onClick = {})
                LociRow("Plan", subtitle = "Free · 3/5 lists") { Text("Trailing") }
                LociRadioRow("Metric", isSelected = true, onSelect = {})
                LociRadioRow("Imperial", isSelected = false, onSelect = {})
            }
            LociTextField(TextFieldState("Porto"), "City", icon = null)
            LociTextArea(TextFieldState(), "About you", placeholder = "A line or two")
        }

    @Test
    fun formRows() =
        captureAll("form_rows") {
            LociGroup(title = "Search") {
                LociSwitchRow("Dog friendly", isOn = true, onChange = {})
                LociSwitchRow("Default profile", isOn = true, onChange = {}, subtitle = "Locked", enabled = false)
                LociSwitchRow("Avoid crowds", isOn = false, onChange = {})
                LociStepperRow("Radius: 1 km", canDecrease = false, canIncrease = true, onStep = {})
                LociChoiceRow("Pace", listOf("Any", "Fast"), "Fast", onSelect = {}) { it }
                LociChoiceRow("Slopes", listOf("Any"), "Any", onSelect = {}, enabled = false) { it }
                ChipGrid(listOf("a" to "Museums", "b" to "Food tours", "c" to "Nature"), setOf("b"), onChange = {})
            }
        }

    @Test
    fun codeAndDanger() =
        captureAll("code_and_danger") {
            LociQrCode("https://lociai.fyi/invite/AB12CD", "QR code", Modifier.width(200.dp))
            LociButton("Delete my account", onClick = {}, style = LociButtonStyle.Danger)
            LociButton("Delete my account", onClick = {}, style = LociButtonStyle.Danger, enabled = false)
        }

    @Test fun lockup() = captureAll("lockup") { Lockup() }

    @Test
    fun emptyState() =
        captureAll("empty_state") {
            EmptyState("No trips yet", message = "Ask for a city and save what you like.") {
                Button(onClick = {}) { Text("Plan a trip") }
            }
        }
}
