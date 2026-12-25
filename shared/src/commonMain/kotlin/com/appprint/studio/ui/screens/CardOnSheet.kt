package com.appprint.studio.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.appprint.studio.core.export.PrintGeometry
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appprint.studio.core.image.EnhanceMath
import com.appprint.studio.core.model.CardItem
import com.appprint.studio.core.platform.rememberCardBitmap
import com.appprint.studio.ui.TabatiViewModel
import com.appprint.studio.ui.TabatiUiState
import com.appprint.studio.ui.theme.contrastingTextColor
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.TimeSource

private const val DP_PER_MM = 3.7795276f

/**
 * One card on the sheet — ported from the HTML `card-item`:
 *
 *  - the outer box is the card's *footprint* (`w × h`, already swapped for 90°/270°) and
 *    rotates ONLY by `freeRotation + enhance.tilt` (HTML line 2672);
 *  - the inner content keeps the physical photo size and rotates by the right-angle
 *    `rotation` (HTML lines 2690–2699) — never both on the same layer;
 *  - pointer deltas arrive in the rotated local frame, so move/resize convert them back
 *    to screen space before touching millimetres — this is what keeps the drag 1:1;
 *  - rotation is computed in window coordinates from the card centre captured at
 *    pointer-down, exactly like the HTML `atan2(clientY - centerY, clientX - centerX)`.
 */
