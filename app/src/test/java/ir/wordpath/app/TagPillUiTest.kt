package ir.wordpath.app

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.wordpath.app.ui.components.AppCard
import ir.wordpath.app.ui.components.TagPill
import ir.wordpath.app.ui.theme.WordPathTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * UI tests that run on the JVM with Robolectric, so CI does not need an
 * emulator for basic Compose interaction checks.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TagPillUiTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `selected pill renders and handles clicks`() {
        var clicks = 0
        compose.setContent {
            WordPathTheme {
                TagPill(text = "آزمایش", selected = true, onClick = { clicks++ })
            }
        }
        compose.onNodeWithText("آزمایش").assertIsDisplayed().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `card renders its content`() {
        compose.setContent {
            WordPathTheme {
                AppCard { Text("WordPath") }
            }
        }
        compose.onNodeWithText("WordPath").assertIsDisplayed()
    }
}
