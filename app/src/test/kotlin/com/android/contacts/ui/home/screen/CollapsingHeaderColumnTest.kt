package com.android.contacts.ui.home.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
internal class CollapsingHeaderColumnTest {

    // Layout

    @Test
    fun placesTheContentBelowTheHeader() = runComposeUiTest {
        setContent(CollapsingHeaderState())

        onNodeWithTag(HEADER_TAG).assertTopPositionInRootIsEqualTo(0.dp)
        onNodeWithTag(CONTENT_TAG).assertTopPositionInRootIsEqualTo(HEADER_HEIGHT)
    }

    @Test
    fun scrollingTheContentUp_collapsesTheHeader() = runComposeUiTest {
        val state = CollapsingHeaderState()
        setContent(state)

        onNodeWithTag(CONTENT_TAG).performTouchInput { swipeUp() }
        waitForIdle()

        assertTrue(state.headerOffset < 0f)
        val headerTop = onNodeWithTag(HEADER_TAG).getUnclippedBoundsInRoot().top
        assertTrue(headerTop < 0.dp)
    }

    @Test
    fun scrollingTheContentBackDown_expandsTheHeader() = runComposeUiTest {
        val state = CollapsingHeaderState()
        setContent(state)

        onNodeWithTag(CONTENT_TAG).performTouchInput { swipeUp() }
        waitForIdle()
        onNodeWithTag(CONTENT_TAG).performTouchInput { swipeDown() }
        waitForIdle()

        assertEquals(0f, state.headerOffset, DELTA)
        onNodeWithTag(HEADER_TAG).assertTopPositionInRootIsEqualTo(0.dp)
    }

    @Test
    fun show_expandsACollapsedHeader() = runComposeUiTest {
        val state = CollapsingHeaderState()
        setContent(state)

        onNodeWithTag(CONTENT_TAG).performTouchInput { swipeUp() }
        waitForIdle()
        runOnIdle { state.show() }

        onNodeWithTag(HEADER_TAG).assertTopPositionInRootIsEqualTo(0.dp)
        assertEquals(0f, state.headerOffset, DELTA)
    }

    // State

    @Test
    fun preScroll_upwards_consumesUpToTheHeaderHeight() {
        val state = CollapsingHeaderState().apply { headerHeight = 100f }

        val firstConsumed = state.preScroll(-30f)
        val secondConsumed = state.preScroll(-100f)

        assertEquals(-30f, firstConsumed, DELTA)
        assertEquals(-70f, secondConsumed, DELTA)
        assertEquals(-100f, state.headerOffset, DELTA)
    }

    @Test
    fun preScroll_downwards_consumesUntilTheHeaderIsFullyShown() {
        val state = CollapsingHeaderState().apply { headerHeight = 100f }
        state.preScroll(-80f)

        val firstConsumed = state.preScroll(50f)
        val secondConsumed = state.preScroll(50f)

        assertEquals(50f, firstConsumed, DELTA)
        assertEquals(30f, secondConsumed, DELTA)
        assertEquals(0f, state.headerOffset, DELTA)
    }

    @Test
    fun preScroll_whenTheHeaderIsShown_doesNotConsumeDownwardScroll() {
        val state = CollapsingHeaderState().apply { headerHeight = 100f }

        assertEquals(0f, state.preScroll(40f), DELTA)
        assertEquals(0f, state.headerOffset, DELTA)
    }

    @Test
    fun preScroll_withoutHeader_consumesNothing() {
        val state = CollapsingHeaderState()

        assertEquals(0f, state.preScroll(-40f), DELTA)
        assertEquals(0f, state.headerOffset, DELTA)
    }

    @Test
    fun show_resetsTheOffset() {
        val state = CollapsingHeaderState().apply { headerHeight = 100f }
        state.preScroll(-60f)

        state.show()

        assertEquals(0f, state.headerOffset, DELTA)
    }

    private fun CollapsingHeaderState.preScroll(y: Float): Float {
        val consumed = nestedScrollConnection.onPreScroll(
            available = Offset(0f, y),
            source = NestedScrollSource.UserInput,
        )
        assertEquals(0f, consumed.x, DELTA)
        return consumed.y
    }

    private fun ComposeUiTest.setContent(state: CollapsingHeaderState) {
        setContent {
            CollapsingHeaderColumn(
                state = state,
                header = {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(HEADER_HEIGHT)
                            .testTag(HEADER_TAG),
                    )
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(Modifier.fillMaxSize().testTag(CONTENT_TAG)) {
                    items(ITEM_COUNT) { index ->
                        Text(text = "Item $index", modifier = Modifier.height(48.dp))
                    }
                }
            }
        }
    }

    private companion object {
        const val HEADER_TAG = "header"
        const val CONTENT_TAG = "content"
        const val ITEM_COUNT = 100
        const val DELTA = 0.001f
        val HEADER_HEIGHT = 100.dp
    }
}
