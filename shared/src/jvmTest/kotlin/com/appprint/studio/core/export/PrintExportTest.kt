package com.appprint.studio.core.export

import com.appprint.studio.core.model.CardItem
import com.appprint.studio.core.model.SheetFrame
import java.io.File
import kotlin.test.Test

/**
 * Writes a real generated print sheet so the layout can be inspected in a browser and compared
 * with the reference HTML file supplied by the designer. Not an assertion test — a visual probe.
 */
class PrintExportTest {

    private fun card(id: Long, x: Float, y: Float, w: Float, h: Float) = CardItem(
        id = id,
        typeKey = "custom",
        name = "photo-$id",
        baseWidthMm = w,
        baseHeightMm = h,
        widthMm = w,
        heightMm = h,
        xMm = x,
        yMm = y,
        page = 0,
    )

    @Test
    fun writesPrintPreview() {
        val redPng = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8DwHwAFAAH/q842iQAAAABJRU5ErkJggg=="
        val cards = listOf(
            card(1, 10f, 10f, 90f, 71f),
            card(2, 105f, 10f, 90f, 71f),
            card(3, 10f, 90f, 90f, 71f),
            card(4, 105f, 90f, 90f, 71f),
        )
        val html = HtmlExport.build(listOf(cards), 210f, 297f, 10f, SheetFrame()) { redPng }
        val out = File("build/print-preview.html")
        out.parentFile?.mkdirs()
        out.writeBytes(html)
        println("print preview written to ${out.absolutePath}")
    }
}
