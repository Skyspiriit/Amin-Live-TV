package com.enigma.aminlivetv

import org.junit.Assert.*
import org.junit.Test

class SourceChoiceTest {
    private val first = Stream("https://example.com/a", "hls", 1)
    private val second = Stream("https://example.com/b", "hls", 3)
    private val third = Stream("https://example.com/c", "dash", 5)

    @Test fun zeroOneOrDuplicateOnlySourcesNeverOfferAnAlternative() {
        for (sources in listOf(emptyList(), listOf(first), listOf(first, first.copy(priority = 3)))) {
            assertTrue(SourceChoice.alternatives(sources, 1, emptySet()).isEmpty())
        }
    }
    @Test fun choicesExcludeCurrentAndUseOrdinalsWithoutUrlsOrChangingOrder() {
        val sources = listOf(first, second, third)
        val choices = SourceChoice.alternatives(sources, 3, setOf(1, 3))
        assertEquals(listOf(SourceChoice(1, 1, true), SourceChoice(5, 3, false)), choices)
        assertEquals(listOf(1, 3, 5), sources.map(Stream::priority))
    }
    @Test fun exhaustionStillAllowsAnExplicitRetryOfEarlierSources() {
        assertEquals(listOf(1, 3), SourceChoice.alternatives(listOf(first, second), null, setOf(1, 3)).map(SourceChoice::priority))
    }
}
