package com.appprint.studio.core.platform

import com.appprint.studio.core.model.AppTheme
import com.appprint.studio.core.model.CardItem
import com.appprint.studio.core.model.SheetSettings
import java.awt.Desktop
import java.io.File
import java.util.Base64
import java.util.prefs.Preferences

actual object PlatformActions {

    private const val PREF_NODE = "tabati"
    private const val KEY_THEME = "theme"

    actual fun loadTheme(): AppTheme {
        val raw = runCatching {
            Preferences.userRoot().node(PREF_NODE).get(KEY_THEME, AppTheme.SYSTEM.name)
        }.getOrNull()
        return runCatching { AppTheme.valueOf(raw!!) }.getOrDefault(AppTheme.SYSTEM)
    }

    actual fun saveTheme(theme: AppTheme) {
        runCatching { Preferences.userRoot().node(PREF_NODE).put(KEY_THEME, theme.name) }
    }

    // Desktop verification target: persist the snapshot through java.util.prefs too.
    actual fun saveUiSnapshot(json: String) {
        runCatching { Preferences.userRoot().node(PREF_NODE).put("ui_state", json) }
    }

    actual fun loadUiSnapshot(): String? =
        runCatching { Preferences.userRoot().node(PREF_NODE).get("ui_state", null) }.getOrNull()

    actual fun privateDir(name: String): String {
        val base = File(System.getProperty("user.home"), ".tabati/$name")
        base.mkdirs()
        return base.absolutePath
    }

    actual fun importImage(source: String): ImportedImage? {
        return runCatching {
            val src = File(source.removePrefix("file://"))
            if (!src.exists()) return null
            val dir = File(privateDir("imports"))
            val stamp = System.currentTimeMillis()
            val dest = File(dir, "import-$stamp.jpg")
            src.copyTo(dest, overwrite = true)
            val bounds = javax.imageio.ImageIO.read(dest)
            if (bounds == null) null else ImportedImage(dest.absolutePath, src.nameWithoutExtension, bounds.width, bounds.height, cropped = false)
        }.getOrNull()
    }

    actual fun displayNameOf(source: String): String? =
        File(source.removePrefix("file://")).nameWithoutExtension.takeIf { it.isNotBlank() }

    actual fun imageAsDataUri(path: String): String {
        return runCatching {
            val bytes = File(path.removePrefix("file://")).readBytes()
            if (bytes.isEmpty()) return ""
            val mime = when {
                path.endsWith(".png", ignoreCase = true) -> "image/png"
                path.endsWith(".webp", ignoreCase = true) -> "image/webp"
                else -> "image/jpeg"
            }
            "data:$mime;base64," + Base64.getEncoder().encodeToString(bytes)
        }.getOrElse { "" }
    }

    actual fun downloadToDownloads(fileName: String, bytes: ByteArray): Boolean {
        // Desktop verification build — save next to the user's real Downloads folder.
        return runCatching {
            val downloads = File(System.getProperty("user.home"), "Downloads")
            val dir = if (downloads.exists() && downloads.isDirectory) downloads else File(privateDir("downloads"))
            val file = File(dir, fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_"))
            file.writeBytes(bytes)
            true
        }.getOrDefault(false)
    }

    actual suspend fun prepareImagesForExport(cards: List<CardItem>) {
        // Desktop images are decoded from disk synchronously.
    }

    actual fun exportPdf(cards: List<CardItem>, settings: SheetSettings, pageCount: Int): ByteArray? {
        // Verification-target renderer: simple but functional — enough for local PDF smoke checks.
        return runCatching {
            val pages = (0 until pageCount).map { page ->
                val image = renderSheet(page, cards, settings)
                val out = java.io.ByteArrayOutputStream()
                javax.imageio.ImageIO.write(image, "jpg", out)
                com.appprint.studio.core.pdf.PdfBuilder.Page(
                    jpegBytes = out.toByteArray(),
                    pixelWidth = image.width,
                    pixelHeight = image.height,
                    widthPt = settings.sheetWidthMm * com.appprint.studio.core.pdf.PdfBuilder.MM_TO_PT,
                    heightPt = settings.sheetHeightMm * com.appprint.studio.core.pdf.PdfBuilder.MM_TO_PT,
                )
            }
            com.appprint.studio.core.pdf.PdfBuilder.build(pages, "tabati-print")
        }.getOrNull()
    }

    actual fun exportPng(page: Int, cards: List<CardItem>, settings: SheetSettings): ByteArray? {
        return runCatching {
            val image = renderSheet(page, cards, settings)
            val out = java.io.ByteArrayOutputStream()
            javax.imageio.ImageIO.write(image, "png", out)
            out.toByteArray()
        }.getOrNull()
    }

    private fun renderSheet(page: Int, cards: List<CardItem>, settings: SheetSettings): java.awt.image.BufferedImage {
        val dpi = 150
        val pxPerMm = dpi / 25.4f
        val w = maxOf(1, (settings.sheetWidthMm * pxPerMm).toInt())
        val h = maxOf(1, (settings.sheetHeightMm * pxPerMm).toInt())
        val image = java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.color = when (settings.frame.background) {
            com.appprint.studio.core.model.SheetBackground.WHITE -> java.awt.Color.WHITE
            com.appprint.studio.core.model.SheetBackground.OFFWHITE -> java.awt.Color(0xFDFAF1)
            com.appprint.studio.core.model.SheetBackground.TRANSPARENT -> java.awt.Color.WHITE
        }
        g.fillRect(0, 0, w, h)
        if (settings.frame.guides) {
            g.color = java.awt.Color(179, 38, 56, 120)
            g.stroke = java.awt.BasicStroke(3f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 10f, floatArrayOf(22f, 22f), 0f)
            g.drawRect(
                (settings.marginMm * pxPerMm).toInt(),
                (settings.marginMm * pxPerMm).toInt(),
                ((settings.sheetWidthMm - settings.marginMm * 2) * pxPerMm).toInt(),
                ((settings.sheetHeightMm - settings.marginMm * 2) * pxPerMm).toInt(),
            )
        }
        if (settings.frame.sheet && settings.frame.thickness > 0f && settings.frame.colorHex != 0L) {
            g.color = java.awt.Color(settings.frame.colorHex.toInt())
            g.stroke = java.awt.BasicStroke(maxOf(1f, settings.frame.thickness * 2f))
            g.drawRect(1, 1, w - 2, h - 2)
        }
        for (card in cards.filter { it.page == page }) {
            val x = (card.xMm * pxPerMm).toInt()
            val y = (card.yMm * pxPerMm).toInt()
            val cw = (card.widthMm * pxPerMm).toInt()
            val ch = (card.heightMm * pxPerMm).toInt()
            val g2 = g.create() as java.awt.Graphics2D
            g2.rotate(
                Math.toRadians(com.appprint.studio.core.export.PrintGeometry.rotationDegrees(card).toDouble()),
                (x + cw / 2).toDouble(),
                (y + ch / 2).toDouble(),
            )
            // Only the artwork is clipped; the frame and cut guides may sit outside it.
            val art = g2.create() as java.awt.Graphics2D
            art.clip(java.awt.geom.Rectangle2D.Float(x.toFloat(), y.toFloat(), cw.toFloat(), ch.toFloat()))
            art.color = if (card.typeKey == "passport") java.awt.Color(0x17365A) else java.awt.Color(0xFDFAF1)
            art.fillRect(x, y, cw, ch)
            val uri = card.enhancedImageUri?.takeIf { it.isNotEmpty() } ?: card.imageUri
            val photo = runCatching {
                val file = File((uri ?: "").removePrefix("file://"))
                if (file.isFile) javax.imageio.ImageIO.read(file) else null
            }.getOrNull()
            if (photo != null && photo.width > 0 && photo.height > 0) {
                val crop = com.appprint.studio.core.export.PrintGeometry.cover(
                    card, photo.width, photo.height, cw.toFloat(), ch.toFloat(),
                )
                art.drawImage(
                    photo,
                    (crop.x * photo.width).toInt(), (crop.y * photo.height).toInt(),
                    ((crop.x + crop.width) * photo.width).toInt().coerceAtMost(photo.width),
                    ((crop.y + crop.height) * photo.height).toInt().coerceAtMost(photo.height),
                    x, y, x + cw, y + ch, null,
                )
            } else {
                art.color = java.awt.Color(0x161D19)
                art.font = art.font.deriveFont(java.awt.Font.BOLD, (ch * 0.16f).coerceIn(8f, 64f))
                val fm = art.fontMetrics
                art.drawString(card.name, x + (cw - fm.stringWidth(card.name)) / 2, y + ch / 2)
            }
            art.dispose()

            if (settings.frame.card && card.border && settings.frame.thickness > 0f && settings.frame.colorHex != 0L) {
                g2.color = java.awt.Color(settings.frame.colorHex.toInt())
                g2.stroke = java.awt.BasicStroke(maxOf(1f, settings.frame.thickness * 2f))
                g2.drawRect(x, y, cw, ch)
            }
            if (settings.frame.guides && card.guides) {
                val bleed = (1.2f * pxPerMm).toInt().coerceAtLeast(1)
                g2.color = java.awt.Color(179, 38, 56, 184)
                g2.stroke = java.awt.BasicStroke(
                    maxOf(1f, pxPerMm * 0.35f), java.awt.BasicStroke.CAP_BUTT,
                    java.awt.BasicStroke.JOIN_MITER, 10f, floatArrayOf(14f, 14f), 0f,
                )
                g2.drawRect(x - bleed, y - bleed, cw + bleed * 2, ch + bleed * 2)
            }
            g2.dispose()
        }
        g.dispose()
        return image
    }

    actual fun printPdf(
        pdfBytes: ByteArray,
        pageCount: Int,
        sheetWidthMm: Float,
        sheetHeightMm: Float,
        jobName: String,
    ): Boolean {
        // Desktop verification build: no system print service — save next to exports instead.
        return runCatching {
            val file = File(privateDir("exports"), "$jobName.pdf")
            file.writeBytes(pdfBytes)
            true
        }.getOrDefault(false)
    }

    actual fun shareFile(path: String, mimeType: String, subject: String?): Boolean {
        return runCatching {
            val file = File(path)
            if (!file.exists()) return false
            if (Desktop.isDesktopSupported()) {
                runCatching { Desktop.getDesktop().open(file) }
                true
            } else false
        }.getOrDefault(false)
    }

    actual fun previewFile(path: String, mimeType: String): Boolean = shareFile(path, mimeType, null)

    actual fun writeExport(fileName: String, bytes: ByteArray): String? {
        return runCatching {
            val dir = File(privateDir("exports"))
            val file = File(dir, fileName)
            file.writeBytes(bytes)
            file.absolutePath
        }.getOrNull()
    }

    actual fun autoCropImage(path: String, id: Long): String? = null // not supported on desktop verification target

    actual fun showExportNotification(title: String, body: String, path: String?) {
        // Desktop: no system notification service wired — log for the verification build.
        println("[tabati] $title — $body (${path ?: "no file"})")
    }

    actual fun exportNotificationPermissionGranted(): Boolean = true
}