@Composable
internal fun CardOnSheet(
    card: CardItem,
    state: TabatiUiState,
    viewModel: TabatiViewModel,
    dpPerMm: Float,
    zoom: Float = 1f,
    onLongPressAnchor: (androidx.compose.ui.geometry.Rect?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val selected = card.id == state.selectedCardId
    val currentCard by rememberUpdatedState(card)
    val currentSelected by rememberUpdatedState(selected)

    // HTML: transform rotate(card.freeRotation + (compareBefore ? 0 : enhance.tilt))
    val outerAngle = card.freeRotation + if (state.compareBefore) 0f else card.enhance.tilt

    // Gesture closures live for the whole pointerInput lifetime, so live values must be
    // read through State — otherwise a zoom/rotation change leaves the drag maths stale.
    val currentZoom by rememberUpdatedState(zoom)
    val currentAngle by rememberUpdatedState(outerAngle)
    val currentDpPerMm by rememberUpdatedState(dpPerMm)
    // Unrotated layout coordinates of the card box — used for the screen-space rotate maths.
    var cardCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = modifier
            .testTag("card-${card.id}")
            .offset {
                IntOffset(
                    (card.xMm * dpPerMm * density.density).roundToInt(),
                    (card.yMm * dpPerMm * density.density).roundToInt(),
                )
            }
            .size((card.widthMm * dpPerMm).dp, (card.heightMm * dpPerMm).dp)
            .then(
                if (selected) {
                    // design .card-item.is-selected: box-shadow 0 14px 32px rgba(0,108,71,.32)
                    Modifier.shadow(
                        16.dp,
                        RectangleShape,
                        clip = false,
                        ambientColor = Color(0xFF006C47).copy(alpha = 0.32f),
                        spotColor = Color(0xFF006C47).copy(alpha = 0.32f),
                    )
                } else {
                    Modifier
                },
            )
            // Coordinates BEFORE the rotation layer = stable, unrotated card rect in window space.
            .onGloballyPositioned { cardCoordinates = it }
            .graphicsLayer { rotationZ = outerAngle }
            // ONE unified per-card gesture set, copied from the HTML `startPointerAction`:
            //  • pointer-down selects immediately (the HTML does `setSelectedId(card.id)`);
            //  • a 430 ms hold without moving opens the context sheet;
            //  • movement past 5 screen px starts a 1:1 drag.
            // Deltas are in the card's local (rotated, pre-zoom) frame, so they are rotated
            // back with `outerAngle` and divided by the true dp/mm. This avoids the moving-node
            // feedback that made the old window-space maths lag or reverse direction.
            .pointerInput(card.id) {
                // awaitEachGesture matters: a bare awaitPointerEventScope runs once and
                // completes, after which the card ignores all further taps/drags.
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    val pointerId = down.id
                    val wasSelected = currentSelected
                    viewModel.selectCard(card.id)
                    val startX = currentCard.xMm
                    val startY = currentCard.yMm
                    var movedX = 0f
                    var movedY = 0f
                    var accumulated = Offset.Zero
                    var moved = false
                    var longPressSent = false
                    val startedAt = TimeSource.Monotonic.markNow()
                    // 5 CSS px on screen == 5/zoom local px (local coords are pre-zoom).
                    val moveThreshold = 5f / currentZoom.coerceAtLeast(0.01f)
                    while (true) {
                        // One absolute deadline, so touch jitter cannot postpone the long press.
                        val remaining = 430L - startedAt.elapsedNow().inWholeMilliseconds
                        val timeout = if (moved || longPressSent) Long.MAX_VALUE
                        else remaining.coerceAtLeast(1L)
                        val event = withTimeoutOrNull(timeout) {
                            awaitPointerEvent(PointerEventPass.Main)
                        }
                        if (event == null) {
                            longPressSent = true
                            // Keep the card selected and open quick actions (never deselect on long-press).
                            onLongPressAnchor(cardCoordinates?.boundsInRoot())
                            viewModel.openLongPressSheet(card.id)
                            continue
                        }
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        // Rotate/resize handles are children: when they consume the event,
                        // this card-drag gesture must stay out of the way.
                        if (change.isConsumed) break
                        // Pinch has priority — stop the drag as soon as a second finger lands.
                        if (event.changes.count { it.pressed } > 1) break
                        if (!change.pressed) {
                            // Consume the up so the canvas' empty-area tap cannot deselect
                            // the card right after a press.
                            change.consume()
                            break
                        }
                        val localDelta = change.position - change.previousPosition
                        accumulated += localDelta
                        if (!moved && accumulated.getDistance() > moveThreshold) moved = true
                        if (moved && !longPressSent) {
                            val rad = currentAngle * PI / 180.0
                            val cosA = cos(rad).toFloat()
                            val sinA = sin(rad).toFloat()
                            val scale = currentDpPerMm * density.density
                            movedX += (localDelta.x * cosA - localDelta.y * sinA) / scale
                            movedY += (localDelta.x * sinA + localDelta.y * cosA) / scale
                            viewModel.moveCard(card.id, startX + movedX, startY + movedY)
                        }
                        change.consume()
                    }
                }
            },
    ) {
        val isRightAngle = card.rotation % 180 != 0
        val innerW = if (isRightAngle) card.heightMm else card.widthMm
        val innerH = if (isRightAngle) card.widthMm else card.heightMm

        // Inner content — physical photo size, rotated only by the right-angle rotation.
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size((innerW * dpPerMm).dp, (innerH * dpPerMm).dp)
                .graphicsLayer { rotationZ = card.rotation.toFloat() }
                .background(if (card.typeKey == "passport") Color(0xFF17365A) else Color(0xFFFDFAF1))
                .clip(androidx.compose.ui.graphics.RectangleShape),
        ) {
            val bitmap = card.imageUri?.let { rememberCardBitmap(it) }
            if (bitmap != null) {
                // Source rectangle honours manual crop + cover; no distortion, no empty borders.
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val dstW = size.width.roundToInt().coerceAtLeast(1)
                    val dstH = size.height.roundToInt().coerceAtLeast(1)
                    val src = PrintGeometry.cover(card, bitmap.width, bitmap.height, size.width, size.height)
                    val sx = (src.x * bitmap.width).roundToInt().coerceAtLeast(0)
                    val sy = (src.y * bitmap.height).roundToInt().coerceAtLeast(0)
                    val sw = ((src.width * bitmap.width).roundToInt()).coerceIn(1, bitmap.width - sx)
                    val sh = ((src.height * bitmap.height).roundToInt()).coerceIn(1, bitmap.height - sy)
                    drawImage(
                        image = bitmap,
                        srcOffset = IntOffset(sx, sy),
                        srcSize = IntSize(sw, sh),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(dstW, dstH),
                        colorFilter = enhanceColorFilterOrNull(card.enhance, state.compareBefore),
                    )
                }
            } else {
                SampleCardArt(card = card)
            }
        }

        if (selected) {
            // design: outline 2.5px primary + outline-offset 2px — drawn OUTSIDE the card
            // bounds (a plain Box child would be coerced to the parent's fixed constraints).
            val selColor = MaterialTheme.colorScheme.primary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gap = 2.dp.toPx()
                val stroke = 2.5.dp.toPx()
                val inset = gap + stroke / 2f
                drawRect(
                    color = selColor,
                    topLeft = Offset(-inset, -inset),
                    size = Size(size.width + inset * 2, size.height + inset * 2),
                    style = Stroke(width = stroke),
                )
            }
        }

        // design: card badges — size+angle / auto-fix / enhanced
        com.appprint.studio.ui.components.CardBadges(card = card, modifier = Modifier.fillMaxSize())

        // card frame (the printed border on the physical card)
        if (state.settings.frame.card && card.border && state.settings.frame.colorHex != 0L && state.settings.frame.thickness > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val frame = state.settings.frame
                val dash = when (frame.style) {
                    com.appprint.studio.core.model.FrameStyle.SOLID -> null
                    com.appprint.studio.core.model.FrameStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
                    com.appprint.studio.core.model.FrameStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(1.5f, 6f), 0f)
                }
                drawRect(
                    color = Color(frame.colorHex),
                    style = Stroke(width = (frame.thickness * 1.9f).coerceAtLeast(1.4f), pathEffect = dash),
                )
            }
        }
        // per-card cut guide (red dashed, 1.2 mm beyond the card edge)
        if (state.settings.frame.guides && card.guides) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bleed = 1.2f * dpPerMm * density.density
                drawRect(
                    color = Color(0xFFB32638).copy(alpha = 0.75f),
                    topLeft = Offset(-bleed, -bleed),
                    size = androidx.compose.ui.geometry.Size(size.width + bleed * 2, size.height + bleed * 2),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                    ),
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = selected,
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 500f)) +
                androidx.compose.animation.scaleIn(initialScale = 0.92f, animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.82f, stiffness = 500f)),
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.spring(dampingRatio = 0.92f, stiffness = 700f)) +
                androidx.compose.animation.scaleOut(targetScale = 0.92f, animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.92f, stiffness = 700f)),
        ) {
            // A reused composition slot must never inherit card #2's captured centre/angle.
            key(card.id) {
                // rotate handle — floats 36dp above the card with a 2dp × 8dp stem
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-36).dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RotateHandle(
                        card = card,
                        selectedCardId = state.selectedCardId,
                        viewModel = viewModel,
                        dpPerMm = dpPerMm,
                        cardCoordinates = { cardCoordinates },
                    )
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(8.dp)
                            .background(MaterialTheme.colorScheme.secondary),
                    )
                }
                ResizeHandle(
                    card = card,
                    viewModel = viewModel,
                    dpPerMm = dpPerMm,
                    compareBefore = state.compareBefore,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 8.dp, y = 8.dp),
                )
            }
        }
    }
}

