package com.appprint.studio.ui

/**
 * Physical geometry of the floating navigation pill.
 *
 * The pill paints six equal cells. A `Row` lays its children out from the layout-direction
 * *start*, so child 0 sits at the physical **right** edge in Arabic (RTL) and at the left in
 * LTR. The liquid droplet is painted by an explicit `Layout` placement expressed in physical
 * pixels, so the icon row and the droplet must be derived from this one function — otherwise
 * the two direction systems mirror against each other (the «pressing the right tab moves the
 * droplet left» bug that survived several formula tweaks).
 *
 * @return the physical left edge (px) of the cell holding [index] inside a pill of [widthPx]
 * cells laid out in [rtl] mode.
 */
fun navCellLeftPx(index: Int, count: Int, widthPx: Float, rtl: Boolean): Float {
    if (count <= 0 || widthPx <= 0f) return 0f
    val cell = widthPx / count
    val safeIndex = index.coerceIn(0, count - 1)
    return if (rtl) widthPx - (safeIndex + 1) * cell else safeIndex * cell
}

/** Physical center (px) of the [index] cell — the invariant the droplet must satisfy. */
fun navCellCenterPx(index: Int, count: Int, widthPx: Float, rtl: Boolean): Float =
    navCellLeftPx(index, count, widthPx, rtl) + widthPx / count / 2f

/**
 * Width of one cell. Kept separate so the droplet inset (`cell - 6dp`) and the icon slot use
 * the exact same number instead of a rounded dp conversion.
 */
fun navCellWidthPx(count: Int, widthPx: Float): Float =
    if (count <= 0) 0f else widthPx / count
