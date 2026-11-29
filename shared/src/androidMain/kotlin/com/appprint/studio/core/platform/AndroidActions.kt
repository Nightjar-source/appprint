package com.appprint.studio.core.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.appprint.studio.core.export.SheetRenderer
import com.appprint.studio.core.image.Enhance
import com.appprint.studio.core.model.AppTheme
import com.appprint.studio.core.model.CardItem
import com.appprint.studio.core.model.SheetSettings
import com.appprint.studio.core.pdf.PdfBuilder
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

actual object PlatformActions {

    private const val EXPORTS_DIR = "exports"
    private const val IMPORTS_DIR = "imports"
    private const val NOTIF_CHANNEL_ID = "tabati_exports"

    /** Export waiting for POST_NOTIFICATIONS — re-posted as soon as the user grants it. */
    private data class PendingExport(val title: String, val body: String, val path: String?)
    private var pendingExportNotification: PendingExport? = null

    // ------------------------------------------------------------- theme

    actual fun loadTheme(): AppTheme = AppDataStore.loadThemeSync()

    actual fun saveTheme(theme: AppTheme) = AppDataStore.saveTheme(theme)

    actual fun saveUiSnapshot(json: String) = AppDataStore.saveUiState(json)
    actual fun loadUiSnapshot(): String? = AppDataStore.loadUiStateSync()

    // ------------------------------------------------------------- filesystem

    actual fun privateDir(name: String): String =
        File(AndroidPlatform.appContext.filesDir, name).apply { mkdirs() }.absolutePath

    actual fun writeExport(fileName: String, bytes: ByteArray): String? = runCatching {
        val dir = File(AndroidPlatform.appContext.filesDir, EXPORTS_DIR).apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        file.absolutePath
    }.getOrNull()

    // ------------------------------------------------------------- import

    actual fun displayNameOf(source: String): String? {
        val context = AndroidPlatform.appContext
        return runCatching {
            val uri = Uri.parse(source)
            if (source.startsWith("content:")) {
                context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            } else {
                File(source.removePrefix("file://")).nameWithoutExtension
            }
        }.getOrNull()
    }

    actual fun importImage(source: String): ImportedImage? {
        val context = AndroidPlatform.appContext
        return runCatching {
            val dir = File(AndroidPlatform.appContext.filesDir, IMPORTS_DIR).apply { mkdirs() }
            val stamp = System.currentTimeMillis()
            val dest = File(dir, "import-$stamp.jpg")

            val uri = runCatching { Uri.parse(source) }.getOrNull()
            val input = when {
                uri != null && (source.startsWith("content:") || source.startsWith("file:")) ->
                    context.contentResolver.openInputStream(uri)
                else -> File(source.removePrefix("file://")).takeIf { it.exists() }?.let { FileInputStream(it) }
            } ?: return null

            input.use { stream -> FileOutputStream(dest).use { output -> stream.copyTo(output) } }

            val name = displayNameOf(source)?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: "بطاقة-$stamp"

            var cropped = false
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(dest.absolutePath, bounds)
            if (bounds.outWidth <= 0) return null

            Enhance.decodeSampled(dest.absolutePath, maxDimensionPx = 4096)?.let { decoded ->
                val croppedBitmap = Enhance.cropToContent(decoded)
                if (croppedBitmap !== decoded) {
                    FileOutputStream(dest).use { out ->
                        croppedBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                    }
                    cropped = true
                    croppedBitmap.recycle()
                }
                decoded.recycle()
            }

            val finalBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(dest.absolutePath, finalBounds)
            if (finalBounds.outWidth <= 0) return null

            // Use the scan's own DPI when present so a 1:1 scan is recognised at its real mm.
            val dpi = runCatching {
                val exif = androidx.exifinterface.media.ExifInterface(dest.absolutePath)
                when (exif.getAttributeInt(androidx.exifinterface.media.ExifInterface.TAG_RESOLUTION_UNIT, 0)) {
                    androidx.exifinterface.media.ExifInterface.RESOLUTION_UNIT_INCHES.toInt() ->
                        exif.getAttributeDouble(androidx.exifinterface.media.ExifInterface.TAG_X_RESOLUTION, 300.0).toFloat()
                    androidx.exifinterface.media.ExifInterface.RESOLUTION_UNIT_CENTIMETERS.toInt() ->
                        (exif.getAttributeDouble(androidx.exifinterface.media.ExifInterface.TAG_X_RESOLUTION, 118.0) * 2.54).toFloat()
                    else -> 300f
                }
            }.getOrDefault(300f).takeIf { it in 24f..2400f } ?: 300f

            ImportedImage(
                privatePath = dest.absolutePath,
                displayName = name,
                widthPx = finalBounds.outWidth,
                heightPx = finalBounds.outHeight,
                cropped = cropped,
                dpi = dpi,
            )
        }.getOrNull()
    }

    actual fun imageAsDataUri(path: String): String {
        return runCatching {
            val file = File(path.removePrefix("file://"))
            if (!file.exists()) return ""
            val bytes = file.readBytes()
            val mime = when {
                path.endsWith(".png", ignoreCase = true) -> "image/png"
                path.endsWith(".webp", ignoreCase = true) -> "image/webp"
                else -> "image/jpeg"
            }
            "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrElse { "" }
    }

    // ------------------------------------------------------------- export

    actual suspend fun prepareImagesForExport(cards: List<com.appprint.studio.core.model.CardItem>) {
        // Files on disk decode synchronously — nothing to await.
    }

    actual fun exportPdf(cards: List<CardItem>, settings: SheetSettings, pageCount: Int): ByteArray? = runCatching {
        val pages = (0 until pageCount).map { page ->
            val bitmap = SheetRenderer.renderPage(page, cards, settings)
            val jpeg = java.io.ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                out.toByteArray()
            }
            bitmap.recycle()
            PdfBuilder.Page(
                jpegBytes = jpeg,
                pixelWidth = maxOf(1, (settings.sheetWidthMm * (300f / 25.4f)).toInt()),
                pixelHeight = maxOf(1, (settings.sheetHeightMm * (300f / 25.4f)).toInt()),
                widthPt = settings.sheetWidthMm * PdfBuilder.MM_TO_PT,
                heightPt = settings.sheetHeightMm * PdfBuilder.MM_TO_PT,
            )
        }
        PdfBuilder.build(pages, title = "tabati-print")
    }.getOrNull()

    actual fun exportPng(page: Int, cards: List<CardItem>, settings: SheetSettings): ByteArray? = runCatching {
        val bitmap = SheetRenderer.renderPage(page, cards, settings)
        val png = java.io.ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        }
        bitmap.recycle()
        png
    }.getOrNull()

    actual fun printPdf(
        pdfBytes: ByteArray,
        pageCount: Int,
        sheetWidthMm: Float,
        sheetHeightMm: Float,
        jobName: String,
    ): Boolean {
        val context = AndroidPlatform.appContext
        return runCatching {
            val printManager = context.getSystemService(android.content.Context.PRINT_SERVICE) as? PrintManager
                ?: return false
            val safeFile = File(context.cacheDir, "tabati-print.pdf")
            FileOutputStream(safeFile).use { it.write(pdfBytes) }
            val safePageCount = pageCount.coerceAtLeast(1)

            // A standard media size works with every system print service/printer. Custom
            // millimetre sizes are rejected by many drivers, which made "الطباعة" fail.
            val media = when {
                sheetWidthMm in 210f..212f && sheetHeightMm in 296f..298f -> PrintAttributes.MediaSize.ISO_A4
                sheetWidthMm in 215f..216f && sheetHeightMm in 278f..280f -> PrintAttributes.MediaSize.NA_LETTER
                sheetWidthMm in 148f..149f && sheetHeightMm in 209f..210f -> PrintAttributes.MediaSize.ISO_A5
                else -> PrintAttributes.MediaSize.ISO_A4
            }
            val attrs = PrintAttributes.Builder()
                .setMediaSize(media)
                .setResolution(PrintAttributes.Resolution("pdf300", "300 dpi", 300, 300))
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()

            printManager.print(jobName, PdfBytesPrintAdapter(safeFile, safePageCount, jobName), attrs)
            true
        }.getOrDefault(false)
    }

    private fun mmToMil(mm: Float): Int = (mm * 39.3701f * 1000f).toInt()

    actual fun shareFile(path: String, mimeType: String, subject: String?): Boolean {
        val context = AndroidPlatform.appContext
        return runCatching {
            val file = File(path)
            if (!file.exists()) return false
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND)
                .setType(mimeType)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            if (subject != null) intent.putExtra(Intent.EXTRA_SUBJECT, subject)
            context.startActivity(Intent.createChooser(intent, subject ?: "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    actual fun previewFile(path: String, mimeType: String): Boolean {
        val context = AndroidPlatform.appContext
        return runCatching {
            val file = File(path)
            if (!file.exists()) return false
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, mimeType)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    actual fun downloadToDownloads(fileName: String, bytes: ByteArray): Boolean {
        val context = AndroidPlatform.appContext
        val displayName = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        // Always keep a private copy so the notification can open it via FileProvider —
        // MediaStore URIs need storage permission to query on some OEM builds.
        runCatching {
            val privateDir = File(context.filesDir, "exports").apply { mkdirs() }
            File(privateDir, displayName).writeBytes(bytes)
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            // Scoped storage — no permission needed, Downloads via MediaStore
            return runCatching {
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(android.provider.MediaStore.Downloads.MIME_TYPE, mimeFor(displayName))
                    put(android.provider.MediaStore.Downloads.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                    put(android.provider.MediaStore.Downloads.IS_PENDING, 1)
                }
                val collection = android.provider.MediaStore.Downloads.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val uri = context.contentResolver.insert(collection, values) ?: return@runCatching false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                } ?: return@runCatching false
                values.clear()
                values.put(android.provider.MediaStore.Downloads.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                true
            }.getOrDefault(false)
        }
        // API 26–28: legacy public Downloads directory (needs WRITE_EXTERNAL_STORAGE maxSdk 28)
        return runCatching {
            val dir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_"))
            FileOutputStream(file).use { it.write(bytes) }
            // ask the media scanner to surface it in Files/Downloads apps
            context.sendBroadcast(
                Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE).apply {
                    data = Uri.fromFile(file)
                },
            )
            true
        }.getOrDefault(false)
    }

    private fun mimeFor(fileName: String): String = when {
        fileName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
        fileName.endsWith(".png", ignoreCase = true) -> "image/png"
        fileName.endsWith(".jpg", ignoreCase = true) || fileName.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
        fileName.endsWith(".html", ignoreCase = true) -> "text/html"
        fileName.endsWith(".txt", ignoreCase = true) -> "text/plain"
        else -> "application/octet-stream"
    }

    actual fun autoCropImage(path: String, id: Long): String? = runCatching {
        val file = File(path.removePrefix("file://"))
        if (!file.exists()) return null
        val bitmap = Enhance.decodeSampled(file.absolutePath, maxDimensionPx = 4096) ?: return null
        val cropped = Enhance.cropToContent(bitmap)
        if (cropped === bitmap) {
            bitmap.recycle()
            return null
        }
        val dir = File(AndroidPlatform.appContext.filesDir, IMPORTS_DIR).apply { mkdirs() }
        val dest = File(dir, "crop-$id-${System.currentTimeMillis()}.jpg")
        FileOutputStream(dest).use { out ->
            cropped.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        bitmap.recycle(); cropped.recycle()
        dest.absolutePath
    }.getOrNull()

    // ------------------------------------------------------------- notifications

    private fun findDownloadedUri(context: android.content.Context, displayName: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val collection = android.provider.MediaStore.Downloads.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val projection = arrayOf(android.provider.MediaStore.Downloads._ID)
        // Prefer an exact display-name match, most-recently-inserted first.
        val selection = "${android.provider.MediaStore.Downloads.DISPLAY_NAME} = ?"
        val sortOrder = "${android.provider.MediaStore.Downloads.DATE_MODIFIED} DESC"
        return context.contentResolver.query(collection, projection, selection, arrayOf(displayName), sortOrder)?.use { c ->
            if (c.moveToFirst()) Uri.withAppendedPath(collection, c.getLong(0).toString()) else null
        }
    }

    actual fun showExportNotification(title: String, body: String, path: String?) {
        val context = AndroidPlatform.appContext
        // The notification is only posted when POST_NOTIFICATIONS is granted. The request
        // itself is launched by the UI on EVERY download (AppRoot), so the system dialog
        // reappears on each export while the permission is still denied. Keep the export
        // payload around so the moment the user grants, the notification (and its
        // open-the-file action) is delivered instead of being lost.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingExportNotification = PendingExport(title, body, path)
                return
            }
        }
        postExportNotification(title, body, path)
    }

    /** Re-posts the export that was waiting for POST_NOTIFICATIONS — called on grant. */
    fun flushPendingExportNotification() {
        val pending = pendingExportNotification ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(AndroidPlatform.appContext, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        pendingExportNotification = null
        postExportNotification(pending.title, pending.body, pending.path)
    }

    private fun postExportNotification(title: String, body: String, path: String?) {
        val context = AndroidPlatform.appContext
        try {
            val manager = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(NOTIF_CHANNEL_ID, "تنبيهات التصدير · طبعتي", NotificationManager.IMPORTANCE_DEFAULT)
                manager.createNotificationChannel(channel)
            }
            // Open the PRIVATE copy via FileProvider first — guaranteed to work with the
            // device's default viewer without any storage permission; MediaStore is fallback.
            val contentUri = path?.let { fileName ->
                val displayName = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
                runCatching {
                    val privateFile = File(File(context.filesDir, "exports"), displayName)
                    if (privateFile.exists()) {
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", privateFile)
                    } else {
                        findDownloadedUri(context, displayName)
                    }
                }.getOrNull() ?: findDownloadedUri(context, displayName)
            }
            val mime = when (path?.substringAfterLast('.', "")?.lowercase()) {
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                "pdf" -> "application/pdf"
                "html" -> "text/html"
                else -> "*/*"
            }
            val viewIntent = contentUri?.let {
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(it, mime)
                    // ClipData makes the read grant survive apps that inspect the clip.
                    clipData = android.content.ClipData.newRawUri("طبعتي", it)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            val pendingIntent = viewIntent?.let {
                android.app.PendingIntent.getActivity(
                    context,
                    System.currentTimeMillis().toInt(),
                    it,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                )
            }
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                android.app.Notification.Builder(context, NOTIF_CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                android.app.Notification.Builder(context)
            }
            builder.setSmallIcon(android.R.drawable.ic_menu_save)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(android.app.Notification.BigTextStyle().bigText(body))
                .setAutoCancel(true)
            if (pendingIntent != null) builder.setContentIntent(pendingIntent)
            manager.notify(System.currentTimeMillis().toInt(), builder.build())
        } catch (_: Throwable) {
            // notifications are best-effort, never break export
        }
    }

    actual fun exportNotificationPermissionGranted(): Boolean {
        val context = AndroidPlatform.appContext
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    // ------------------------------------------------------------- print adapter

    private class PdfBytesPrintAdapter(
        private val file: File,
        private val pageCount: Int,
        private val jobName: String,
    ) : PrintDocumentAdapter() {

        private var pfd: ParcelFileDescriptor? = null

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?,
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("$jobName.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pageCount)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out android.print.PageRange>?,
            destination: ParcelFileDescriptor?,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback,
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                return
            }
            try {
                FileInputStream(file).use { input ->
                    // Do NOT close the destination stream: the print service owns this
                    // ParcelFileDescriptor. Closing it made onWrite fail on many devices.
                    val output = java.io.FileOutputStream(destination?.fileDescriptor)
                    input.copyTo(output)
                    output.flush()
                }
                callback.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            }
        }

        override fun onFinish() {}
    }
}