/**
 * Circular drag handle that rotates the card around its centre.
 * The angle is computed in WINDOW space (like HTML `clientX/clientY`), so a snap that
 * swaps the footprint cannot make the angle jump mid-gesture.
 */
@Composable
private fun RotateHandle(
    card: CardItem,
    selectedCardId: Long?,
    viewModel: TabatiViewModel,
    dpPerMm: Float,
    cardCoordinates: () -> LayoutCoordinates?,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val currentCard by rememberUpdatedState(card)
    // Read the target at drag time; never trust a captured card id from a reused slot.
    val targetId by rememberUpdatedState(selectedCardId ?: card.id)
    val scheme = MaterialTheme.colorScheme
    var liveAngle by remember { mutableStateOf<String?>(null) }
    var handleCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var startCentre by remember { mutableStateOf<Offset?>(null) }

    Box(contentAlignment = Alignment.Center) {
        liveAngle?.let { ang ->
            Text(
                text = ang,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-18).dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(MaterialTheme.colorScheme.onSurface)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Box(
            modifier = modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(scheme.secondary)
                .onGloballyPositioned { handleCoordinates = it }
                .pointerInput(card.id) {
                    detectDragGestures(
                        onDragStart = {
                            val coords = cardCoordinates()
                            startCentre = coords?.let {
                                it.localToWindow(Offset(it.size.width / 2f, it.size.height / 2f))
                            }
                        },
                        onDragEnd = { liveAngle = null; startCentre = null },
                        onDragCancel = { liveAngle = null; startCentre = null },
                        onDrag = { change, _ ->
                            change.consume()
                            val c = currentCard
                            val centre = startCentre
                            val handle = handleCoordinates
                            val raw = if (centre != null && handle != null) {
                                // localToWindow applies the card's free rotation for us.
                                val pointer = handle.localToWindow(change.position)
                                (
                                    atan2(
                                        (pointer.y - centre.y).toDouble(),
                                        (pointer.x - centre.x).toDouble(),
                                    ) * 180.0 / PI
                                    ).toFloat() + 90f
                            } else {
                                // Fallback (first frame / no coordinates yet).
                                val handleLeft = (c.widthMm * dpPerMm / 2f - 16f) * density.density
                                val handleTop = -36f * density.density
                                val px = handleLeft + change.position.x
                                val py = handleTop + change.position.y
                                val centerX = c.widthMm * dpPerMm / 2f * density.density
                                val centerY = c.heightMm * dpPerMm / 2f * density.density
                                (
                                    atan2((py - centerY).toDouble(), (px - centerX).toDouble()) * 180.0 / PI
                                    ).toFloat() + 90f
                            }
                            val applied = viewModel.setCardAngle360(targetId, raw, magneticSnap = true)
                            liveAngle = "${applied.toInt()}°"
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Autorenew,
                contentDescription = null,
                tint = scheme.onSecondary,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

/** Corner drag handle — resizes in millimetres (min 20 mm). */
@Composable
private fun ResizeHandle(
    card: CardItem,
    viewModel: TabatiViewModel,
    dpPerMm: Float,
    compareBefore: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val currentCard by rememberUpdatedState(card)
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(scheme.primary)
            .pointerInput(card.id) {
                var startW = 0f
                var startH = 0f
                var grownW = 0f
                var grownH = 0f
                detectDragGestures(
                    onDragStart = {
                        startW = currentCard.widthMm
                        startH = currentCard.heightMm
                        grownW = 0f
                        grownH = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val c = currentCard
                        val angle = c.freeRotation + if (compareBefore) 0f else c.enhance.tilt
                        val rad = angle * PI / 180.0
                        val cosA = cos(rad).toFloat()
                        val sinA = sin(rad).toFloat()
                        val dx = dragAmount.x * cosA - dragAmount.y * sinA
                        val dy = dragAmount.x * sinA + dragAmount.y * cosA
                        val scale = dpPerMm * density.density
                        grownW += dx / scale
                        grownH += dy / scale
                        // Uniform scale from the dominant axis: the photo's aspect ratio never
                        // changes, so the whole image stays visible with no crop or borders.
                        val dw = grownW / startW.coerceAtLeast(1f)
                        val dh = grownH / startH.coerceAtLeast(1f)
                        val factor = (1f + if (kotlin.math.abs(dw) >= kotlin.math.abs(dh)) dw else dh)
                            .coerceIn(0.2f, 5f)
                        viewModel.resizeCard(
                            c.id,
                            startW * factor,
                            startH * factor,
                        )
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.SwapHoriz,
            contentDescription = null,
            tint = scheme.onPrimary,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer(rotationZ = 45f),
        )
    }
}

/** ColorMatrix approximation of the scanner pipeline — fast preview only (export does the real pass). */
private fun enhanceColorFilterOrNull(
    enhance: com.appprint.studio.core.model.EnhanceSettings,
    compareBefore: Boolean,
): ColorFilter? {
    if (compareBefore || enhance.isIdentity) return null
    val m = EnhanceMath.colorMatrixValues(enhance)
    return ColorFilter.colorMatrix(ColorMatrix(m))
}

/** Sample-art card — exactly the design's placeholder: green top bar, name, OFFICIAL caption, photo box + 1:1 tag. */
@Composable
private fun SampleCardArt(card: CardItem) {
    val isPassport = card.typeKey == "passport"
    val bg = if (isPassport) Color(0xFF17365A) else Color(0xFFFDFAF1)
    val fg = contrastingTextColor(bg)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(Color(0xFF006C47)),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = card.name,
                    color = fg,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    maxLines = 2,
                    lineHeight = 13.sp,
                )
                Text(
                    text = "OFFICIAL ID DOCUMENT • وثيقة رسمية",
                    color = fg.copy(alpha = 0.75f),
                    fontSize = 7.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 42.dp, height = 31.dp)
                        .border(1.dp, fg.copy(alpha = 0.4f), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "صورة",
                        color = fg.copy(alpha = 0.55f),
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "1:1",
                    color = fg,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
