package com.android.contacts.ui.common.text

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import com.android.contacts.ui.common.model.HighlightedText
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
internal class HighlightedTextAnnotatedStringTest {

    @Test
    fun toAnnotatedString_keepsTheWholeText() = runComposeUiTest {
        val result = annotate(HighlightedText("Alice Smith", persistentListOf(0..1, 6..8)))

        assertEquals("Alice Smith", result.text)
    }

    @Test
    fun toAnnotatedString_withoutHighlights_hasNoStyles() = runComposeUiTest {
        val result = annotate(HighlightedText("Alice Smith"))

        assertEquals("Alice Smith", result.text)
        assertTrue(result.spanStyles.isEmpty())
    }

    @Test
    fun toAnnotatedString_stylesEveryHighlightInBoldWithTheColor() = runComposeUiTest {
        val result = annotate(HighlightedText("Alice Smith", persistentListOf(0..1, 6..8)))

        assertEquals(
            listOf(Triple(HIGHLIGHT_STYLE, 0, 2), Triple(HIGHLIGHT_STYLE, 6, 9)),
            result.spans(),
        )
    }

    @Test
    fun toAnnotatedString_stylesHighlightAtTheEndOfTheText() = runComposeUiTest {
        val result = annotate(HighlightedText("Bob", persistentListOf(0..2)))

        assertEquals("Bob", result.text)
        assertEquals(listOf(Triple(HIGHLIGHT_STYLE, 0, 3)), result.spans())
    }

    @Test
    fun toAnnotatedString_byDefault_usesThePrimaryColor() = runComposeUiTest {
        var result: AnnotatedString? = null
        var primary: Color? = null
        setContent {
            MaterialTheme {
                primary = MaterialTheme.colorScheme.primary
                result = HighlightedText("Bob", persistentListOf(0..0)).toAnnotatedString()
            }
        }
        waitForIdle()

        assertEquals(
            listOf(Triple(SpanStyle(fontWeight = FontWeight.Bold, color = primary!!), 0, 1)),
            result!!.spans(),
        )
    }

    private fun ComposeUiTest.annotate(text: HighlightedText): AnnotatedString {
        var result: AnnotatedString? = null
        setContent {
            result = text.toAnnotatedString(color = HIGHLIGHT_COLOR)
        }
        waitForIdle()
        return result!!
    }

    private fun AnnotatedString.spans(): List<Triple<SpanStyle, Int, Int>> {
        return spanStyles.map { Triple(it.item, it.start, it.end) }
    }

    private companion object {
        val HIGHLIGHT_COLOR = Color.Red
        val HIGHLIGHT_STYLE = SpanStyle(fontWeight = FontWeight.Bold, color = HIGHLIGHT_COLOR)
    }
}
