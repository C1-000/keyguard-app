package com.artemchep.keyguard.feature.decorator

import android.icu.text.AlphabeticIndex
import java.util.Locale

private val indexThreadLocal = ThreadLocal.withInitial {
    AlphabeticIndex(Locale.getDefault())
}

internal actual fun decoratorTitleKey(title: String): Char? = runCatching {
    // Fast path: Latin letters bucket to themselves.
    title.firstOrNull()
        ?.uppercaseChar()
        ?.takeIf { it in 'A'..'Z' }
        ?.let { return it }

    // The index buckets every character the way the device locale sorts
    // them: pinyin letters for Chinese, the overflow bucket ('...') for
    // scripts it does not label.
    val index = indexThreadLocal.get()
    val label = index.getBucket(index.getBucketIndex(title)).label
    label.singleOrNull()
        ?.uppercaseChar()
        ?.takeIf { it in 'A'..'Z' }
}.getOrNull()
