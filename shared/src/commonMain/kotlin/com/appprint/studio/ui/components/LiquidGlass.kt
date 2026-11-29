package com.appprint.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials

/**
 * Shared Haze state. The studio canvas is the *source*; every floating piece of chrome
 * (top bar, side rail, bottom pill, toast) samples it through a real backdrop blur.
 *
 * This is the fix for the «white patch»: a plain translucent layer simply lets a white
 * sheet or the canvas edge show through as a hard stripe, whereas a backdrop blur diffuses
 * whatever is behind the glass into one continuous liquid surface.
 */
val LocalLiquidGlass = staticCompositionLocalOf<HazeState?> { null }

/**
 * M3 Expressive liquid glass:
 *  - real backdrop blur (Haze, 24 dp) — not an alpha fake;
 *  - a ~35 % tonal tint from the active scheme (reads as 50 % glass over paper);
 *  - a vertical light sheen + hairline outline so the edge catches light like glass.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(percent = 50),
    container: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    elevation: Dp = 16.dp,
): Modifier {
    val haze = LocalLiquidGlass.current
    val scheme = MaterialTheme.colorScheme
    val style = HazeMaterials.ultraThin(container)
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = Color(0x24000000),
            spotColor = Color(0x33000000),
        )
        .clip(shape)
        .then(
            if (haze != null) {
                Modifier.hazeBlur(input = HazeInput.Backdrop(haze), style = style)
            } else {
                // Defensive fallback (preview/tests without a source): still translucent.
                Modifier.background(container.copy(alpha = 0.80f), shape)
            },
        )
        .background(
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.16f),
                0.42f to Color.White.copy(alpha = 0.03f),
                1f to Color.Black.copy(alpha = 0.025f),
            ),
            shape,
        )
        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.45f), shape)
}
