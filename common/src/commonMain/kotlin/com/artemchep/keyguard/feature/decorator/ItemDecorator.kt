package com.artemchep.keyguard.feature.decorator

import com.artemchep.keyguard.common.usecase.DateFormatter
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.monthsUntil

interface ItemDecorator<out Generic, in Value> {
    suspend fun getOrNull(item: Value): Generic?
}

object ItemDecoratorNone : ItemDecorator<Nothing, Any> {
    override suspend fun getOrNull(item: Any) = null
}

class ItemDecoratorDate<Generic, Value>(
    private val dateFormatter: DateFormatter,
    private val selector: (Value) -> Instant?,
    private val factory: (String, String) -> Generic,
) : ItemDecorator<Generic, Value> {
    private val past = Instant.fromEpochMilliseconds(0L)

    /**
     * Last shown month, used to not repeat the sections
     * if it stays the same.
     */
    private var lastMonths: Int? = null

    override suspend fun getOrNull(item: Value): Generic? {
        val instant = selector(item) ?: return null
        val months = instant
            .monthsUntil(past, TimeZone.UTC)
        if (months == lastMonths) {
            return null
        }

        lastMonths = months

        val text = dateFormatter.formatDateShort(instant)
        return factory(
            "decorator.date.$months",
            text,
        )
    }
}

class ItemDecoratorTitle<Generic, Value>(
    private val selector: (Value) -> String?,
    private val factory: (String, String) -> Generic,
) : ItemDecorator<Generic, Value> {
    /**
     * Last shown character, used to not repeat the sections
     * if it stays the same.
     */
    private var lastChar: Char? = null

    override suspend fun getOrNull(item: Value): Generic? {
        // The bucket follows the device locale, so Chinese titles group by
        // their pinyin letter instead of one group per character. Titles
        // without a letter bucket land in the common '#' section.
        val char = selector(item)
            ?.let(::decoratorTitleKey)
            ?: '#'
        if (char == lastChar) {
            return null
        }

        lastChar = char
        return factory(
            "decorator.title.$char",
            char.toString(),
        )
    }
}
