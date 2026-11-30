package com.artemchep.keyguard.feature.decorator

import java.text.Collator
import java.util.Locale

private val collatorThreadLocal = ThreadLocal.withInitial {
    Collator.getInstance().apply {
        strength = Collator.PRIMARY
        decomposition = Collator.CANONICAL_DECOMPOSITION
    }
}

internal actual fun decoratorTitleKey(title: String): Char? = runCatching {
    val char = title.firstOrNull()
        ?.uppercaseChar()
        ?: return null
    if (char in 'A'..'Z') return char
    if (!char.isLetter()) return null
    // Follow the device locale: only a Chinese locale orders Han characters
    // by pinyin, which the anchor search below resolves. Stroke-order
    // locales (zh_TW, zh_HK) do not fit it either.
    val locale = Locale.getDefault()
    if (!locale.language.equals("zh", ignoreCase = true) ||
        locale.country.equals("TW", ignoreCase = true) ||
        locale.country.equals("HK", ignoreCase = true)
    ) {
        return null
    }
    val collator = collatorThreadLocal.get()
    val str = char.toString()
    // The pinyin of every Han character sorts between "a" (inclusive) and
    // "zz" (exclusive); scripts outside that range get no letter bucket.
    if (collator.compare(str, "a") < 0 || collator.compare(str, "zz") >= 0) {
        return null
    }
    // The bucket is the last letter anchor the character sorts after:
    // 汉 (hàn) sorts after "h" ("h" ends first) and before "i", so 'H'.
    var low = 0
    var high = 'z' - 'a'
    while (low < high) {
        val mid = (low + high + 1) / 2
        val anchor = ('a' + mid).toString()
        if (collator.compare(str, anchor) > 0) low = mid else high = mid - 1
    }
    return ('a' + low).uppercaseChar()
}.getOrNull()
