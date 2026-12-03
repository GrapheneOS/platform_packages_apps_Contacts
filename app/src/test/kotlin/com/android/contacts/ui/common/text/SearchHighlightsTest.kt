package com.android.contacts.ui.common.text

import com.android.contacts.ui.common.model.HighlightedText
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Test

internal class SearchHighlightsTest {

    // Empty input

    @Test
    fun findSearchHighlights_withEmptyQuery_findsNothing() {
        assertEquals(emptyList<IntRange>(), findSearchHighlights("Alice Smith", ""))
    }

    @Test
    fun findSearchHighlights_withQueryWithoutLettersOrDigits_findsNothing() {
        assertEquals(emptyList<IntRange>(), findSearchHighlights("Alice Smith", "  -.,() "))
    }

    @Test
    fun findSearchHighlights_withEmptyText_findsNothing() {
        assertEquals(emptyList<IntRange>(), findSearchHighlights("", "alice"))
    }

    // Text matches

    @Test
    fun findSearchHighlights_matchesPrefixOfFirstWord() {
        assertEquals(listOf(0..1), findSearchHighlights("Alice Smith", "al"))
    }

    @Test
    fun findSearchHighlights_matchesPrefixOfLaterWord() {
        assertEquals(listOf(6..8), findSearchHighlights("Alice Smith", "smi"))
    }

    @Test
    fun findSearchHighlights_matchesWholeWord() {
        assertEquals(listOf(0..4), findSearchHighlights("Alice Smith", "alice"))
    }

    @Test
    fun findSearchHighlights_ignoresCase() {
        assertEquals(listOf(0..1), findSearchHighlights("alice", "AL"))
        assertEquals(listOf(0..1), findSearchHighlights("ALICE", "al"))
    }

    @Test
    fun findSearchHighlights_ignoresCaseOfNonAsciiLetters() {
        assertEquals(listOf(0..2), findSearchHighlights("ÉMILE", "émi"))
    }

    @Test
    fun findSearchHighlights_doesNotMatchInsideAWord() {
        assertEquals(emptyList<IntRange>(), findSearchHighlights("Malice", "al"))
    }

    @Test
    fun findSearchHighlights_whenTokenIsLongerThanTheWord_findsNothing() {
        assertEquals(emptyList<IntRange>(), findSearchHighlights("Al", "alice"))
    }

    @Test
    fun findSearchHighlights_matchesEveryWordStartingWithTheToken() {
        assertEquals(listOf(0..1, 5..6), findSearchHighlights("Anna Anderson", "an"))
    }

    @Test
    fun findSearchHighlights_matchesWordsAfterPunctuation() {
        assertEquals(listOf(2..6), findSearchHighlights("O'Brien", "brien"))
        assertEquals(listOf(5..7), findSearchHighlights("Mary-Ann", "ann"))
    }

    @Test
    fun findSearchHighlights_matchesTokensMixingLettersAndDigits() {
        assertEquals(listOf(0..1), findSearchHighlights("a1b", "a1"))
    }

    // Multiple tokens

    @Test
    fun findSearchHighlights_matchesEveryToken_sortedByPosition() {
        assertEquals(listOf(0..1, 6..8), findSearchHighlights("Alice Smith", "smi al"))
    }

    @Test
    fun findSearchHighlights_splitsQueryOnNonAlphanumericCharacters() {
        assertEquals(listOf(0..0, 6..10), findSearchHighlights("Alice Smith", "Smith, A"))
    }

    @Test
    fun findSearchHighlights_withUnmatchedToken_keepsMatchedOnes() {
        assertEquals(listOf(0..4), findSearchHighlights("Alice Smith", "alice zed"))
    }

    @Test
    fun findSearchHighlights_mergesOverlappingMatches() {
        assertEquals(listOf(0..2), findSearchHighlights("Alice", "al ali"))
    }

    @Test
    fun findSearchHighlights_mergesDuplicateTokens() {
        assertEquals(listOf(0..1), findSearchHighlights("Anna", "an an"))
    }

    @Test
    fun findSearchHighlights_mergesNumberMatchWithTheMatchesItContains() {
        assertEquals(listOf(0..4), findSearchHighlights("12-34", "1234 34"))
    }

    // Numbers

    @Test
    fun findSearchHighlights_matchesNumberIgnoringSeparators() {
        assertEquals(listOf(3..10), findSearchHighlights("+1 555-1234", "5551234"))
    }

    @Test
    fun findSearchHighlights_matchesNumberAcrossEverySeparatorKind() {
        assertEquals(listOf(1..13), findSearchHighlights("(555) 123-4567", "5551234567"))
        assertEquals(listOf(0..10), findSearchHighlights("555.123/456", "555123456"))
    }

    @Test
    fun findSearchHighlights_endsNumberMatchOnTheLastMatchedDigit() {
        assertEquals(listOf(0..4), findSearchHighlights("555-123", "5551"))
    }

    @Test
    fun findSearchHighlights_matchesEachNumberTokenSeparately() {
        assertEquals(listOf(3..5, 7..8), findSearchHighlights("+1 555-1234", "555 12"))
    }

    @Test
    fun findSearchHighlights_withNumberLongerThanTheText_findsNothing() {
        assertEquals(emptyList<IntRange>(), findSearchHighlights("555-12", "55512345"))
    }

    @Test
    fun findSearchHighlights_doesNotSkipNonSeparatorCharacters() {
        assertEquals(emptyList<IntRange>(), findSearchHighlights("555+123", "555123"))
    }

    @Test
    fun findSearchHighlights_doesNotMatchNumberInsideAnotherNumber() {
        assertEquals(emptyList<IntRange>(), findSearchHighlights("1555", "555"))
    }

    @Test
    fun findSearchHighlights_doesNotMatchNumberTokenAgainstLetters() {
        assertEquals(emptyList<IntRange>(), findSearchHighlights("abc 1-2-3", "abc123"))
    }

    @Test
    fun findSearchHighlights_doesNotIgnoreSeparatorsForTokensWithLetters() {
        assertEquals(emptyList<IntRange>(), findSearchHighlights("ab-cd", "abcd"))
    }

    // highlightSearch

    @Test
    fun highlightSearch_keepsTextAndHighlights() {
        assertEquals(
            HighlightedText(text = "Alice Smith", highlights = persistentListOf(0..1, 6..8)),
            "Alice Smith".highlightSearch("al smi"),
        )
    }

    @Test
    fun highlightSearch_withoutMatches_hasNoHighlights() {
        assertEquals(HighlightedText(text = "Alice"), "Alice".highlightSearch("bob"))
    }
}
