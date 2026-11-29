package com.artemchep.keyguard.feature.decorator

/**
 * Resolves the index letter that [title] is grouped under, following the
 * device locale: Latin letters map to themselves, and scripts that the locale
 * orders alphabetically (Chinese under a Chinese locale -> pinyin) map to
 * their letter. Returns null when there is no letter bucket; the caller
 * renders that as the common '#' section.
 */
internal expect fun decoratorTitleKey(title: String): Char?
