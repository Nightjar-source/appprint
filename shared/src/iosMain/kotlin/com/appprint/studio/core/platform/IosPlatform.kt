package com.appprint.studio.core.platform

import com.appprint.studio.core.model.AppTheme
import com.appprint.studio.core.model.CardItem
import com.appprint.studio.core.model.SheetSettings
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

actual object PlatformActions {

    actual fun loadTheme(): AppTheme = AppTheme.SYSTEM

    actual fun saveTheme(theme: AppTheme) = Unit

    actual fun saveUiSnapshot(json: String) = Unit
    actual fun loadUiSnapshot(): String? = null

    actual fun privateDir(name: String): String {
        val base = NSTemporaryDirectory().removeSuffix("/")
        val dir = "$base/$name"
        NSFileManager.defaultManager.createDirectoryAtPath(
            path = dir,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        return dir
    }

    actual fun importImage(source: String): ImportedImage? = null // placeholders — wire iosApp on macOS

    actual fun displayNameOf(source: String): String? = null

    actual fun imageAsDataUri(path: String): String = ""

    actual fun downloadToDownloads(fileName: String, bytes: ByteArray): Boolean = false // iOS actuals are placeholders — wire on macOS

    actual suspend fun prepareImagesForExport(cards: List<com.appprint.studio.core.model.CardItem>) = Unit

    actual fun exportPdf(cards: List<CardItem>, settings: SheetSettings, pageCount: Int): ByteArray? = null

    actual fun exportPng(page: Int, cards: List<CardItem>, settings: SheetSettings): ByteArray? = null

    actual fun printPdf(
        pdfBytes: ByteArray,
        pageCount: Int,
        sheetWidthMm: Float,
        sheetHeightMm: Float,
        jobName: String,
    ): Boolean = false

    actual fun shareFile(path: String, mimeType: String, subject: String?): Boolean = false
    actual fun previewFile(path: String, mimeType: String): Boolean = false

    actual fun writeExport(fileName: String, bytes: ByteArray): String? = null

    actual fun autoCropImage(path: String, id: Long): String? = null

    actual fun showExportNotification(title: String, body: String, path: String?) = Unit

    actual fun exportNotificationPermissionGranted(): Boolean = true
}
