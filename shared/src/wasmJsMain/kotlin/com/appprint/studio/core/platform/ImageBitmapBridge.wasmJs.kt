package com.appprint.studio.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.decodeToImageBitmap
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Web actual: the imported browser file is cached by [WebFileRegistry] (or restored from
 * localStorage after a reload). Wait for its bytes, then decode the REAL photo into a Compose
 * ImageBitmap — never a placeholder — with a bounded wait so a missing cache cannot hang forever.
 */
@Composable
actual fun rememberCardBitmap(imageUri: String): ImageBitmap? =
    produceState<ImageBitmap?>(initialValue = null, imageUri) {
        val entry = WebFileRegistry.find(imageUri)
        if (entry != null) {
            val bytes = withTimeoutOrNull(3_000) {
                suspendCancellableCoroutine<ByteArray?> { cont ->
                    WebFileRegistry.ensureBytes(entry) { result ->
                        if (cont.isActive) cont.resume(result)
                    }
                }
            }
            value = bytes?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() }
        }
    }.value
