package com.artemchep.keyguard.feature.home.vault.search.sort

import com.artemchep.keyguard.feature.decorator.decoratorTitleKey

internal expect fun compareAlphabetically(a: String, b: String): Int

/**
 * Compares like [compareAlphabetically], but ranks the section letter first —
 * the very letter [decoratorTitleKey] groups the title under — and only uses
 * the collation to order titles *within* one letter.
 *
 * The collation and the section buckets do not have to agree on where Han
 * characters sit relative to Latin ones (some put every Han character in one
 * block, the buckets spread them over A-Z), and a section header whose letter
 * repeats later in the list is dropped as a duplicate, dragging the second
 * run of items into a neighbouring group. Ranking by the bucket letter makes
 * the sequence of letters non-decreasing by construction, so every group is
 * contiguous on every engine.
 */
internal fun compareAlphabeticallyRanked(a: String, b: String): Int {
    val rankA = sectionRank(a)
    val rankB = sectionRank(b)
    if (rankA != rankB) return rankA.compareTo(rankB)
    return compareAlphabetically(a, b)
}

/** The section letter as a sort rank; titles without one share the first rank. */
private fun sectionRank(title: String): Char =
    title.firstOrNull()
        ?.let { decoratorTitleKey(it.toString()) }
        ?: NO_SECTION_LETTER

/** A space sorts before 'A', so digits and scripts without a letter bucket lead the list. */
private const val NO_SECTION_LETTER = ' '
