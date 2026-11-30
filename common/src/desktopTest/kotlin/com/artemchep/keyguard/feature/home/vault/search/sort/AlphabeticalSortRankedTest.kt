package com.artemchep.keyguard.feature.home.vault.search.sort

import com.artemchep.keyguard.feature.decorator.decoratorTitleKey
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The alphabetical order must be monotonic in the section letter: if the
 * collation splits one letter's items (Han in one block, Latin in another),
 * the letter's header repeats and the duplicate is dropped, dragging the
 * second run of items into a neighbouring group.
 */
class AlphabeticalSortRankedTest {
    private val originalLocale = Locale.getDefault()

    @BeforeTest
    fun setup() {
        Locale.setDefault(Locale.SIMPLIFIED_CHINESE)
    }

    @AfterTest
    fun teardown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `section letters never go backwards along the sort order`() {
        val items = listOf(
            "Apple",
            "百度",
            "Bitcoin",
            "北京",
            "Chrome",
            "微信",
            "Twitter",
            "淘宝",
            "Zulu",
            "安",
            "123 Helper",
            "字节跳动",
            "zebra",
        )
        val sorted = items.sortedWith { a, b -> AlphabeticalSort.compareStr(a, b) }
        val ranks = sorted.map { title ->
            title.firstOrNull()?.let { decoratorTitleKey(it.toString()) } ?: ' '
        }
        for (i in 1..ranks.lastIndex) {
            assertTrue(
                ranks[i - 1] <= ranks[i],
                "section letter went backwards at '${sorted[i]}': " +
                    "${ranks[i - 1]} then ${ranks[i]} in $sorted",
            )
        }
        // The reported bug: 淘宝 and Twitter share T and must sit in one run.
        val tRun = sorted.indices.filter { ranks[it] == 'T' }
        assertEquals(
            tRun.last() - tRun.first() + 1,
            tRun.size,
            "T items are not adjacent: $sorted",
        )
        // Titles without a letter bucket lead the list.
        assertEquals(' ', ranks.first())
    }
}
