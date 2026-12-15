package com.appprint.studio.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.appprint.studio.ui.theme.Motion

/**
 * Material 3 Expressive icon button — one implementation for every close/back/action affordance.
 *
 * WHY: `IconButtonDefaults.shapes()` in this M3 build morphs the pressed container into a
 * hard, wedge-like outline on our square buttons (it read as a *triangle* while touching the
 * X of a confirmation dialog). M3 Expressive instead specifies a **smooth liquid morph from
 * the resting circle/capsule to a rounded square with near-sharp corners** — implemented here
 * with a single animated corner radius on the water spring, plus a real clipped ripple so the
 * touch is always visible.
 *
 * The container always paints a tonal background (never a transparent ghost), so buttons on
 * the glass bars read as buttons again.
 *
 * @param pressedRadius corner radius while pressed. Defaults to 25 % of the button size
 *   (10 dp on a 40 dp button) — the «حدود شبه حادة» M3 Expressive pressed state.
 */
@Composable
fun ExpressiveIconButton(
    onClick: () -> Unit,
    contentDescription: String?,
    size: Dp,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    elevation: Dp = 0.dp,
    enabled: Boolean = true,
    pressedRadius: Dp = size * 0.25f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val radius by animateDpAsState(
        targetValue = if (pressed) pressedRadius else size / 2f,
        animationSpec = Motion.defaultDp(),
        label = "expressiveIconButtonShape",
    )
    val shape: Shape = RoundedCornerShape(radius)
    // Captured: inside `semantics { … }` the unqualified name would resolve to the
    // receiver's own `contentDescription` property instead of this parameter.
    val description = contentDescription
    Box(
        modifier = modifier
            .size(size)
            .then(if (elevation > 0.dp) Modifier.shadow(elevation, shape, clip = false) else Modifier)
            .clip(shape)
            .background(containerColor, shape)
            .then(if (borderColor != null) Modifier.border(borderWidth, borderColor, shape) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = contentColor.copy(alpha = 0.30f)),
                enabled = enabled,
                onClick = onClick,
            )
            .then(
                if (description != null) {
                    Modifier.semantics {
                        role = Role.Button
                        this.contentDescription = description
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}
