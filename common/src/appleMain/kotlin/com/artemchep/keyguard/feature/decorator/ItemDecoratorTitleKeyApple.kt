@file:OptIn(ExperimentalForeignApi::class)

package com.artemchep.keyguard.feature.decorator

import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreFoundation.CFAllocatorDefault
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringCreateMutableCopy
import platform.CoreFoundation.CFStringCreateWithCString
import platform.CoreFoundation.CFStringGetCharacterAtIndex
import platform.CoreFoundation.CFStringGetLength
import platform.CoreFoundation.CFStringTransform
import platform.CoreFoundation.kCFStringEncodingUTF8
import platform.CoreFoundation.kCFStringTransformStripCombiningMarks
import platform.CoreFoundation.kCFStringTransformToLatin
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.languageCode

@OptIn(ExperimentalForeignApi::class)
@Suppress("ReturnCount") // One early exit per guard: letter, locale, allocation, transform.
internal actual fun decoratorTitleKey(title: String): Char? {
    val char = title.firstOrNull()
        ?.uppercaseChar()
        ?: return null
    if (char in 'A'..'Z') return char
    if (!char.isLetter()) return null
    // Follow the device locale: only a Chinese locale orders Han characters
    // by pinyin.
    if (NSLocale.currentLocale.languageCode != "zh") return null
    // 汉 -> "hàn" -> "han" -> 'h'. A character the transliteration does not
    // turn into a Latin letter gets no letter bucket.
    val cfString = CFStringCreateWithCString(CFAllocatorDefault, char.toString(), kCFStringEncodingUTF8)
        ?: return null
    val mutable = CFStringCreateMutableCopy(CFAllocatorDefault, CFStringGetLength(cfString), cfString)
    CFRelease(cfString)
    if (mutable == null) return null
    return try {
        CFStringTransform(mutable, null, kCFStringTransformToLatin, false)
        CFStringTransform(mutable, null, kCFStringTransformStripCombiningMarks, false)
        val latin = CFStringGetCharacterAtIndex(mutable, 0).toChar()
        latin.uppercaseChar()
            .takeIf { it in 'A'..'Z' }
    } finally {
        CFRelease(mutable)
    }
}
