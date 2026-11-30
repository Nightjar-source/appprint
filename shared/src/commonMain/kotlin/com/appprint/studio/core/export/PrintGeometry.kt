package com.appprint.studio.core.export

import com.appprint.studio.core.model.CardItem

/**
 * One geometry source for all three raster print engines (Android, JVM/Windows, Web/Wasm).
 * Every platform draws the same card at the same place with the same cover crop — there is no
 * platform-specific image sizing any more.
 */
object PrintGeometry {

    /** Source rectangle in normalized image coordinates (0..1), covering the whole box. */
    data class Cover(val x: Float, val y: Float, val width: Float, val height: Float)

    fun cover(imageWidth: Int, imageHeight: Int, boxWidth: Float, boxHeight: Float): Cover {
        if (imageWidth <= 0 || imageHeight <= 0 || boxWidth <= 0f || boxHeight <= 0f) {
            return Cover(0f, 0f, 1f, 1f)
        }
        val scale = maxOf(boxWidth / imageWidth, boxHeight / imageHeight)
        val sw = (boxWidth / scale) / imageWidth
        val sh = (boxHeight / scale) / imageHeight
        return Cover(
            x = ((1f - sw) / 2f).coerceAtLeast(0f),
            y = ((1f - sh) / 2f).coerceAtLeast(0f),
            width = sw.coerceIn(0f, 1f),
            height = sh.coerceIn(0f, 1f),
        )
    }

    /** Total visual rotation including the free angle and the enhance tilt, on every platform. */
    fun rotationDegrees(card: CardItem): Float = card.totalRotation + card.enhance.tilt

    /** Image-space dimensions after the card's right-angle rotation. */
    fun innerSize(card: CardItem, cardWidthPx: Float, cardHeightPx: Float): Pair<Float, Float> =
        if (card.rotation % 180 != 0) cardHeightPx to cardWidthPx else cardWidthPx to cardHeightPx
}
