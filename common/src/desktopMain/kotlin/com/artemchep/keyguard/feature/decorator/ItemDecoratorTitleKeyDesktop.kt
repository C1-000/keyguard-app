package com.artemchep.keyguard.feature.decorator

import java.text.Collator
import java.util.Locale

/**
 * The lowest pinyin syllable of each initial at its lowest tone, for a device
 * that sorts Han characters by pinyin. The zh collation keeps the tone in the
 * primary weight (妈 < 马), so an anchor must be the very first character of
 * its letter or a same-syllable character of a lower tone sorts below it and
 * lands in the previous bucket. Pinyin has no i/u/v initials.
 *
 * Every anchor here is a plain high-frequency character: rare ones (婀, 咔,
 * 喔) are missing from some JDK collation data and would sort last, which
 * breaks the search for everyone else.
 */
private val HAN_ANCHORS = listOf(
    'A' to "阿", 'B' to "八", 'C' to "擦", 'D' to "搭", 'E' to "鹅", 'F' to "发",
    'G' to "嘎", 'H' to "哈", 'J' to "机", 'K' to "咖", 'L' to "拉", 'M' to "妈",
    'N' to "拿", 'O' to "哦", 'P' to "啪", 'Q' to "七", 'R' to "然", 'S' to "撒",
    'T' to "他", 'W' to "挖", 'X' to "西", 'Y' to "压", 'Z' to "匝",
)

private val collatorThreadLocal = ThreadLocal.withInitial {
    Collator.getInstance().apply {
        strength = Collator.PRIMARY
        decomposition = Collator.CANONICAL_DECOMPOSITION
    }
}

// CJK Unified Ideographs Extension A, Unified Ideographs, Compatibility Ideographs.
private const val CJK_EXT_A_FIRST = 0x3400
private const val CJK_EXT_A_LAST = 0x4DBF
private const val CJK_UNIFIED_FIRST = 0x4E00
private const val CJK_UNIFIED_LAST = 0x9FFF
private const val CJK_COMPAT_FIRST = 0xF900
private const val CJK_COMPAT_LAST = 0xFAFF

/** Stroke-order locales (zh_TW, zh_HK, zh_MO) sort Han by strokes, not pinyin. */
private val STROKE_ORDER_COUNTRIES = setOf("TW", "HK", "MO")

/** Follow the device locale: only a Chinese locale orders Han characters by pinyin. */
private fun Locale.ordersHanByPinyin(): Boolean {
    if (!language.equals("zh", ignoreCase = true)) return false
    return country.uppercase() !in STROKE_ORDER_COUNTRIES
}

/**
 * The last pinyin anchor the character still sorts after: 汉 (hàn) sorts
 * after 哈 (h) and before 机 (j), so 'H'. A character the collation data is
 * missing sorts last -> 'Z'; it also sorts last in the list, so the section
 * stays with its neighbours.
 */
private fun Collator.hanBucket(str: String): Char {
    var low = 0
    var high = HAN_ANCHORS.size - 1
    while (low < high) {
        val mid = (low + high + 1) / 2
        if (compare(str, HAN_ANCHORS[mid].second) >= 0) low = mid else high = mid - 1
    }
    return HAN_ANCHORS[low].first
}

@Suppress("ReturnCount") // One early exit per guard, as on the other platforms.
internal actual fun decoratorTitleKey(title: String): Char? {
    val char = title.firstOrNull()
        ?.uppercaseChar()
        ?: return null
    if (char in 'A'..'Z') return char
    if (!char.isLetter()) return null
    val locale = Locale.getDefault()
    if (!locale.ordersHanByPinyin()) {
        return null
    }
    val collator = collatorThreadLocal.get()
    val str = char.toString()
    if (char.code in CJK_EXT_A_FIRST..CJK_EXT_A_LAST ||
        char.code in CJK_UNIFIED_FIRST..CJK_UNIFIED_LAST ||
        char.code in CJK_COMPAT_FIRST..CJK_COMPAT_LAST
    ) {
        return collator.hanBucket(str)
    }
    // Latin letters fold onto their base at primary strength (É -> E) and sort
    // before every other script; Cyrillic, Greek and kana sort at or after
    // "zz" and get no letter bucket.
    if (collator.compare(str, "a") < 0 || collator.compare(str, "zz") >= 0) {
        return null
    }
    var low = 0
    var high = 'z' - 'a'
    while (low < high) {
        val mid = (low + high + 1) / 2
        val anchor = ('a' + mid).toString()
        if (collator.compare(str, anchor) >= 0) low = mid else high = mid - 1
    }
    return ('a' + low).uppercaseChar()
}
