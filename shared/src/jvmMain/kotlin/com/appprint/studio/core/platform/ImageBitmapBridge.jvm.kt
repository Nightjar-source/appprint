package com.appprint.studio.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.imageio.ImageIO

/**
 * Desktop actual: decode the REAL imported photo from the private file (it used to return
 * null, which is why the Windows build showed sample art on screen and printed only names).
 * Subsampled to ~1200 px like the Android preview so a 12 MP phone photo cannot exhaust memory.
 */
@Composable
actual fun rememberCardBitmap(imageUri: String): ImageBitmap? =
    produceState<ImageBitmap?>(initialValue = null, imageUri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(imageUri.removePrefix("file://"))
                if (!file.isFile) return@withContext null
                val stream = ImageIO.createImageInputStream(file) ?: return@withContext null
                stream.use { input ->
                    val readers = ImageIO.getImageReaders(input)
                    if (!readers.hasNext()) return@withContext null
                    val reader = readers.next()
                    try {
                        reader.input = input
                        val w = reader.getWidth(0)
                        val h = reader.getHeight(0)
                        if (w <= 0 || h <= 0) return@withContext null
                        var step = 1
                        while (maxOf(w, h) / step > 1200) step *= 2
                        val param = reader.defaultReadParam
                        param.setSourceSubsampling(step, step, 0, 0)
                        reader.read(0, param)?.toComposeImageBitmap()
                    } finally {
                        reader.dispose()
                    }
                }
            }.getOrNull()
        }
    }.value
