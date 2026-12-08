package com.example.komposearkiv.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Pure helper converting 2-finger touchpad horizontal deltas (`scrollDelta.x`)
 * and mouse-wheel vertical deltas (`scrollDelta.y`) into horizontal scroll pixels.
 */
fun computeHorizontalWheelDeltaPx(
    scrollDelta: Offset,
    horizontalMultiplier: Float = 52f,
    verticalMultiplier: Float = 56f,
): Float = when {
    abs(scrollDelta.x) >= abs(scrollDelta.y) && abs(scrollDelta.x) > 0.001f ->
        scrollDelta.x * horizontalMultiplier
    abs(scrollDelta.y) > 0.001f ->
        scrollDelta.y * verticalMultiplier
    else -> 0f
}

/**
 * Pure helper deciding when a pointer drag crosses the horizontal swipe threshold
 * so normal clicks on Ribbon buttons still fire cleanly without interference.
 */
fun exceedsHorizontalDragSlop(
    accumulatedDx: Float,
    accumulatedDy: Float,
    slopPx: Float = 6f,
): Boolean = abs(accumulatedDx) > slopPx && abs(accumulatedDx) >= abs(accumulatedDy) * 0.75f

/**
 * Pure helper computing target scroll offset for left/right overflow chevron buttons.
 */
fun computeChevronStepTarget(
    currentValue: Int,
    maxValue: Int,
    directionForward: Boolean,
    stepPx: Int = 260,
): Int {
    if (maxValue <= 0) return 0
    val raw = if (directionForward) currentValue + stepPx else currentValue - stepPx
    return raw.coerceIn(0, maxValue)
}

/**
 * Enables desktop & laptop horizontal gesture scrolling on any horizontal toolbar or tab strip:
 * 1. **Two-finger touchpad swipe** (`scrollDelta.x`) and **Mouse wheel** (`scrollDelta.y`).
 * 2. **Click-and-drag / touch-swipe** anywhere across the strip (even starting on top of child
 *    buttons) via `PointerEventPass.Initial` drag-slop interception with smooth release inertia,
 *    while preserving instant single-click behavior on every button and dropdown.
 */
fun Modifier.horizontalGestureAndWheelScroll(
    scrollState: ScrollState,
    coroutineScope: CoroutineScope,
    dragSlopPx: Float = 6f,
): Modifier = this
    .pointerInput(scrollState) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Scroll && scrollState.maxValue > 0) {
                    val totalDelta = event.changes.fold(Offset.Zero) { acc, c -> acc + c.scrollDelta }
                    val deltaPx = computeHorizontalWheelDeltaPx(totalDelta)
                    val canMove = (deltaPx > 0f && scrollState.canScrollForward) ||
                        (deltaPx < 0f && scrollState.canScrollBackward)
                    if (canMove) {
                        scrollState.dispatchRawDelta(deltaPx)
                        event.changes.forEach { it.consume() }
                    }
                }
            }
        }
    }
    .pointerInput(scrollState, dragSlopPx) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (scrollState.maxValue <= 0) return@awaitEachGesture

            val velocityTracker = VelocityTracker()
            velocityTracker.addPosition(down.uptimeMillis, down.position)

            var prevPos = down.position
            var totalDx = 0f
            var totalDy = 0f
            var isDragging = false

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break

                if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                    if (isDragging) {
                        change.consume()
                        val vx = velocityTracker.calculateVelocity().x
                        if (abs(vx) > 140f) {
                            val flingDelta = (-vx * 0.22f).coerceIn(-680f, 680f)
                            coroutineScope.launch {
                                scrollState.animateScrollBy(
                                    value = flingDelta,
                                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                                )
                            }
                        }
                    }
                    break
                }

                val stepDx = change.position.x - prevPos.x
                val stepDy = change.position.y - prevPos.y
                prevPos = change.position
                totalDx += stepDx
                totalDy += stepDy
                velocityTracker.addPosition(change.uptimeMillis, change.position)

                if (!isDragging && exceedsHorizontalDragSlop(totalDx, totalDy, dragSlopPx)) {
                    isDragging = true
                }

                if (isDragging) {
                    change.consume()
                    if (abs(stepDx) > 0.1f) {
                        scrollState.dispatchRawDelta(-stepDx)
                    }
                }
            }
        }
    }

