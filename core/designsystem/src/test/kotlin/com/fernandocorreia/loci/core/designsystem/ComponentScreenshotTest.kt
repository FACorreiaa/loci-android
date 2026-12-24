package com.fernandocorreia.loci.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.core.designsystem.component.EmptyState
import com.fernandocorreia.loci.core.designsystem.component.LociCard
import com.fernandocorreia.loci.core.designsystem.component.Logo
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
    fun emptyState() =
        captureAll("empty_state") {
            EmptyState("No trips yet", message = "Ask for a city and save what you like.") {
                Button(onClick = {}) { Text("Plan a trip") }
            }
        }
}
