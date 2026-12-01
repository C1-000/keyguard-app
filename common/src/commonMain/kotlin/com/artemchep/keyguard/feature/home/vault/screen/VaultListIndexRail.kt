package com.artemchep.keyguard.feature.home.vault.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artemchep.keyguard.feature.home.vault.model.VaultItem2
import com.artemchep.keyguard.ui.MediumEmphasisAlpha
import com.artemchep.keyguard.ui.theme.combineAlpha
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val RAIL_MIN_SECTIONS = 4
private const val RAIL_LINGER_MILLIS = 1_000L

/** Below this alpha the strip counts as hidden and stops drawing. */
private const val RAIL_HIDDEN_ALPHA = 0.01f

/** A compact strip like the system index bar: ~one line per letter, not a full-screen spread. */
private val RAIL_SLOT_HEIGHT = 16.dp
private val RAIL_MAX_HEIGHT = 420.dp

/** The letter preview while dragging: a bubble left of the strip, at the finger. */
private val PREVIEW_SIZE = 56.dp
private val PREVIEW_END_PADDING = 36.dp // strip width (28) + gap (8)

/** A letter the rail can jump to and the index of its section item in the list. */
private data class VaultListIndexRailSlot(
    val key: Char,
    val index: Int,
)

/**
 * The A-Z quick jump rail for the vault list, over the right edge. It appears
 * while the list scrolls, follows the finger to a letter and jumps the list to
 * that section, and fades out shortly after the interaction ends.
 *
 * [contentPadding] keeps it clear of the top bar and the FAB — the overlay
 * otherwise spans the area the collapsing toolbar floats over.
 */
@Composable
internal fun VaultListIndexRailOverlay(
    list: List<VaultItem2>,
    listState: LazyListState,
    contentPadding: PaddingValues,
) {
    val slots = remember(list) {
        list.mapIndexedNotNull { index, model ->
            (model as? VaultItem2.Section)
                ?.takeIf { it.id.startsWith("decorator.title.") }
                ?.let {
                    VaultListIndexRailSlot(
                        key = it.id.removePrefix("decorator.title.").firstOrNull() ?: '#',
                        index = index,
                    )
                }
        }
    }
    if (slots.size < RAIL_MIN_SECTIONS) {
        return
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        VaultListIndexRail(
            slots = slots,
            listState = listState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 2.dp),
        )
    }
}

@Suppress("LongMethod", "CyclomaticComplexMethod") // The strip, its gestures and the preview are one widget.
@Composable
private fun VaultListIndexRail(
    slots: List<VaultListIndexRailSlot>,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var activeSlot by remember(slots) { mutableStateOf(-1) }
    var linger by remember { mutableStateOf(false) }
    var previewY by remember { mutableStateOf(0f) }
    var railHeightPx by remember { mutableStateOf(0f) }

    val scrolled = listState.isScrollInProgress
    LaunchedEffect(scrolled, dragging) {
        if (scrolled || dragging) {
            linger = true
        } else {
            delay(RAIL_LINGER_MILLIS)
            linger = false
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (linger) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "vaultListIndexRailAlpha",
    )
    if (alpha <= RAIL_HIDDEN_ALPHA && !dragging) {
        return
    }

    fun slotAt(
        position: Int,
        force: Boolean,
    ) {
        val slot = position.coerceIn(0, slots.lastIndex)
        if (!force && slot == activeSlot) {
            return
        }
        activeSlot = slot
        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            listState.scrollToItem(slots[slot].index)
        }
    }

    // One line per letter, capped: a thumb sweeps a short strip that stays
    // in the middle of the screen instead of spreading under the toolbar.
    val railHeight = minOf(RAIL_SLOT_HEIGHT * slots.size, RAIL_MAX_HEIGHT)
    val previewSizePx = with(LocalDensity.current) { PREVIEW_SIZE.toPx() }
    // Centre the bubble on the finger, clamped to the strip.
    val previewTopPx = (previewY - previewSizePx / 2f)
        .coerceIn(0f, (railHeightPx - previewSizePx).coerceAtLeast(0f))

    Box(
        modifier = modifier
            .width(28.dp)
            .height(railHeight)
            .onSizeChanged { railHeightPx = it.height.toFloat() }
            .graphicsLayer {
                this.alpha = alpha
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Touches only land while the rail is visible, so a scroll
                // that merely brushes the edge never jumps the list.
                .pointerInput(slots, linger) {
                    if (!linger) return@pointerInput
                    detectTapGestures { offset ->
                        // A tap always jumps, even to the letter it is already on.
                        slotAt((offset.y / size.height * slots.size).toInt(), force = true)
                    }
                }
                .pointerInput(slots, linger) {
                    if (!linger) return@pointerInput
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            previewY = change.position.y
                            slotAt((change.position.y / size.height * slots.size).toInt(), force = false)
                        },
                        onDragStart = { offset ->
                            dragging = true
                            previewY = offset.y
                            slotAt((offset.y / size.height * slots.size).toInt(), force = true)
                        },
                        onDragEnd = {
                            dragging = false
                        },
                        onDragCancel = {
                            dragging = false
                        },
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            slots.forEachIndexed { index, slot ->
                Box(
                    modifier = Modifier
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = slot.key.toString(),
                        fontSize = 10.sp,
                        fontWeight = if (index == activeSlot) FontWeight.Bold else FontWeight.Normal,
                        color = LocalContentColor.current
                            .combineAlpha(if (index == activeSlot) 1f else MediumEmphasisAlpha),
                    )
                }
            }
        }

        // The letter under the finger while dragging; it keeps the last
        // letter while fading out after the finger lifts.
        AnimatedVisibility(
            visible = dragging,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(0, previewTopPx.roundToInt()) }
                .padding(end = PREVIEW_END_PADDING),
        ) {
            Box(
                modifier = Modifier
                    .size(PREVIEW_SIZE)
                    .shadow(4.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = (slots.getOrNull(activeSlot)?.key ?: '#').toString(),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
