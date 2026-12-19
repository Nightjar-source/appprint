package com.appprint.studio.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.appprint.studio.generated.resources.Res
import com.appprint.studio.generated.resources.tabati_icon
import com.appprint.studio.ui.theme.rememberReemKufiFamily
import org.jetbrains.compose.resources.painterResource

/**
 * «طبعتي» mark — uses the same colored-card app icon as the PWA/browser thumbnail so the
 * brand reads identically in the title bar and the browser tab.
 */
@Composable
fun TabatiLogoMark(size: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(Res.drawable.tabati_icon),
        contentDescription = "طبعتي",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(6.dp)),
    )
}

/** «طبعتي» — the app wordmark with the mark leading. */
@Composable
fun TabatiWordmark(fontSize: TextUnit, modifier: Modifier = Modifier) {
    Text(
        text = "طبعتي",
        fontFamily = rememberReemKufiFamily(),
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}
