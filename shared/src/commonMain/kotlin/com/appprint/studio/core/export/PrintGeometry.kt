package com.appprint.studio.core.export

import com.appprint.studio.core.model.CardItem
import com.appprint.studio.core.model.CropRect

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

    /** Cover restricted to a card's manual crop rect, expressed in full-image normalized coords. */
    fun cover(card: CardItem, imageWidth: Int, imageHeight: Int, boxWidth: Float, boxHeight: Float): Cover {
        val crop = card.crop
        if (crop == null || crop.isIdentity || crop.width <= 0f || crop.height <= 0f) {
            return cover(imageWidth, imageHeight, boxWidth, boxHeight)
        }
        val cw = crop.width.coerceIn(0.01f, 1f)
        val ch = crop.height.coerceIn(0.01f, 1f)
        val l = crop.left.coerceIn(0f, 1f - cw)
        val t = crop.top.coerceIn(0f, 1f - ch)
        // Cover inside the cropped region, then map back into the full image.
        val inner = cover(
            maxOf(1, (cw * imageWidth).toInt()),
            maxOf(1, (ch * imageHeight).toInt()),
            boxWidth, boxHeight,
        )
        return Cover(
            x = l + inner.x * cw,
            y = t + inner.y * ch,
            width = inner.width * cw,
            height = inner.height * ch,
        )
    }

    /** Centered crop that matches the card's own aspect ratio — «auto-fit to name-card size». */
    fun fitToCard(imageWidth: Int, imageHeight: Int, cardWidthMm: Float, cardHeightMm: Float): CropRect? {
        if (imageWidth <= 0 || imageHeight <= 0 || cardWidthMm <= 0f || cardHeightMm <= 0f) return null
        val imageRatio = imageWidth.toFloat() / imageHeight
        val cardRatio = cardWidthMm / cardHeightMm
        val w = if (imageRatio > cardRatio) cardRatio / imageRatio else 1f
        val h = if (imageRatio > cardRatio) 1f else imageRatio / cardRatio
        return CropRect((1f - w) / 2f, (1f - h) / 2f, (1f + w) / 2f, (1f + h) / 2f)
    }

    /** Total visual rotation including the free angle and the enhance tilt, on every platform. */
    fun rotationDegrees(card: CardItem): Float = card.totalRotation + card.enhance.tilt

    /** Image-space dimensions after the card's right-angle rotation. */
    fun innerSize(card: CardItem, cardWidthPx: Float, cardHeightPx: Float): Pair<Float, Float> =
        if (card.rotation % 180 != 0) cardHeightPx to cardWidthPx else cardWidthPx to cardHeightPx
}
