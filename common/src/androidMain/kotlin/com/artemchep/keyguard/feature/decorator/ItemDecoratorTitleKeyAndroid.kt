package com.artemchep.keyguard.feature.decorator

import android.icu.text.AlphabeticIndex
import java.util.Locale

private val indexThreadLocal = object : ThreadLocal<AlphabeticIndex<String>>() {
    override fun initialValue(): AlphabeticIndex<String> = AlphabeticIndex(Locale.getDefault())
}

internal actual fun decoratorTitleKey(title: String): Char? = runCatching {
    val char = title.firstOrNull()?.uppercaseChar() ?: return null
    if (char in 'A'..'Z') return char
    if (!char.isLetter()) return null
    // The index buckets the title the way the device locale sorts it: pinyin
    // letters for Chinese (its collation puts the tone in the primary weight,
    // which the index accounts for), the overflow label for scripts it does
    // not label. It reads the same ICU data the list's sort collator does, so
    // the sections follow the order the items are actually in.
    val index = indexThreadLocal.get()
    val target = index.getBucketIndex(title)
    var position = 0
    for (bucket in index) {
        if (position++ == target) {
            return bucket.label
                .singleOrNull()
                ?.uppercaseChar()
                ?.takeIf { it in 'A'..'Z' }
        }
    }
    null
}.getOrNull()
