package com.android.contacts.domain.contacts.mapper

import android.content.res.Resources
import com.android.contacts.R
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class ContactSnippetMapperTest {

    private val resources = mockk<Resources>()

    private val subject: ContactSnippetMapper = ContactSnippetMapperImpl(resources)

    @Before
    fun setUp() {
        every { resources.getInteger(R.integer.snippet_length_before_tokenize) } returns MAX_LENGTH
    }

    // Discarded snippets

    @Test
    fun nullSnippet_returnsNull() {
        assertNull(map(snippet = null))
    }

    @Test
    fun blankSnippet_returnsNull() {
        assertNull(map(snippet = "   "))
    }

    @Test
    fun snippetEqualToDisplayName_returnsNull() {
        assertNull(map(snippet = DISPLAY_NAME, query = "gamma"))
    }

    @Test
    fun queryWithOnlySeparators_returnsNull() {
        assertNull(map(snippet = "555-0100", query = " -!? "))
    }

    @Test
    fun queryMatchingDisplayNameToken_returnsNull() {
        assertNull(map(snippet = "john@example.com", query = "smi"))
    }

    @Test
    fun queryMatchingDisplayNameToken_ignoresCaseAndSurroundingSeparators() {
        assertNull(map(snippet = "john@example.com", query = "  SMI! "))
    }

    @Test
    fun queryMatchingDisplayNameInsideToken_returnsSnippet() {
        assertEquals("555-0100", map(snippet = "555-0100", query = "mith"))
    }

    @Test
    fun emailDisplayName_isMatchedAsSingleToken() {
        val email = "john.doe@example.com"

        assertNull(map(snippet = "555-0100", query = "john", displayName = email))
        assertEquals(
            "555-0100",
            map(snippet = "555-0100", query = "doe", displayName = email),
        )
    }

    @Test
    fun nullDisplayName_returnsSnippet() {
        assertEquals("555-0100", map(snippet = "555-0100", query = "555", displayName = null))
    }

    // Non-deferred snippets

    @Test
    fun nonDeferredSnippet_returnsItUnchanged() {
        val snippet = "first line\nalpha beta gamma delta epsilon zeta eta theta"

        assertEquals(snippet, map(snippet = snippet, query = "gamma"))
    }

    // Deferred snippets

    @Test
    fun deferredSnippet_returnsTheMatchingLine() {
        val result = map(
            snippet = "home@ex.com\nwork@co.com",
            isSnippetDeferred = true,
            query = "work",
        )

        assertEquals("work@co.com", result)
    }

    @Test
    fun deferredSnippet_matchesQueryIgnoringCase() {
        val result = map(
            snippet = "home@ex.com\nwork@co.com",
            isSnippetDeferred = true,
            query = "WORK",
        )

        assertEquals("work@co.com", result)
    }

    @Test
    fun deferredSnippet_withoutMatchingLine_returnsNull() {
        val result = map(
            snippet = "home@ex.com\nwork@co.com",
            isSnippetDeferred = true,
            query = "xyz",
        )

        assertNull(result)
    }

    @Test
    fun deferredSnippet_onlyMatchesTokenPrefixes() {
        val result = map(
            snippet = "home@example.com",
            isSnippetDeferred = true,
            query = "ample",
        )

        assertNull(result)
    }

    @Test
    fun deferredSnippet_withLineOfMaxLength_returnsWholeLine() {
        val line = "alpha beta gamma"
        every { resources.getInteger(R.integer.snippet_length_before_tokenize) } returns line.length

        assertEquals(line, map(snippet = line, isSnippetDeferred = true, query = "gamma"))
    }

    // Snippetized lines

    @Test
    fun longLine_keepsTokensBeforeTheMatch() {
        val result = map(snippet = LONG_LINE, isSnippetDeferred = true, query = "gamma")

        assertEquals("…beta gamma…", result)
    }

    @Test
    fun longLine_onMultilineSnippet_snippetizesTheMatchingLine() {
        val result = map(
            snippet = "first line\n$LONG_LINE",
            isSnippetDeferred = true,
            query = "gamma",
        )

        assertEquals("…beta gamma…", result)
    }

    @Test
    fun longLine_withMatchAtStart_fillsWithTokensAfterTheMatch() {
        val result = map(
            snippet = "gamma delta epsilon zeta",
            isSnippetDeferred = true,
            query = "gamma",
        )

        assertEquals("gamma delta…", result)
    }

    @Test
    fun longLine_withMatchAtEnd_keepsTheWholeMatchToken() {
        val result = map(snippet = LONG_LINE, isSnippetDeferred = true, query = "epsilon")

        assertEquals("…epsilon", result)
    }

    @Test
    fun longLine_withMatchTokenLongerThanMaxLength_keepsTheWholeMatchToken() {
        val result = map(
            snippet = "a supercalifragilistic word",
            isSnippetDeferred = true,
            query = "super",
        )

        assertEquals("…supercalifragilistic…", result)
    }

    @Test
    fun longLine_trimsSeparatorsNextToTheEllipses() {
        val result = map(
            snippet = "alpha, beta; gamma; delta epsilon",
            isSnippetDeferred = true,
            query = "gamma",
        )

        assertEquals("…beta; gamma…", result)
    }

    @Test
    fun longLine_keepsTheFirstTokenOfTheLineWhenItFits() {
        val result = map(
            snippet = "ab gamma delta epsilon",
            isSnippetDeferred = true,
            query = "gamma",
        )

        assertEquals("ab gamma…", result)
    }

    @Test
    fun longLine_keepsTheLastTokenOfTheLineWhenItFits() {
        val result = map(
            snippet = "abcdefg gamma de",
            isSnippetDeferred = true,
            query = "gamma",
        )

        assertEquals("…gamma de", result)
    }

    @Test
    fun longLine_keepsATokenBeforeTheMatchThatExactlyFills() {
        val result = map(
            snippet = "zz alphas gamma xxxxxxxxx",
            isSnippetDeferred = true,
            query = "gamma",
        )

        assertEquals("…alphas gamma…", result)
    }

    @Test
    fun longLine_keepsATokenAfterTheMatchThatExactlyFills() {
        val result = map(
            snippet = "abcdefg gamma deltas zz",
            isSnippetDeferred = true,
            query = "gamma",
        )

        assertEquals("…gamma deltas…", result)
    }

    private fun map(
        snippet: String?,
        isSnippetDeferred: Boolean = false,
        query: String = "query",
        displayName: String? = DISPLAY_NAME,
    ): String? {
        return subject.map(
            snippet = snippet,
            isSnippetDeferred = isSnippetDeferred,
            query = query,
            displayName = displayName,
        )
    }

    private companion object {
        const val MAX_LENGTH = 12
        const val DISPLAY_NAME = "John Smith"
        const val LONG_LINE = "alpha beta gamma delta epsilon"
    }
}
