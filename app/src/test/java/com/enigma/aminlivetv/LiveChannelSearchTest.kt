package com.enigma.aminlivetv

import org.junit.Assert.*
import org.junit.Test

class LiveChannelSearchTest {
    private fun channel(id: String, name: String, english: String? = null, category: Category = Category.DOMESTIC) =
        Channel(id, name, setOf(category), null, listOf(Stream("https://example.com/$id.m3u8", "hls", 1)), Origin.SATELLITE, "verified", 1, englishName = english)

    @Test fun arabicPersianLettersDiacriticsAndDigitsMatch() {
        val channels = listOf(channel("tv3", "شبکه سه", "IRIB TV3"), channel("tv1", "شبکه یک", "IRIB TV1"))
        assertEquals("tv3", LiveChannelSearch.find(channels, "irib ۳") { true }.single().id)
        assertEquals("tv1", LiveChannelSearch.find(channels, "شَبكه يك") { true }.single().id)
    }
    @Test fun joinersAndPunctuationDoNotPreventPersianMatches() {
        val c = channel("bbc-persian", "بی‌بی‌سی فارسی", "BBC News Persian", Category.NEWS)
        assertEquals(listOf(c), LiveChannelSearch.find(listOf(c), "بیبیسی") { true })
        assertEquals(listOf(c), LiveChannelSearch.find(listOf(c), "BBC persian") { true })
    }
    @Test fun searchesAllMainCategoriesAndHonorsEveryVisibilityDecision() {
        val visible = channel("sport", "ورزش", "Sport", Category.SPORTS)
        val hidden = channel("gone", "ورزش پنهان", "Sport Hidden", Category.FILM)
        assertEquals(listOf(visible), LiveChannelSearch.find(listOf(visible, hidden), "sport") { it.id != "gone" })
    }
    @Test fun unavailableNativeRecordsStayHiddenAndOfficialFallbackPolicyCanRemainVisible() {
        val native = channel("bad", "خبر").copy(streams = emptyList(), status = "unavailable")
        val official = native.copy(id = "bbc", name = "بی‌بی‌سی", officialLiveUrl = "https://www.bbc.com/persian/watch/bbc_persian_tv/live")
        val results = LiveChannelSearch.find(listOf(native, official), "") { it.officialLiveUrl != null || HealthRecord().canShow(it) }
        assertEquals(listOf(official), results)
    }
    @Test fun onDemandProgrammeAliasesAreExcludedWithoutHidingBaseChannel() {
        val base = channel("one", "یک")
        val programme = base.copy(id = "sports-replay", categories = setOf(Category.SPORTS), isProgramme = true)
        val documentary = base.copy(id = "doc", categories = setOf(Category.DOCUMENTARY))
        assertEquals(listOf(base), LiveChannelSearch.find(listOf(base, programme, documentary, base), "") { true })
    }
    @Test fun allQueryWordsMustMatchAndUnknownQueryIsEmpty() {
        val c = channel("dw", "دویچه‌وله", "DW English", Category.NEWS)
        assertEquals(listOf(c), LiveChannelSearch.find(listOf(c), "english dw") { true })
        assertTrue(LiveChannelSearch.find(listOf(c), "english cnn") { true }.isEmpty())
    }
    @Test fun actualCatalogueRetainsEnglishNamesAndProgrammeIdentity() {
        val catalogue = CatalogueParser.parse(java.io.File("../channels.json").readBytes())
        assertEquals("IRIB TV3", catalogue.channels.single { it.id == "tv3" }.englishName)
        assertTrue(catalogue.channels.single { it.id == "persian-chess" }.isProgramme)
        assertFalse(catalogue.channels.single { it.id == "tv3" }.isProgramme)
    }
}