/**
 * Horizontal Fluent scrollable toolbar/tab container with:
 * - Touchpad two-finger swipe, mouse wheel horizontal scroll, and grab-and-drag swipe gestures.
 * - Automatic scroll reset when [resetKey] changes (e.g. switching Ribbon tabs).
 * - Subtle edge gradient fade and clickable `‹` / `›` overflow step buttons whenever content exceeds viewport width.
 */
@Composable
fun HorizontalGestureScrollStrip(
    modifier: Modifier = Modifier,
    resetKey: Any? = Unit,
    scrollState: ScrollState = rememberScrollState(),
    edgeSurfaceColor: Color = Color.White,
    chevronTint: Color = Color(0xFF334155),
    chevronPillBackground: Color = Color(0xFFF1F5F9),
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(5.dp),
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    showOverflowChevrons: Boolean = true,
    chevronStepDp: Dp = 260.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dragSlopPx = with(density) { 6.dp.toPx() }
    val stepPx = with(density) { chevronStepDp.roundToPx() }

    LaunchedEffect(resetKey) {
        if (scrollState.value != 0) {
            scrollState.scrollTo(0)
        }
    }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalGestureAndWheelScroll(
                    scrollState = scrollState,
                    coroutineScope = scope,
                    dragSlopPx = dragSlopPx,
                )
                .horizontalScroll(scrollState)
                .padding(contentPadding),
            verticalAlignment = verticalAlignment,
            horizontalArrangement = horizontalArrangement,
            content = content,
        )

        if (showOverflowChevrons && scrollState.canScrollBackward) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(30.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                edgeSurfaceColor,
                                edgeSurfaceColor.copy(alpha = 0.92f),
                                edgeSurfaceColor.copy(alpha = 0f),
                            ),
                        ),
                    ),
                contentAlignment = Alignment.CenterStart,
            ) {
                OverflowChevronButton(
                    forward = false,
                    tint = chevronTint,
                    pillBackground = chevronPillBackground,
                    onClick = {
                        val target = computeChevronStepTarget(
                            currentValue = scrollState.value,
                            maxValue = scrollState.maxValue,
                            directionForward = false,
                            stepPx = stepPx,
                        )
                        scope.launch {
                            scrollState.animateScrollTo(
                                value = target,
                                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing),
                            )
                        }
                    },
                    modifier = Modifier.padding(start = 3.dp),
                )
            }
        }

        if (showOverflowChevrons && scrollState.canScrollForward) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(30.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                edgeSurfaceColor.copy(alpha = 0f),
                                edgeSurfaceColor.copy(alpha = 0.92f),
                                edgeSurfaceColor,
                            ),
                        ),
                    ),
                contentAlignment = Alignment.CenterEnd,
            ) {
                OverflowChevronButton(
                    forward = true,
                    tint = chevronTint,
                    pillBackground = chevronPillBackground,
                    onClick = {
                        val target = computeChevronStepTarget(
                            currentValue = scrollState.value,
                            maxValue = scrollState.maxValue,
                            directionForward = true,
                            stepPx = stepPx,
                        )
                        scope.launch {
                            scrollState.animateScrollTo(
                                value = target,
                                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing),
                            )
                        }
                    },
                    modifier = Modifier.padding(end = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun OverflowChevronButton(
    forward: Boolean,
    tint: Color,
    pillBackground: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(width = 20.dp, height = 26.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(pillBackground)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(9.dp)) {
            val w = size.width
            val h = size.height
            val sw = 1.65f
            if (forward) {
                drawLine(tint, Offset(w * 0.30f, h * 0.16f), Offset(w * 0.72f, h * 0.50f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.50f), Offset(w * 0.30f, h * 0.84f), strokeWidth = sw, cap = StrokeCap.Round)
            } else {
                drawLine(tint, Offset(w * 0.70f, h * 0.16f), Offset(w * 0.28f, h * 0.50f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.28f, h * 0.50f), Offset(w * 0.70f, h * 0.84f), strokeWidth = sw, cap = StrokeCap.Round)
            }
        }
    }
}
