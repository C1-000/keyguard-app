package com.artemchep.keyguard.feature.decorator

import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The JVM desktop implementation buckets with the device locale; the tests
 * pin the locale the way a device would.
 */
class ItemDecoratorTitleKeyTest {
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
    fun `latin letters bucket to themselves`() {
        assertEquals('A', decoratorTitleKey("Apple"))
        assertEquals('A', decoratorTitleKey("apple"))
        assertEquals('Z', decoratorTitleKey("zoo"))
    }

    @Test
    fun `chinese titles bucket by pinyin`() {
        assertEquals('B', decoratorTitleKey("北京"))
        assertEquals('H', decoratorTitleKey("华为"))
        assertEquals('Z', decoratorTitleKey("字符"))
        assertEquals('W', decoratorTitleKey("微信"))
        // Tone-boundary regressions: the anchor of a letter must be the very
        // first character of that letter, or a lower-tone neighbour (哒, 咔,
        // 趴, 丫) used to fall into the previous bucket.
        assertEquals('D', decoratorTitleKey("达"))
        assertEquals('K', decoratorTitleKey("咖"))
        assertEquals('Y', decoratorTitleKey("压"))
        assertEquals('P', decoratorTitleKey("啪"))
    }

    @Test
    fun `non letters have no letter bucket`() {
        assertNull(decoratorTitleKey("123 abc"))
        assertNull(decoratorTitleKey(""))
    }

    @Test
    fun `non chinese locale has no bucket for han characters`() {
        Locale.setDefault(Locale.ENGLISH)
        assertNull(decoratorTitleKey("北京"))
        assertEquals('A', decoratorTitleKey("Apple"))
    }
}
