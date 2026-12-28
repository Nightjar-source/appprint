@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.appprint.studio.ui.screens

import com.appprint.studio.core.text.fmt

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexWrap
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.DriveEta
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoSizeSelectLarge
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.appprint.studio.generated.resources.Res
import com.appprint.studio.generated.resources.developer_karber
import org.jetbrains.compose.resources.painterResource
import com.appprint.studio.core.arrange.SheetArranger
import com.appprint.studio.core.platform.rememberCardBitmap
import com.appprint.studio.core.model.ArrangeMode
import com.appprint.studio.core.model.CardGuides
import com.appprint.studio.core.model.CardItem
import com.appprint.studio.core.model.CardType
import com.appprint.studio.core.model.CropRect
import com.appprint.studio.core.model.normalized
import com.appprint.studio.core.model.EnhanceMode
import com.appprint.studio.core.model.FrameStyle
import com.appprint.studio.core.model.Orientation
import com.appprint.studio.core.model.PaperPreset
import com.appprint.studio.core.model.SheetBackground
import com.appprint.studio.ui.TabatiViewModel
import com.appprint.studio.ui.TabatiUiState
import com.appprint.studio.ui.components.Chrome
import com.appprint.studio.ui.components.PanelChoiceChip
import com.appprint.studio.ui.components.PanelSectionHeader
import com.appprint.studio.ui.components.PanelSliderRow
import com.appprint.studio.ui.components.PanelToggleRow
import com.appprint.studio.ui.components.fogEdges
import com.appprint.studio.ui.components.horizontalEdgeFade
import com.appprint.studio.ui.components.horizontalWheelScroll
import com.appprint.studio.ui.components.overlayVerticalScrollbar
import com.appprint.studio.ui.components.panelGlass
import com.appprint.studio.ui.components.pressScale
import com.appprint.studio.ui.strings.Str
import com.appprint.studio.ui.theme.PanelBodyAlpha
import com.appprint.studio.ui.theme.Motion
import com.appprint.studio.ui.theme.StudioShapes
import com.appprint.studio.ui.theme.contrastingTextColor
import com.appprint.studio.ui.theme.ghostRim
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Editing panels — the design's five tabs, ported literally from the HTML.
 */

/**
 * `false` while a settings section is swapping: the single glass frame lives on the
 * stable `AnimatedContent` container, so two frosted panels cannot cross-fade (which read as
 * a white/colour flash on a light sheet).
 */
internal val LocalPanelFrame = androidx.compose.runtime.staticCompositionLocalOf { true }

@Composable
private fun PanelScaffold(
    title: String,
    state: TabatiUiState,
    viewModel: TabatiViewModel,
    trailing: @Composable (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    /** Hoisted so a caller can smoothly animate to a stable card ID inside the panel. */
    panelScroll: androidx.compose.foundation.ScrollState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val showRail = Chrome.railVisible()
    // Keep the settings window below the top bar + page strip on every screen class so it
    // never covers «ورقة 1 / البداية من جديد». We enforce this by LIMITING HEIGHT (maxPanelH),
    // not by adding an empty top padding — a padding inset made a large dead gap above the
    // glass panel on browser / wide screens.
    val pageBarClearance = 12.dp + 36.dp + 8.dp
    val topBand = Chrome.topReserve() + pageBarClearance
    val bottomScrollInset = 16.dp
    val density = androidx.compose.ui.platform.LocalDensity.current
    val windowInfo = androidx.compose.ui.platform.LocalWindowInfo.current
    val containerH = with(density) { windowInfo.containerSize.height.toDp() }
    // Floating panel sits 16dp above bottom; compact drawer leaves room for the nav pill.
    val bottomBand = if (showRail) 16.dp else Chrome.bottomReserve()
    val maxPanelH = (containerH - topBand - bottomBand - 8.dp).coerceAtLeast(120.dp)
    // Floating glass window: a real backdrop blur over a 95 % mode-specialized body, with a
    // 1 dp ghost edge. No shadow, no color block — the surface is decisive and still glass.
    val outer = StudioShapes.extraExtraLarge
    val inner = StudioShapes.innerOf(48.dp, 14.dp)
    // Same tint + alpha the glass frame actually paints (mode-specialized 95 % body), so every
    // ink drawn on the settings window is resolved against the REAL surface: a dark dynamic
    // palette over the white sheet, or a light scheme over a dark photo, can no longer
    // produce pale-on-pale captions.
    // Same tint as `panelGlass` (including the separation from the live paper/canvas), so the
    // ink is solved against the body that is actually painted — never against an assumed one.
    val glassBodies = com.appprint.studio.ui.theme.rememberGlassBodies(
        com.appprint.studio.ui.theme.panelModeTint(
            scheme.surfaceContainerLow,
            listOf(
                com.appprint.studio.ui.theme.StudioBackdrop.paperColor,
                com.appprint.studio.ui.theme.StudioBackdrop.canvasColor,
            ),
        ),
        scheme,
        floor = com.appprint.studio.ui.theme.PanelBodyAlpha,
        ceiling = com.appprint.studio.ui.theme.PanelBodyAlpha,
    )
    val glassInks = com.appprint.studio.ui.theme.rememberGlassInks(scheme, glassBodies)
    androidx.compose.runtime.CompositionLocalProvider(
        com.appprint.studio.ui.theme.LocalGlassInks provides glassInks,
    ) {
    Column(
        modifier = Modifier
            // Wrap the content: the frame grows and shrinks with the section, smoothly.
            .heightIn(max = maxPanelH.coerceAtLeast(120.dp))
            .fillMaxWidth()
            // NO `animateContentSize` here: the `AnimatedContent`'s `SizeTransform` above is the
            // single owner of height changes. Two springs measuring the same window fought each
            // other (a frame could be clipped to the previous height — read as the window
            // «losing its background» right after it appeared).
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            // One stable frame: when the section dispatcher owns the glass it skips this.
            .then(
                if (LocalPanelFrame.current) {
                    Modifier.panelGlass(outer, rimRadius = 48.dp)
                } else {
                    Modifier
                },
            ),
    ) {
        // Pinned header — the title stays put while settings scroll underneath. No `clip` on
        // the row: a 20 dp row clip shaved the outer corners of trailing 40 dp buttons (the
        // «زر X يظهر تحت الخلفية بشكل مثلث» wedge).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                // The panel header is the most-reported faint line: it inherited the scheme's
                // onSurface while the glass body can be on the other side of the luminance
                // scale. The solved strong ink follows the *body*.
                color = glassInks.strong,
                modifier = Modifier.weight(1f),
            )
            if (state.cards.isNotEmpty()) {
                val arrangeInteraction = remember { MutableInteractionSource() }
                // Text buttons: no container at all, so the title bar stays fully clear.
                TextButton(
                    onClick = viewModel::arrangeSmart,
                    interactionSource = arrangeInteraction,
                    
                    modifier = Modifier.heightIn(min = 40.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer6()
                    Text(Str.arrange_smart, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Spacer6()
                com.appprint.studio.ui.components.ExpressiveIconButton(
                    onClick = { viewModel.setSection(com.appprint.studio.ui.StudioSection.PAPER) },
                    contentDescription = "الورقة والترتيب",
                    size = 36.dp,
                    containerColor = scheme.secondaryContainer.copy(alpha = 0.72f),
                    contentColor = scheme.onSecondaryContainer,
                    borderColor = scheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier,
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            trailing?.invoke()
            Spacer6()
            val doneInteraction = remember { MutableInteractionSource() }
            TextButton(
                onClick = { viewModel.setSection(com.appprint.studio.ui.StudioSection.SHEET) },
                interactionSource = doneInteraction,
                
                modifier = Modifier.heightIn(min = 40.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            ) {
                Text(Str.done, fontWeight = FontWeight.Bold)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .height(1.dp)
                .background(scheme.outlineVariant.copy(alpha = 0.22f)),
        )
        val scroll = panelScroll ?: rememberScrollState()
        Column(
            modifier = Modifier
                .heightIn(max = (maxPanelH - 96.dp).coerceAtLeast(120.dp))
                .fillMaxWidth()
                .clip(inner)
                .verticalScroll(scroll)
                // Scrollbar and fog span the full window width (edge to edge); the content
                // itself keeps its 14dp inset via the inner column below.
                .overlayVerticalScrollbar(scroll)
                // Bottom-only veil: the top of this viewport is the guide chip strip, and a
                // rectangular top fog painted above it was the «مربعة» square over the first name.
                .fogEdges(state = scroll, color = scheme.surfaceContainerLow.copy(alpha = 0.06f), top = false)
                .ghostRim(34.dp),
        ) {
            val layoutDir = androidx.compose.ui.platform.LocalLayoutDirection.current
            Column(
                modifier = Modifier.padding(
                    start = contentPadding.calculateStartPadding(layoutDir),
                    end = contentPadding.calculateEndPadding(layoutDir),
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Spacer(Modifier.height(10.dp))
                content()
                Spacer(Modifier.height(bottomScrollInset))
            }
        }
    }
    }
}

@Composable
private fun Spacer6() {
    androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
}

/**
 * Material adaptive grid: column count derives from the ACTUAL available width so cards
 * reflow on phones, tablets and folded screens instead of being pinned to 2/3 columns.
 */
@Composable
private fun <T> ResponsiveGrid(
    items: List<T>,
    minCellWidth: androidx.compose.ui.unit.Dp = 150.dp,
    horizontalGap: androidx.compose.ui.unit.Dp = 8.dp,
    verticalGap: androidx.compose.ui.unit.Dp = 8.dp,
    itemContent: @Composable (T) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val available = maxWidth
        val columns = (available / (minCellWidth + horizontalGap)).toInt().coerceIn(1, 4)
        // Rows of weighted cells fill the entire width — no dead empty gutter on the left.
        Column(verticalArrangement = Arrangement.spacedBy(verticalGap)) {
            items.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(horizontalGap),
                ) {
                    row.forEach { item ->
                        Box(Modifier.weight(1f)) { itemContent(item) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Spacer8() {
    androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
}

/** Container filled with surfaceContainer + rounded-2xl — the design's inner section box. */
@Composable
private fun SectionBox(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(StudioShapes.listItem)
            // Section grouping without any color block or blur.
            .background(Color.Transparent)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.12f), StudioShapes.listItem)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

// ---------------------------------------------------------------- paper

@Composable
fun PaperPanel(state: TabatiUiState, viewModel: TabatiViewModel) {
    val settings = state.settings
    val clusters = state.cards
        .groupBy { SheetArranger.sizeKey(it) }
        .entries
        .sortedByDescending { it.value.size }

    PanelScaffold(title = Str.section_paper, state = state, viewModel = viewModel) {
        PanelSectionHeader(Str.paper_size)
        ResponsiveGrid(items = PaperPreset.PRESETS, minCellWidth = 104.dp) { preset ->
            PaperSizeChip(
                preset = preset,
                sub = if (preset == PaperPreset.CUSTOM) Str.custom_sub else "${preset.widthMm.toInt()}×${preset.heightMm.toInt()}",
                selected = settings.presetKey == preset.key,
                onClick = { viewModel.setPaperPreset(preset.key) },
            )
        }

        if (settings.presetKey == PaperPreset.CUSTOM.key) {
            // Local text so the field can be cleared and retyped (the old bound value made it
            // impossible to replace "210" without hitting the 500 clamp).
            var paperW by remember { mutableStateOf(settings.customWidthMm.toInt().toString()) }
            var paperH by remember { mutableStateOf(settings.customHeightMm.toInt().toString()) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = paperW,
                    onValueChange = { v ->
                        if (v.length <= 3 && v.all { it.isDigit() }) {
                            paperW = v
                            v.toIntOrNull()?.takeIf { it in 50..500 }
                                ?.let { viewModel.setCustomPaper(it.toFloat(), settings.customHeightMm) }
                        }
                    },
                    label = { Text(Str.custom_width) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = paperH,
                    onValueChange = { v ->
                        if (v.length <= 3 && v.all { it.isDigit() }) {
                            paperH = v
                            v.toIntOrNull()?.takeIf { it in 50..500 }
                                ?.let { viewModel.setCustomPaper(settings.customWidthMm, it.toFloat()) }
                        }
                    },
                    label = { Text(Str.custom_height) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        PanelSectionHeader("${Str.orientation} (${settings.sheetWidthMm.toInt()} × ${settings.sheetHeightMm.toInt()} مم)")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelChoiceChip(
                Str.portrait,
                selected = settings.orientation == Orientation.PORTRAIT,
                onClick = { viewModel.setOrientation(Orientation.PORTRAIT) },
                modifier = Modifier.weight(1f),
                accent = true,
            )
            PanelChoiceChip(
                Str.landscape,
                selected = settings.orientation == Orientation.LANDSCAPE,
                onClick = { viewModel.setOrientation(Orientation.LANDSCAPE) },
                modifier = Modifier.weight(1f),
                accent = true,
            )
        }

        SectionBox {
            PanelSliderRow(
                label = Str.margins,
                value = settings.marginMm,
                valueRange = 0f..25f,
                onValueChange = viewModel::setMargin,
                valueText = "${settings.marginMm.toInt()} مم",
                steps = 24,
            )
            PanelSliderRow(
                label = Str.gap,
                value = settings.gapMm,
                valueRange = 2f..10f,
                onValueChange = viewModel::setGap,
                valueText = "${settings.gapMm.toInt()} مم",
                steps = 7,
            )
        }

        SectionBox {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    Str.smart_tools,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .clip(StudioShapes.full)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        if (state.pageCount > 1) Str.pages_many.fmt(state.pageCount) else Str.pages_one,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = viewModel::arrangeSmart,
                    
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer6()
                    Text(Str.arrange_auto, fontWeight = FontWeight.Black, maxLines = 1)
                }
                Button(
                    onClick = viewModel::sortBySize,
                    
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer6()
                    Text(Str.arrange_by_size, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = viewModel::regroupSmart,
                
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
            ) {
                Icon(Icons.Filled.Dashboard, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer6()
                Text(Str.regroup_smart, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            if (settings.groupSmart && clusters.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    clusters.forEach { (key, items) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(SheetArranger.clusterColor(key))),
                            )
                            Spacer8()
                            Text(
                                Str.cluster_line.fmt("$key مم", items.size),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        PanelSectionHeader(Str.layout_mode)
        val modeItems = listOf(
            Triple(Str.mode_compact, Str.mode_compact_sub, ArrangeMode.COMPACT),
            Triple(Str.mode_comfortable, Str.mode_comfortable_sub, ArrangeMode.COMFORTABLE),
            Triple(Str.mode_grid, Str.mode_grid_sub, ArrangeMode.GRID),
        )
        ResponsiveGrid(items = modeItems, minCellWidth = 110.dp) { (label, sub, mode) ->
            ModeChip(label, sub, selected = settings.mode == mode, onClick = { viewModel.setMode(mode) }, modifier = Modifier.fillMaxWidth())
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelToggleRow(Str.auto_arrange, checked = settings.autoArrangeOnAdd, onCheckedChange = viewModel::setAutoArrange)
            PanelToggleRow(Str.multi_page, checked = settings.allowMultiPage, onCheckedChange = viewModel::setAllowMultiPage)
            PanelToggleRow(Str.group_smart, checked = settings.groupSmart, onCheckedChange = viewModel::setGroupSmart)
            PanelToggleRow(Str.show_grid, checked = settings.showGrid, onCheckedChange = viewModel::setShowGrid)
        }

        // Quick experiment section — only for an empty workspace; a working user doesn't need demos.
        if (state.cards.isEmpty()) {
            val outlineColor = MaterialTheme.colorScheme.outlineVariant
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(StudioShapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRoundRect(
                        color = outlineColor,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                        ),
                    )
                }
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(Str.experiment_title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
                Text(
                    Str.experiment_desc,
                    style = MaterialTheme.typography.labelSmall,
                    // The experiment card paints its own `surfaceContainer`, so the semantic
                    // muted ink is correct here — the glass solver is for text on the glass.
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = viewModel::addSamples,
                    
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
                ) {
                    Text(Str.demo_button, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
            }
        }
    }
}
}

@Composable
private fun ModeChip(
    label: String,
    sub: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val radius by animateDpAsState(
        targetValue = if (pressed) 10.dp else 16.dp,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.82f, stiffness = 300f),
        label = "modeChipRadius",
    )
    val shape = RoundedCornerShape(radius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) scheme.primary else scheme.surfaceContainerHigh, shape)
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (selected) scheme.onPrimary else scheme.onSurface,
        )
        Text(
            sub,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            // Chip paints `surfaceContainerHigh`, so keep the semantic ink (AA on that
            // container) instead of the glass ink solved for the panel body.
            color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PaperSizeChip(preset: PaperPreset, sub: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val icon = when (preset) {
        PaperPreset.A4 -> Icons.Filled.Description
        PaperPreset.A5 -> Icons.AutoMirrored.Filled.MenuBook
        PaperPreset.A3 -> Icons.Filled.PhotoSizeSelectLarge
        PaperPreset.LETTER -> Icons.AutoMirrored.Filled.Article
        PaperPreset.LEGAL -> Icons.Filled.Gavel
        PaperPreset.CUSTOM -> Icons.Filled.Tune
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Was a hard 86 dp box: at any font scale above 1.0 the second line was painted
            // past the bottom edge and the `.clip()` cut it in half («مخصص» showing a chopped
            // sub-line). `heightIn(min = …)` keeps the design height and lets Arabic text grow.
            .heightIn(min = 86.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) scheme.primary else scheme.surfaceContainerHigh)
            .border(1.dp, if (selected) scheme.primary else scheme.outlineVariant, RoundedCornerShape(18.dp))
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Icon + check badge sit in an UNCLIPPED wrapper. Previously `.clip(...)` on the
        // icon itself cut off the selected `✓` at the block's edge / pushed it under;
        // the check must render ABOVE the block, proud of its top-end corner.
        Box(modifier = Modifier.size(26.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) scheme.onPrimary.copy(alpha = 0.18f) else scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (selected) scheme.onPrimary else scheme.primary,
                    modifier = Modifier.size(15.dp),
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-3).dp)
                        .size(13.dp)
                        .clip(StudioShapes.full)
                        .background(scheme.onPrimary)
                        .zIndex(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(9.dp))
                }
            }
        }
        androidx.compose.foundation.layout.Spacer(Modifier.height(4.dp))
        Text(
            preset.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 18.sp,
            color = if (selected) scheme.onPrimary else scheme.onSurface,
            maxLines = 1,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Text(
            sub,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.5.sp,
            // Explicitly tighter than the inherited 16 sp: Cairo's Arabic descenders were the
            // part that reached past the card's bottom edge.
            lineHeight = 12.sp,
            color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
            maxLines = 1,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

// ---------------------------------------------------------------- cards

@Composable
fun CardsPanel(
    state: TabatiUiState,
    viewModel: TabatiViewModel,
    onReplaceImage: (Long) -> Unit,
    onClearAllRequest: () -> Unit = {},
    onRequestSwap: (Long) -> Unit = {},
    typeExpanded: Boolean = true,
    onTypeExpandedChange: (Boolean) -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val selected = state.selectedCard
    var pendingType by remember { mutableStateOf(CardType.NATIONAL) }
    var filterType by rememberSaveable { mutableStateOf<CardType?>(null) }
    val currentType = selected?.type ?: pendingType
    // A filter that hides the selected card must NOT hide the «تعديل القياس» scroll target.
    // Clear synchronously in composition (not one frame later in LaunchedEffect), so the first
    // composition already lays out the target row.
    val hidesSelected = selected != null && filterType != null && selected.type != filterType
    val activeFilter = if (hidesSelected) null else filterType
    LaunchedEffect(hidesSelected) {
        if (hidesSelected) filterType = null
    }
    val panelScroll = rememberScrollState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    var rowLayouts by remember { mutableStateOf(mapOf<Long, Pair<Float, Float>>()) }
    val targetId = state.selectedCardId
    LaunchedEffect(targetId, activeFilter, rowLayouts) {
        val id = targetId ?: return@LaunchedEffect
        val layout = rowLayouts[id] ?: return@LaunchedEffect
        val viewport = panelScroll.viewportSize
        if (viewport <= 0) return@LaunchedEffect
        // Centre the stable card ID in the scroll viewport with a fluid, interruptible scroll.
        val topGap = with(density) { 10.dp.toPx() }
        val target = (layout.first - (viewport - layout.second) / 2f - topGap)
            .coerceIn(0f, panelScroll.maxValue.toFloat().coerceAtLeast(0f))
        if (kotlin.math.abs(panelScroll.value - target) > 2f) {
            panelScroll.animateScrollTo(target.roundToInt())
        }
    }

    PanelScaffold(title = Str.section_cards, state = state, viewModel = viewModel, panelScroll = panelScroll) {
        val typeHeaderInteraction = remember { MutableInteractionSource() }
        val typeHeaderPressed by typeHeaderInteraction.collectIsPressedAsState()
        val headerShape = RoundedCornerShape(if (typeHeaderPressed) 14.dp else 18.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(headerShape)
                .background(scheme.surfaceContainerHigh.copy(alpha = 0.55f), headerShape)
                .pressScale(typeHeaderInteraction)
                .clickable(interactionSource = typeHeaderInteraction, indication = null) { onTypeExpandedChange(!typeExpanded) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = Str.card_type_header,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = com.appprint.studio.ui.theme.glassInk(),
                modifier = Modifier.weight(1f),
            )
            // Unified ExpressiveIconButton: ONE draw pass for fill + hairline + clamped radius,
            // and ONE canvas glyph morph (+/−) — no double-icon clipping, no wedge/triangle.
            com.appprint.studio.ui.components.ExpressiveIconButton(
                onClick = { onTypeExpandedChange(!typeExpanded) },
                contentDescription = if (typeExpanded) "طي القائمة" else "توسيع القائمة",
                size = 32.dp,
                containerColor = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
                borderColor = scheme.outlineVariant.copy(alpha = 0.35f),
            ) {
                MorphSign(expanded = typeExpanded, tint = scheme.onSecondaryContainer)
            }
        }
        // ONE M3 Expressive spring drives height AND alpha together: mismatched specs made
        // opacity disappear before the collapse finished (the reported «ومضة عند الغلق»).
        val dropdownSize = androidx.compose.animation.core.spring<androidx.compose.ui.unit.IntSize>(
            dampingRatio = 0.88f, stiffness = 420f,
        )
        val dropdownFade = androidx.compose.animation.core.spring<Float>(
            dampingRatio = 0.88f, stiffness = 420f,
        )
        androidx.compose.animation.AnimatedVisibility(
            visible = typeExpanded,
            enter = androidx.compose.animation.expandVertically(
                animationSpec = dropdownSize,
                expandFrom = Alignment.Top,
            ) + androidx.compose.animation.fadeIn(dropdownFade),
            exit = androidx.compose.animation.shrinkVertically(
                animationSpec = dropdownSize,
                shrinkTowards = Alignment.Top,
            ) + androidx.compose.animation.fadeOut(dropdownFade),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // "All" = no filter (shows every card/ID).
                val allInteraction = remember { MutableInteractionSource() }
                val allPressed by allInteraction.collectIsPressedAsState()
                val allShape = RoundedCornerShape(if (allPressed) 10.dp else 14.dp)
                val allActive = activeFilter == null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(allShape)
                        .background(if (allActive) scheme.primaryContainer else scheme.surfaceContainerHigh, allShape)
                        .border(1.dp, if (allActive) scheme.primary else scheme.outlineVariant, allShape)
                        .pressScale(allInteraction)
                        .clickable(interactionSource = allInteraction, indication = null) { filterType = null }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "الكل (عرض كل البطاقات)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (allActive) scheme.onPrimaryContainer else scheme.onSurface,
                    )
                }
                ResponsiveGrid(items = CardType.PRINTABLE, minCellWidth = 150.dp) { type ->
                    TypeGridChip(
                        type = type,
                        active = activeFilter == type,
                        onClick = {
                            filterType = if (activeFilter == type) null else type
                            pendingType = type
                            selected?.let { sel -> viewModel.applyCardType(sel.id, type) }
                        },
                    )
                }
            }
        }
        // «قياس مخصص» is always reachable: with a card selected the fields resize it, and with
        // nothing selected they create a new custom card at that size and open the picker.
        androidx.compose.animation.AnimatedVisibility(
            visible = currentType == CardType.CUSTOM,
            enter = androidx.compose.animation.expandVertically(animationSpec = Motion.waterSize()) + androidx.compose.animation.fadeIn(Motion.effects()),
            exit = androidx.compose.animation.shrinkVertically(animationSpec = Motion.waterSize()) + androidx.compose.animation.fadeOut(Motion.effects()),
        ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Keyed on the selected card so switching cards reloads the numbers, while typing
            // keeps the raw text (the field can be cleared instead of fighting a clamp).
            var customW by remember(selected?.id) { mutableStateOf((selected?.widthMm ?: CardType.CUSTOM.widthMm).toInt().toString()) }
            var customH by remember(selected?.id) { mutableStateOf((selected?.heightMm ?: CardType.CUSTOM.heightMm).toInt().toString()) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customW,
                    onValueChange = { v ->
                        if (v.length <= 3 && v.all { it.isDigit() }) {
                            customW = v
                            v.toIntOrNull()?.takeIf { it in 20..500 }?.let { mm ->
                                selected?.let { c ->
                                    val (nw, nh) = SheetArranger.aspectResize(
                                        c.widthMm, c.heightMm, mm.toFloat(), c.heightMm,
                                    )
                                    viewModel.resizeCard(c.id, nw.coerceAtMost(500f), nh.coerceAtMost(500f), repack = true)
                                }
                            }
                        }
                    },
                    label = { Text(Str.card_dims_w) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = customH,
                    onValueChange = { v ->
                        if (v.length <= 3 && v.all { it.isDigit() }) {
                            customH = v
                            v.toIntOrNull()?.takeIf { it in 20..500 }?.let { mm ->
                                selected?.let { c ->
                                    val (nw, nh) = SheetArranger.aspectResize(
                                        c.widthMm, c.heightMm, c.widthMm, mm.toFloat(),
                                    )
                                    viewModel.resizeCard(c.id, nw.coerceAtMost(500f), nh.coerceAtMost(500f), repack = true)
                                }
                            }
                        }
                    },
                    label = { Text(Str.card_dims_h) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            if (selected == null) {
                Text(
                    Str.custom_card_hint,
                    fontSize = 11.sp,
                    color = com.appprint.studio.ui.theme.glassInkMuted(),
                    lineHeight = 16.sp,
                )
                Button(
                    onClick = {
                        val w = customW.toIntOrNull() ?: CardType.CUSTOM.widthMm.toInt()
                        val h = customH.toIntOrNull() ?: CardType.CUSTOM.heightMm.toInt()
                        onReplaceImage(viewModel.addCustomCard(w.toFloat(), h.toFloat()))
                    },
                    
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
                ) {
                    Text(Str.custom_card_create, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
        }
        }

        // ── بطاقاتك على الورقة (n) — كل البطاقات مع تعديل مباشر ───────────
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                Str.your_cards.fmt((if (activeFilter == null) state.cards else state.cards.filter { it.type == activeFilter }).size),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
            )
            if (state.cards.isNotEmpty()) {
                TextButton(
                    onClick = onClearAllRequest,
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        containerColor = scheme.tertiaryContainer,
                        contentColor = scheme.onTertiaryContainer,
                    ),
                    
                    modifier = Modifier.heightIn(min = 30.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                ) {
                    Text(Str.clear_all, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        val visibleCards = if (activeFilter == null) state.cards else state.cards.filter { it.type == activeFilter }
        if (state.cards.isEmpty()) {
            Text(
                Str.empty_title,
                style = MaterialTheme.typography.bodyMedium,
                color = com.appprint.studio.ui.theme.glassInkMuted(),
                modifier = Modifier.padding(vertical = 24.dp),
            )
        } else if (visibleCards.isEmpty()) {
            Text(
                "لا توجد بطاقات من هذا النوع. اختر نوعاً آخر أو غيّر نوع بطاقة محددة.",
                style = MaterialTheme.typography.bodyMedium,
                color = com.appprint.studio.ui.theme.glassInkMuted(),
                modifier = Modifier.padding(vertical = 16.dp),
            )
        } else {
            visibleCards.forEach { card ->
                CardEditorRow(
                    card = card,
                    state = state,
                    selected = card.id == state.selectedCardId,
                    onSelect = { viewModel.selectCard(card.id) },
                    viewModel = viewModel,
                    onReplaceImage = onReplaceImage,
                    onRequestSwap = onRequestSwap,
                    onRowMeasured = { id, y, h ->
                        val old = rowLayouts[id]
                        if (old == null || kotlin.math.abs(old.first - y) > 1f || kotlin.math.abs(old.second - h) > 1f) {
                            rowLayouts = rowLayouts + (id to (y to h))
                        }
                    },
                )
            }
        }
    }
}

/** One editable card block in the list — exactly the design's card editor card. */
@Composable
private fun CardEditorRow(
    card: CardItem,
    state: TabatiUiState,
    selected: Boolean,
    onSelect: () -> Unit,
    viewModel: TabatiViewModel,
    onReplaceImage: (Long) -> Unit,
    onRequestSwap: (Long) -> Unit,
    onRowMeasured: (Long, Float, Float) -> Unit = { _, _, _ -> },
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val totalDeg = SheetArranger.totalRotation(card).toInt()
    val angleSliderState = rememberSliderState(
        value = totalDeg.toFloat(),
        trackRange = 0f..360f,
    )
    angleSliderState.value = totalDeg.toFloat()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Position relative to the scroll content (stable while scrolling), so CardsPanel
            // can animateScrollTo this exact stable card ID without guessing an index.
            .onGloballyPositioned { onRowMeasured(card.id, it.positionInParent().y, it.size.height.toFloat()) }
            .clip(StudioShapes.large)
            .background(if (selected) scheme.surfaceContainerHighest else scheme.surfaceContainer)
            .border(1.5.dp, if (selected) scheme.primary else scheme.outlineVariant, StudioShapes.large)
            .clickable(interactionSource = interaction, indication = null, onClick = onSelect)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = card.name,
                onValueChange = { viewModel.renameCard(card.id, it) },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.weight(1f),
            )
            Spacer8()
            if (state.pageCount > 1) {
                Box(
                    modifier = Modifier
                        .clip(StudioShapes.full)
                        .background(scheme.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        "ورقة ${card.page + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSecondaryContainer,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(StudioShapes.full)
                        .background(scheme.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        "ورقة 1",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSecondaryContainer,
                    )
                }
            }
        }

        if (state.pageCount > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (0 until state.pageCount).forEach { page ->
                    val isCurrent = card.page == page
                    Text(
                        text = "${page + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isCurrent) scheme.onPrimary else scheme.onSurface,
                        modifier = Modifier
                            .clip(StudioShapes.full)
                            .background(if (isCurrent) scheme.primary else scheme.surfaceContainerHigh)
                            .clickable { viewModel.moveCardToPage(card.id, page) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        if (card.detectedLabel.isNotEmpty()) {
            Text(
                card.detectedLabel,
                style = MaterialTheme.typography.labelSmall,
                // Inside the card's own `surfaceContainer` row.
                color = scheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = formatDim(card.widthMm),
                onValueChange = { v ->
                    v.toFloatOrNull()?.let { w ->
                        val h = (w * card.heightMm / card.widthMm).coerceIn(20f, 500f)
                        viewModel.resizeCard(card.id, w.coerceIn(20f, 500f), h, repack = true)
                    }
                },
                label = { Text(Str.card_dims_w) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = formatDim(card.heightMm),
                onValueChange = { v ->
                    v.toFloatOrNull()?.let { h ->
                        val w = (h * card.widthMm / card.heightMm).coerceIn(20f, 500f)
                        viewModel.resizeCard(card.id, w, h.coerceIn(20f, 500f), repack = true)
                    }
                },
                label = { Text(Str.card_dims_h) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        // 360° — slider + quick angle chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(StudioShapes.medium)
                .background(scheme.surfaceContainerLow)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Autorenew, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer6()
                Text(
                    Str.rotate_free,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .clip(StudioShapes.full)
                        .background(scheme.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        "${totalDeg}°",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSecondaryContainer,
                    )
                }
            }
            Slider(
                state = angleSliderState,
                onValueChange = { v -> viewModel.setCardAngle360(card.id, v, magneticSnap = false) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(0f, 45f, 90f, 180f, 270f).forEach { deg ->
                    val isActive = totalDeg == deg.toInt()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(StudioShapes.full)
                            .background(if (isActive) scheme.primary else scheme.surfaceContainerHigh)
                            .clickable { viewModel.setCardAngle360(card.id, deg, magneticSnap = false) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${deg.toInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isActive) scheme.onPrimary else scheme.onSurface,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(StudioShapes.full)
                        .background(scheme.surfaceContainerHigh)
                        .clickable { viewModel.setCardAngle360(card.id, (totalDeg + 15f) % 360f, magneticSnap = false) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = Str.plus_15,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }

        // border / guides toggles + replace / swap / copy / delete
        FlexBox(config = { wrap(FlexWrap.Wrap); rowGap(6.dp); columnGap(6.dp) }) {
            MiniTogglePill(
                label = "${Str.frame_on_card}: ${if (card.border) Str.enabled else Str.disabled}",
                onClick = { viewModel.updateCard(card.id) { it.copy(border = !it.border) } },
            )
            MiniTogglePill(
                label = "${Str.guides_on_card}: ${if (card.guides) Str.enabled else Str.disabled}",
                onClick = { viewModel.updateCard(card.id) { it.copy(guides = !it.guides) } },
            )
            PanelIconPill(Icons.Filled.Image, Str.replace_image) { onReplaceImage(card.id) }
            if (state.cards.size > 1) {
                PanelIconPill(Icons.Filled.SwapHoriz, Str.swap, accent = true) { onRequestSwap(card.id) }
            }
            PanelIconPill(Icons.Filled.ContentCopy, Str.duplicate) { viewModel.duplicateCard(card.id) }
            PanelIconPill(Icons.Filled.Delete, Str.remove, danger = true) { viewModel.deleteCard(card.id) }
        }
    }
}

private fun formatDim(v: Float): String =
    "%.1f".fmt(v).trimEnd('0').trimEnd('.')

@Composable
private fun MiniTogglePill(label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = scheme.onSurface,
        modifier = Modifier
            .clip(StudioShapes.full)
            .background(scheme.surfaceContainerLow)
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

@Composable
private fun PanelIconPill(
    icon: ImageVector,
    label: String,
    accent: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val bg = when {
        danger -> scheme.tertiaryContainer
        accent -> scheme.secondaryContainer
        else -> scheme.surfaceContainerLow
    }
    val fg = when {
        danger -> scheme.onTertiaryContainer
        accent -> scheme.onSecondaryContainer
        else -> scheme.onSurface
    }
    Row(
        modifier = Modifier
            .clip(StudioShapes.full)
            .background(bg)
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1)
    }
}

@Composable
private fun TypeGridChip(type: CardType, active: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val radius by animateDpAsState(if (pressed) 10.dp else 18.dp, androidx.compose.animation.core.spring(dampingRatio = 0.82f, stiffness = 300f), label = "typeChipRadius")
    val shape = RoundedCornerShape(radius)
    val iconVector = when (type) {
        CardType.NATIONAL -> Icons.Filled.Person
        CardType.PASSPORT -> Icons.Filled.TravelExplore
        CardType.RESIDENCE -> Icons.Filled.Home
        CardType.RATION -> Icons.Filled.ShoppingCart
        CardType.DRIVING -> Icons.Filled.DriveEta
        CardType.VOTER -> Icons.Filled.HowToVote
        CardType.STUDENT -> Icons.Filled.School
        CardType.CUSTOM -> Icons.Filled.Tune
    }
    // Mini card preview keeps the real card proportions (like the original diagram).
    val aspect = (type.widthMm / type.heightMm).coerceIn(0.72f, 1.75f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clip(shape)
            .background(if (active) scheme.primaryContainer else scheme.surfaceContainerHigh, shape)
            .border(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) scheme.primary else scheme.outlineVariant,
                shape = shape,
            )
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .height(34.dp)
                .width((34f * aspect).dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color(type.brandColorHex))
                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(iconVector, contentDescription = null, tint = contrastingTextColor(Color(type.brandColorHex)), modifier = Modifier.size(15.dp))
        }
        Text(
            type.labelAr,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (active) scheme.onPrimaryContainer else scheme.onSurface,
            maxLines = 2,
            lineHeight = 15.sp,
        )
        Text(
            text = "${type.widthMm} × ${type.heightMm} مم",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------- enhance

@Composable
private fun ManualCropEditor(card: CardItem, viewModel: TabatiViewModel) {
    val scheme = MaterialTheme.colorScheme
    val bitmap = rememberCardBitmap(card.imageUri.orEmpty())
    var crop by remember(card.id, card.crop) { mutableStateOf((card.crop ?: CropRect.FULL).normalized()) }
    var edge by remember { mutableStateOf(0) } // 0=left 1=top 2=right 3=bottom
    // Pinch-zoom + two-finger pan for the crop preview. Visual only — the drag math below
    // maps pointer positions through this transform, so edges stay 1:1 with the finger.
    var cropZoom by remember(card.id) { mutableStateOf(1f) }
    var cropPan by remember(card.id) { mutableStateOf(Offset.Zero) }
    var previewW by remember(card.id) { mutableStateOf(1f) }
    var previewH by remember(card.id) { mutableStateOf(1f) }
    val ratio = if (bitmap != null && bitmap.height > 0) bitmap.width.toFloat() / bitmap.height else (card.widthMm / card.heightMm).coerceIn(0.4f, 2.5f)
    val safeRatio = ratio.coerceIn(0.4f, 2.5f)
    val density = LocalDensity.current
    // Official sizes come ONLY from the app's CardType guide — never invented dimensions.
    var officialType by remember(card.id) { mutableStateOf<CardType?>(card.type) }
    fun aspectLockedCrop(type: CardType): CropRect {
        val target = (type.widthMm / type.heightMm).coerceIn(0.4f, 2.5f)
        val k = (target / safeRatio).coerceIn(0.2f, 5f) // normalized width / height
        val cw = if (k >= 1f) 1f else k
        val ch = if (k >= 1f) 1f / k else 1f
        return CropRect((1f - cw) / 2f, (1f - ch) / 2f, (1f + cw) / 2f, (1f + ch) / 2f).normalized()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
    PanelSectionHeader(Str.manual_crop)
    Text(Str.manual_crop_hint, style = MaterialTheme.typography.bodySmall, color = com.appprint.studio.ui.theme.glassInkMuted())
    // Official-size chips (existing guide types) ? one tap locks the crop to the official ratio.
    val officialScroll = rememberScrollState()
    LaunchedEffect(officialType) {
        val idx = CardType.PRINTABLE.indexOf(officialType).coerceAtLeast(0)
        officialScroll.animateScrollTo((idx * 92).coerceAtMost(officialScroll.maxValue))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalEdgeFade(feather = 16.dp)
            .horizontalWheelScroll(officialScroll)
            .horizontalScroll(officialScroll)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CardType.PRINTABLE.forEach { type ->
            val active = officialType == type
            val chipInteraction = remember(type) { MutableInteractionSource() }
            Text(
                "${type.shortAr} ${type.widthMm}×${type.heightMm}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (active) scheme.onPrimary else scheme.onSurface,
                modifier = Modifier
                    .clip(StudioShapes.full)
                    .background(if (active) scheme.primary else scheme.surfaceContainerHigh)
                    .pressScale(chipInteraction)
                    .clickable(interactionSource = chipInteraction, indication = null) {
                        officialType = type
                        crop = aspectLockedCrop(type)
                        cropZoom = 1f
                        cropPan = Offset.Zero
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
    BoxWithConstraints(
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .clip(StudioShapes.large)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.30f), StudioShapes.large),
    ) {
        // Keep the preview compact (<= 240 dp tall, <= 320 dp wide) so the whole crop editor
        // fits on small screens without requiring a scroll, while preserving the exact image
        // aspect ratio so crop-edge drag math stays 1:1 with the finger.
        val w = minOf(maxWidth, (240.dp * safeRatio).coerceIn(140.dp, 320.dp))
        val h = w / safeRatio
        val wPx = with(density) { w.toPx() }.coerceAtLeast(1f)
        val hPx = with(density) { h.toPx() }
        LaunchedEffect(wPx, hPx) { previewW = wPx; previewH = hPx }
        // Zoom clamp: the zoomed content must keep covering the whole preview box.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(h)
                .pointerInput(wPx, hPx, cropZoom, cropPan) {
                    // When zoomed in, a single-finger drag pans the image (so the user can
                    // inspect detail). At 1x, a drag moves the nearest crop edge.
                    detectDragGestures(
                        onDragStart = { pos ->
                            if (cropZoom <= 1.01f) {
                                val cx = (pos.x - cropPan.x) / cropZoom
                                val cy = (pos.y - cropPan.y) / cropZoom
                                val dl = abs(cx - crop.left * wPx)
                                val dt = abs(cy - crop.top * hPx)
                                val dr = abs(cx - crop.right * wPx)
                                val db = abs(cy - crop.bottom * hPx)
                                edge = listOf(dl, dt, dr, db).indexOf(minOf(dl, dt, dr, db))
                            }
                        },
                        onDrag = { change, dragAmount ->
                            if (cropZoom > 1.01f) {
                                val maxPanX = ((cropZoom - 1f) / 2f) * wPx
                                val maxPanY = ((cropZoom - 1f) / 2f) * hPx
                                cropPan = Offset(
                                    (cropPan.x + dragAmount.x).coerceIn(-maxPanX, maxPanX),
                                    (cropPan.y + dragAmount.y).coerceIn(-maxPanY, maxPanY),
                                )
                            } else {
                                val cx = (change.position.x - cropPan.x) / cropZoom
                                val cy = (change.position.y - cropPan.y) / cropZoom
                                val nx = (cx / wPx).coerceIn(0f, 1f)
                                val ny = (cy / hPx).coerceIn(0f, 1f)
                                crop = when (edge) {
                                    0 -> crop.copy(left = nx.coerceAtMost(crop.right - 0.02f)).normalized()
                                    1 -> crop.copy(top = ny.coerceAtMost(crop.bottom - 0.02f)).normalized()
                                    2 -> crop.copy(right = nx.coerceAtLeast(crop.left + 0.02f)).normalized()
                                    else -> crop.copy(bottom = ny.coerceAtLeast(crop.top + 0.02f)).normalized()
                                }
                            }
                        },
                    )
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = cropZoom
                        scaleY = cropZoom
                        translationX = cropPan.x
                        translationY = cropPan.y
                    },
            ) {
            if (bitmap != null) {
                Image(bitmap = bitmap, contentDescription = card.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rect = androidx.compose.ui.geometry.Rect(crop.left * size.width, crop.top * size.height, crop.right * size.width, crop.bottom * size.height)
                val dim = Color.Black.copy(alpha = 0.55f)
                drawRect(dim, Offset.Zero, Size(size.width, rect.top))
                drawRect(dim, Offset(0f, rect.bottom), Size(size.width, size.height - rect.bottom))
                drawRect(dim, Offset(0f, rect.top), Size(rect.left, rect.height))
                drawRect(dim, Offset(rect.right, rect.top), Size(size.width - rect.right, rect.height))
                // Four draggable edges: the active one lights up so the gesture is obvious.
                val edgeWidth = 2.5.dp.toPx()
                val activeWidth = 4.dp.toPx()
                drawLine(if (edge == 0) scheme.primary else Color.White, Offset(rect.left, rect.top), Offset(rect.left, rect.bottom), if (edge == 0) activeWidth else edgeWidth)
                drawLine(if (edge == 1) scheme.primary else Color.White, Offset(rect.left, rect.top), Offset(rect.right, rect.top), if (edge == 1) activeWidth else edgeWidth)
                drawLine(if (edge == 2) scheme.primary else Color.White, Offset(rect.right, rect.top), Offset(rect.right, rect.bottom), if (edge == 2) activeWidth else edgeWidth)
                drawLine(if (edge == 3) scheme.primary else Color.White, Offset(rect.left, rect.bottom), Offset(rect.right, rect.bottom), if (edge == 3) activeWidth else edgeWidth)
                // Corner L-brackets + FOUR grouped oval handles (top/bottom horizontal,
                // left/right vertical) instead of eight scattered dots.
                val corner = 14.dp.toPx()
                val bracketW = 3.dp.toPx()
                listOf(
                    Offset(rect.left, rect.top) to Pair(1f, 1f),
                    Offset(rect.right, rect.top) to Pair(-1f, 1f),
                    Offset(rect.left, rect.bottom) to Pair(1f, -1f),
                    Offset(rect.right, rect.bottom) to Pair(-1f, -1f),
                ).forEach { (p, dir) ->
                    drawLine(Color.White, p, Offset(p.x + corner * dir.first, p.y), bracketW)
                    drawLine(Color.White, p, Offset(p.x, p.y + corner * dir.second), bracketW)
                }
                fun oval(cx: Float, cy: Float, horizontal: Boolean, selected: Boolean) {
                    val long = 38.dp.toPx()
                    val short = 11.dp.toPx()
                    val w = if (horizontal) long else short
                    val h = if (horizontal) short else long
                    val tl = Offset(cx - w / 2f, cy - h / 2f)
                    val cr = androidx.compose.ui.geometry.CornerRadius(minOf(w, h) / 2f, minOf(w, h) / 2f)
                    drawRoundRect(Color.White, topLeft = Offset(tl.x - 1f, tl.y - 1f), size = Size(w + 2f, h + 2f), cornerRadius = cr)
                    drawRoundRect(if (selected) scheme.primary else scheme.primaryContainer, topLeft = tl, size = Size(w, h), cornerRadius = cr)
                    val grip = 12.dp.toPx()
                    if (horizontal) {
                        drawLine(Color.White, Offset(cx - grip / 2f, cy), Offset(cx + grip / 2f, cy), 1.4.dp.toPx())
                    } else {
                        drawLine(Color.White, Offset(cx, cy - grip / 2f), Offset(cx, cy + grip / 2f), 1.4.dp.toPx())
                    }
                }
                oval(rect.center.x, rect.top, true, edge == 1)
                oval(rect.center.x, rect.bottom, true, edge == 3)
                oval(rect.left, rect.center.y, false, edge == 0)
                oval(rect.right, rect.center.y, false, edge == 2)
            }
        }
        }
    }
    // Zoom + reset controls at the TOP of the preview (never covering the oval handles),
    // beside a «الافتراضي» chip that restores the default card / ID ratio.
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        androidx.compose.material3.Surface(shape = StudioShapes.full, color = scheme.surfaceContainerHigh) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                com.appprint.studio.ui.components.ExpressiveIconButton(
                    onClick = {
                        val next = (cropZoom - 0.25f).coerceIn(1f, 4f)
                        val maxPanX = ((next - 1f) / 2f) * previewW
                        val maxPanY = ((next - 1f) / 2f) * previewH
                        cropZoom = next
                        cropPan = if (next <= 1.01f) Offset.Zero else Offset(cropPan.x.coerceIn(-maxPanX, maxPanX), cropPan.y.coerceIn(-maxPanY, maxPanY))
                    },
                    contentDescription = "تصغير المعاينة",
                    size = 28.dp,
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                ) { Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(14.dp)) }
                Text("${(cropZoom * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 4.dp), color = scheme.onSurface)
                com.appprint.studio.ui.components.ExpressiveIconButton(
                    onClick = { cropZoom = (cropZoom + 0.25f).coerceIn(1f, 4f) },
                    contentDescription = "تكبير المعاينة",
                    size = 28.dp,
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                ) { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp)) }
                androidx.compose.material3.TextButton(onClick = { cropZoom = 1f; cropPan = Offset.Zero }) {
                    Text("إعادة الحجم", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        androidx.compose.material3.TextButton(
            onClick = {
                officialType = null
                val fitted = com.appprint.studio.core.export.PrintGeometry.fitToCard(card.imageWidthPx, card.imageHeightPx, card.widthMm, card.heightMm)
                crop = fitted ?: CropRect.FULL
                cropZoom = 1f; cropPan = Offset.Zero
            },
        ) { Text("الافتراضي للبطاقة", style = MaterialTheme.typography.labelSmall) }
    }
    if (cropZoom > 1.01f) {
        Text(
            "اسحب الصورة لتحريك المعاينة. أعد التكبير إلى 100% لتحريك حواف القص.",
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
        )
    }

    // Precise edge controls grouped by axis: horizontal (????/????) and vertical (????/????).
    @Composable
    fun EdgeNudge(label: String, idx: Int, modifier: Modifier = Modifier) {
        val value = when (idx) { 0 -> crop.left; 1 -> crop.top; 2 -> crop.right; else -> crop.bottom }
        Row(
            modifier = modifier
                .clip(StudioShapes.full)
                .background(scheme.surfaceContainerHigh)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            com.appprint.studio.ui.components.ExpressiveIconButton(
                onClick = { officialType = null; crop = nudge(crop, idx, -0.005f) },
                contentDescription = "-",
                size = 28.dp,
                containerColor = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
            ) { Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(14.dp)) }
            Text(
                ((value * 100f).toInt().toString() + "%"),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(36.dp),
                color = scheme.onSurface,
            )
            com.appprint.studio.ui.components.ExpressiveIconButton(
                onClick = { officialType = null; crop = nudge(crop, idx, 0.005f) },
                contentDescription = "+",
                size = 28.dp,
                containerColor = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
            ) { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp)) }
        }
    }
    // Grouped by axis (no scattered buttons): horizontal edges together, vertical together.
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EdgeNudge(Str.crop_left, 0, Modifier.weight(1f))
            EdgeNudge(Str.crop_right, 2, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EdgeNudge(Str.crop_top, 1, Modifier.weight(1f))
            EdgeNudge(Str.crop_bottom, 3, Modifier.weight(1f))
        }
    }

    // Applies ONLY to the selected card (card.id), never to all cards.
    androidx.compose.material3.Button(onClick = {
        if (officialType != null) viewModel.applyCardType(card.id, officialType!!)
        viewModel.setManualCrop(card.id, crop)
    }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(Str.apply_on_selected, fontWeight = FontWeight.ExtraBold)
    }
    }
}
/** M3 Material +/− glyph morph, unclipped (SizeTransform clip=false) — never a shaved triangle. */
@Composable
private fun MorphSign(expanded: Boolean, tint: Color) {
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val fastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    androidx.compose.animation.AnimatedContent(
        targetState = expanded,
        transitionSpec = {
            (androidx.compose.animation.fadeIn(effects) +
                androidx.compose.animation.scaleIn(initialScale = 0.72f, animationSpec = spatial)) togetherWith
                (androidx.compose.animation.fadeOut(fastEffects) +
                    androidx.compose.animation.scaleOut(targetScale = 0.72f, animationSpec = fastSpatial)) using
                androidx.compose.animation.SizeTransform(clip = false)
        },
        contentAlignment = Alignment.Center,
        label = "typeToggleSign",
    ) { open ->
        Icon(
            imageVector = if (open) Icons.Filled.Remove else Icons.Filled.Add,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

private fun nudge(c: CropRect, idx: Int, d: Float): CropRect = when (idx) {
    0 -> c.copy(left = (c.left + d).coerceIn(0f, c.right - 0.02f)).normalized()
    1 -> c.copy(top = (c.top + d).coerceIn(0f, c.bottom - 0.02f)).normalized()
    2 -> c.copy(right = (c.right + d).coerceIn(c.left + 0.02f, 1f)).normalized()
    else -> c.copy(bottom = (c.bottom + d).coerceIn(c.top + 0.02f, 1f)).normalized()
}

@Composable
fun EnhancePanel(state: TabatiUiState, viewModel: TabatiViewModel) {
    val scheme = MaterialTheme.colorScheme
    // The panel must never be a dead end. If the current selection is missing or is a
    // demo card without a photo, fall back to any real image card (current page first)
    // and keep the ViewModel selection in sync so every action has a target.
    val selected = state.selectedCard?.takeIf { it.imageUri != null }
        ?: state.cardsOnPage.firstOrNull { it.imageUri != null }
        ?: state.cards.firstOrNull { it.imageUri != null }
    val selectedId = selected?.id
    LaunchedEffect(selectedId) {
        if (selectedId != null && state.selectedCardId != selectedId) viewModel.selectCard(selectedId)
    }
    val imageCount = state.cards.count { it.imageUri != null }
    var manualCropOpen by remember { mutableStateOf(false) }
    // Crop is a mode, not a permanent block: it appears only after tapping «قص يدوي» and
    // closes when the target card changes, so its preview is never shown unbidden.
    LaunchedEffect(selectedId) { manualCropOpen = false }
    // Quick action «قص يدوي دقيق» (long-press menu): open this panel with the editor expanded.
    LaunchedEffect(state.openManualCropRequest) {
        if (state.openManualCropRequest) {
            manualCropOpen = true
            viewModel.consumeManualCropRequest()
        }
    }

    PanelScaffold(title = Str.section_enhance, state = state, viewModel = viewModel) {
        if (state.cards.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PanelChoiceChip(
                    Str.enhance_scope_one,
                    selected = state.enhanceScope == com.appprint.studio.ui.EnhanceScope.SINGLE,
                    onClick = { viewModel.setEnhanceScope(com.appprint.studio.ui.EnhanceScope.SINGLE) },
                    modifier = Modifier.weight(1f),
                )
                PanelChoiceChip(
                    Str.enhance_scope_all.fmt(imageCount),
                    selected = state.enhanceScope == com.appprint.studio.ui.EnhanceScope.ALL,
                    onClick = { viewModel.setEnhanceScope(com.appprint.studio.ui.EnhanceScope.ALL) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // pending bulk-confirm banner (تأكيد / إلغاء) — liquid show/hide, content flows smoothly.
        androidx.compose.animation.AnimatedVisibility(
            visible = state.pendingBulkPatch != null,
            enter = androidx.compose.animation.expandVertically(animationSpec = Motion.waterSize(), expandFrom = Alignment.Top) +
                androidx.compose.animation.fadeIn(Motion.effects()),
            exit = androidx.compose.animation.shrinkVertically(animationSpec = Motion.waterSize(), shrinkTowards = Alignment.Top) +
                androidx.compose.animation.fadeOut(Motion.effects()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(StudioShapes.large)
                    .background(scheme.secondaryContainer)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    Str.bulk_question.fmt(imageCount),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = scheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = Str.confirm,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = scheme.onPrimary,
                    modifier = Modifier
                        .clip(StudioShapes.full)
                        .background(scheme.primary)
                        .clickable { viewModel.confirmPendingBulkEnhance() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
                Text(
                    text = Str.cancel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    // Own `surfaceContainerLow` chip.
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(StudioShapes.full)
                        .background(scheme.surfaceContainerLow)
                        .clickable { viewModel.dismissPendingBulk() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        if (selected == null) {
            Text(
                Str.enhance_no_image,
                style = MaterialTheme.typography.bodyMedium,
                color = com.appprint.studio.ui.theme.glassInkMuted(),
                modifier = Modifier.padding(vertical = 32.dp),
            )
            return@PanelScaffold
        }

        FlexBox(config = { wrap(FlexWrap.Wrap); rowGap(6.dp); columnGap(6.dp) }) {
            ActionPill(
                icon = Icons.Filled.AutoAwesome,
                label = Str.enhance_auto,
                container = scheme.primary,
                onContainer = scheme.onPrimary,
                onClick = {
                    if (state.enhanceScope == com.appprint.studio.ui.EnhanceScope.ALL && imageCount > 1) {
                        viewModel.requestPendingBulkEnhance(com.appprint.studio.core.model.EnhanceSettings.AUTO)
                    } else {
                        viewModel.autoEnhanceSelected()
                    }
                },
            )
            ActionPill(
                icon = Icons.Filled.Crop,
                label = Str.auto_crop,
                container = scheme.secondaryContainer,
                onContainer = scheme.onSecondaryContainer,
                enabled = !state.processing,
                onClick = viewModel::autoCropSelected,
                onLongClick = viewModel::autoCropAll,
            )
            ActionPill(
                icon = Icons.Filled.Crop,
                label = Str.manual_crop,
                container = if (manualCropOpen) scheme.primary else scheme.tertiaryContainer,
                onContainer = if (manualCropOpen) scheme.onPrimary else scheme.onTertiaryContainer,
                onClick = { manualCropOpen = !manualCropOpen },
            )
            ActionPill(
                label = if (state.compareBefore) Str.compare_after else Str.compare_before,
                container = if (state.compareBefore) scheme.primary else scheme.surfaceContainerHighest,
                onContainer = if (state.compareBefore) scheme.onPrimary else scheme.onSurface,
                onClick = viewModel::toggleCompareBefore,
            )
            if (state.cards.size > 1) {
                ActionPill(
                    icon = Icons.Filled.ContentCopy,
                    label = Str.copy_enhance_all,
                    container = scheme.surfaceContainerHighest,
                    onContainer = scheme.onSurface,
                    onClick = { viewModel.requestPendingBulkEnhance(selected.enhance) },
                )
                ActionPill(
                    label = Str.reset,
                    container = scheme.tertiaryContainer,
                    onContainer = scheme.onTertiaryContainer,
                    onClick = viewModel::resetAllEnhance,
                )
            }
        }

        PanelToggleRow(
            title = Str.shadow_lift,
            checked = selected.enhance.shadowLift,
            onCheckedChange = { v -> viewModel.updateSelectedEnhance { it.copy(shadowLift = v) } },
        )
        PanelToggleRow(
            title = Str.optional_edge_crop,
            checked = state.settings.autoCropEdges,
            onCheckedChange = viewModel::setAutoCropEdges,
        )
        // Manual precise crop opens only when its action is selected; drag the edges or use +/-.
        androidx.compose.animation.AnimatedVisibility(
            visible = manualCropOpen,
            enter = androidx.compose.animation.expandVertically(animationSpec = Motion.waterSize(), expandFrom = Alignment.Top) + androidx.compose.animation.fadeIn(Motion.effects()),
            exit = androidx.compose.animation.shrinkVertically(animationSpec = Motion.waterSize(), shrinkTowards = Alignment.Top) + androidx.compose.animation.fadeOut(Motion.effects()),
        ) {
            ManualCropEditor(selected, viewModel)
        }

        // فلاتر التحسين السريعة — نفس نمط أيقونات نافذة «Filter» (صورة + سطور) وبأسماء عربية
        PanelSectionHeader(Str.filter_title)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            EnhanceMode.FILTERS.forEach { mode ->
                FilterCard(
                    label = filterLabel(mode),
                    selected = selected.enhance.mode == mode,
                    onClick = { viewModel.updateSelectedEnhance { com.appprint.studio.core.model.EnhanceSettings.preset(mode) } },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        SectionBox {
            PanelSliderRow(Str.brightness, selected.enhance.brightness, 50f..180f, { v -> viewModel.updateSelectedEnhance { it.copy(brightness = v) } }, "${selected.enhance.brightness.toInt()}%", steps = 129)
            PanelSliderRow(Str.contrast, selected.enhance.contrast, 50f..180f, { v -> viewModel.updateSelectedEnhance { it.copy(contrast = v) } }, "${selected.enhance.contrast.toInt()}%", steps = 129)
            PanelSliderRow(Str.saturation, selected.enhance.saturation, 50f..180f, { v -> viewModel.updateSelectedEnhance { it.copy(saturation = v) } }, "${selected.enhance.saturation.toInt()}%", steps = 129)
            PanelSliderRow(Str.sharpness, selected.enhance.sharpness, 50f..180f, { v -> viewModel.updateSelectedEnhance { it.copy(sharpness = v) } }, "${selected.enhance.sharpness.toInt()}%", steps = 129)
            PanelSliderRow(Str.tilt, selected.enhance.tilt, -15f..15f, { v -> viewModel.setTiltSelected(v) }, "${selected.enhance.tilt}°", steps = 59)
        }

        Text(
            text = Str.reset_this_card,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(StudioShapes.full)
                .border(1.dp, scheme.outlineVariant, StudioShapes.full)
                .clickable { viewModel.resetSelectedEnhanceOriginal() }
                .padding(vertical = 10.dp),
        )
    }
}

/** اسم الفلتر بالعربية — نفس أسماء نافذة «Filter». */
private fun filterLabel(mode: EnhanceMode): String = when (mode) {
    EnhanceMode.NONE -> Str.filter_none
    EnhanceMode.CLEAN -> Str.filter_clean
    EnhanceMode.NATURAL -> Str.filter_natural
    EnhanceMode.GRAYSCALE -> Str.filter_grayscale
    EnhanceMode.BW -> Str.filter_bw
}

/**
 * بطاقة فلتر التحسين — نفس تصميم أيقونات «Filter»: إطار مستدير بأيقونة صورة + سطور،
 * والاسم العربي تحتها؛ المحدد بإطار ملوّن وخلفية ثانوية.
 */
@Composable
private fun FilterCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh)
            .border(2.dp, if (selected) scheme.primary else scheme.outlineVariant, RoundedCornerShape(14.dp))
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        FilterGlyph(selected = selected)
        Text(
            text = label,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 2,
            color = if (selected) scheme.onSecondaryContainer else scheme.onSurface,
        )
    }
}

/** أيقونة الفلتر — صورة (جبل وشمس) مع سطور نصية بجانبها، كما في نافذة Filter. */
@Composable
private fun FilterGlyph(selected: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val tint = if (selected) scheme.primary else scheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            Icons.Filled.Image,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
            Box(
                modifier = Modifier
                    .width(9.dp)
                    .height(1.5.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(tint),
            )
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(1.5.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(tint.copy(alpha = 0.65f)),
            )
        }
    }
}

@Composable
private fun ActionPill(
    label: String,
    container: Color,
    onContainer: Color,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .clip(StudioShapes.full)
            .background(container.copy(alpha = if (enabled) 1f else 0.4f))
            .pressScale(interaction)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick,
                        onLongClick = { onLongClick() },
                    )
                } else {
                    Modifier.clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
                },
            )
            .semantics { role = Role.Button }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = onContainer, modifier = Modifier.size(15.dp)) }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = onContainer,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------- borders

@Composable
fun BordersPanel(state: TabatiUiState, viewModel: TabatiViewModel) {
    val scheme = MaterialTheme.colorScheme
    val frame = state.settings.frame
    val allOff = frame.allFramesOff

    PanelScaffold(title = Str.section_borders, state = state, viewModel = viewModel) {
        // master switch — full-width primary pill with visibility icon
        Button(
            onClick = viewModel::toggleAllFrames,
            
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
        ) {
            Icon(
                if (allOff) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer6()
            Text(
                if (allOff) Str.show_all_frames else Str.hide_all_frames,
                fontWeight = FontWeight.Black,
                maxLines = 1,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FrameToggleRow(Str.frame_sheet, frame.sheet) { v -> viewModel.setFrame { it.copy(sheet = v) } }
            FrameToggleRow(Str.frame_card, frame.card) { v -> viewModel.setFrame { it.copy(card = v) } }
            FrameToggleRow(Str.frame_guides, frame.guides) { v -> viewModel.setFrame { it.copy(guides = v) } }
            FrameToggleRow(Str.frame_ruler, frame.ruler) { v -> viewModel.setFrame { it.copy(ruler = v) } }
        }

        PanelSectionHeader(Str.frame_bg)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BgSwatch(Str.white, selected = frame.background == SheetBackground.WHITE, swatch = Color.White) {
                viewModel.setFrameBackground(SheetBackground.WHITE)
            }
            BgSwatch(Str.offwhite, selected = frame.background == SheetBackground.OFFWHITE, swatch = Color(0xFFFDFAF1)) {
                viewModel.setFrameBackground(SheetBackground.OFFWHITE)
            }
            BgSwatch(Str.transparent, selected = frame.background == SheetBackground.TRANSPARENT, swatch = null) {
                viewModel.setFrameBackground(SheetBackground.TRANSPARENT)
            }
        }

        SectionBox {
            PanelSliderRow(
                label = Str.thickness,
                value = frame.thickness,
                valueRange = 0f..3f,
                onValueChange = viewModel::setFrameThickness,
                valueText = "${"%.1f".fmt(frame.thickness)} px",
                steps = 5,
            )
        }

        PanelSectionHeader(Str.frame_color)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FrameColorDot(Str.color_black, hex = 0xFF111111L, selected = frame.colorHex == 0xFF111111L) { viewModel.setFrameColor(0xFF111111L) }
            FrameColorDot(Str.color_gray, hex = 0xFF888888L, selected = frame.colorHex == 0xFF888888L) { viewModel.setFrameColor(0xFF888888L) }
            FrameColorDot(Str.color_red, hex = 0xFFC8102EL, selected = frame.colorHex == 0xFFC8102EL) { viewModel.setFrameColor(0xFFC8102EL) }
            FrameColorDot(Str.color_none, hex = null, selected = frame.colorHex == 0L) { viewModel.setFrameColor(0L) }
        }

        PanelSectionHeader(Str.frame_style)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PanelChoiceChip(Str.solid, selected = frame.style == FrameStyle.SOLID, onClick = { viewModel.setFrameStyle(FrameStyle.SOLID) }, modifier = Modifier.weight(1f))
            PanelChoiceChip(Str.dashed, selected = frame.style == FrameStyle.DASHED, onClick = { viewModel.setFrameStyle(FrameStyle.DASHED) }, modifier = Modifier.weight(1f))
            PanelChoiceChip(Str.dotted, selected = frame.style == FrameStyle.DOTTED, onClick = { viewModel.setFrameStyle(FrameStyle.DOTTED) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun FrameToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(StudioShapes.large)
            .background(scheme.surfaceContainer)
            .clickable(interactionSource = interaction, indication = null, onClick = { onCheckedChange(!checked) })
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun BgSwatch(label: String, selected: Boolean, swatch: Color?, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val container = if (selected) scheme.primary else scheme.surfaceContainerHigh
    Column(
        modifier = Modifier
            .width(104.dp)
            .clip(StudioShapes.large)
            .background(container)
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 28.dp, height = 18.dp)
                .clip(RoundedCornerShape(4.dp))
                .border(1.dp, scheme.outlineVariant, RoundedCornerShape(4.dp)),
        ) {
            if (swatch != null) {
                Box(Modifier.fillMaxSize().background(swatch))
            } else {
                // checkerboard swatch — transparent paper
                Canvas(Modifier.fillMaxSize()) {
                    val cell = 6.dp.toPx()
                    for (r in 0..2) {
                        for (c in 0..4) {
                            if ((r + c) % 2 == 0) {
                                drawRect(Color(0xFFCCCCCC), topLeft = androidx.compose.ui.geometry.Offset(c * cell, r * cell), size = androidx.compose.ui.geometry.Size(cell, cell))
                            }
                        }
                    }
                }
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = contrastingTextColor(container),
        )
    }
}

@Composable
private fun FrameColorDot(label: String, hex: Long?, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val container = if (selected) scheme.primary else scheme.surfaceContainerHigh
    Column(
        modifier = Modifier
            .width(76.dp)
            .clip(StudioShapes.large)
            .background(container)
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .border(1.dp, scheme.outline, CircleShape)
                .then(if (hex != null) Modifier.background(Color(hex)) else Modifier.background(Color.Transparent)),
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = contrastingTextColor(container),
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------- guide

@Composable
fun GuidePanel(state: TabatiUiState, viewModel: TabatiViewModel) {
    val scheme = MaterialTheme.colorScheme
    val selectedCard = state.selectedCard
    var selectedType by remember(selectedCard?.id) {
        mutableStateOf(selectedCard?.type ?: CardType.NATIONAL)
    }
    val activeType = selectedType
    val guide = CardGuides[activeType] ?: CardGuides.getValue(CardType.NATIONAL)

    PanelScaffold(
        title = Str.guide_title,
        state = state,
        viewModel = viewModel,
        // design edge-to-edge: the card-type strip spans the full width with ZERO side
        // padding (the user requirement); the inner cards re-add their own breathing room.
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 12.dp),
    ) {
        val stripScroll = rememberScrollState()
        // Edge-to-edge chip strip: it starts/ends at the window edge (no fake side gutter) and
        // the 1 dp feather masks the viewport edges so names melt into the glass rim instead of
        // being cut. Horizontal drag + mouse-wheel scroll are both supported.
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // Cloudy, transparent soft fade at both physical edges (no color block).
                    .horizontalEdgeFade(feather = 24.dp)
                    .horizontalWheelScroll(stripScroll)
                    .horizontalScroll(stripScroll)
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Dynamic safe breathing room at edges (transparent, no color block).
                Spacer(Modifier.width(16.dp))
                CardType.PRINTABLE.forEach { type ->
                    val isActive = type == activeType
                    val chipInteraction = remember(type) { MutableInteractionSource() }
                    val chipPressed by chipInteraction.collectIsPressedAsState()
                    val chipShape = RoundedCornerShape(if (chipPressed) 10.dp else 999.dp)
                    Text(
                        text = type.shortAr,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isActive) scheme.onPrimary else scheme.onSurface,
                        modifier = Modifier
                            .clip(chipShape)
                            .background(if (isActive) scheme.primary else scheme.surfaceContainerHigh, chipShape)
                            .border(1.dp, if (isActive) scheme.primary else scheme.outlineVariant, chipShape)
                            .pressScale(chipInteraction)
                            .clickable(interactionSource = chipInteraction, indication = null) { selectedType = type }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
                Spacer(Modifier.width(16.dp))
            }
        }

        // official size card — secondaryContainer, apply-to-selected action
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(StudioShapes.large)
                .background(scheme.secondaryContainer)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    Str.official_size,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSecondaryContainer.copy(alpha = 0.75f),
                    modifier = Modifier.weight(1f),
                )
                if (selectedCard != null && selectedCard.type != activeType) {
                    val applyInteraction = remember { MutableInteractionSource() }
                    val applyPressed by applyInteraction.collectIsPressedAsState()
                    val applyShape = RoundedCornerShape(if (applyPressed) 10.dp else 999.dp)
                    Text(
                        text = Str.apply_on_selected,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = scheme.onPrimary,
                        modifier = Modifier
                            .clip(applyShape)
                            .background(scheme.primary, applyShape)
                            .pressScale(applyInteraction)
                            .clickable(interactionSource = applyInteraction, indication = null) {
                                viewModel.applyCardType(selectedCard.id, activeType)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
            Text(
                text = activeType.labelAr,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = scheme.onSecondaryContainer,
            )
            Text(
                text = guide.sizeNoteAr,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = scheme.onSecondaryContainer,
            )
        }

        // use / issuer / tips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(StudioShapes.large)
                .background(scheme.surfaceContainer)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GuideLabelValue("${Str.guide_use}:", guide.useAr)
            GuideLabelValue("${Str.guide_issuer}:", guide.issuerAr)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "${Str.guide_tips}:",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                guide.tipsAr.forEach { tip -> GuideBullet(tip) }
                GuideBullet(Str.dpi_line)
            }
        }

        // print checklist
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(StudioShapes.large)
                .background(scheme.surfaceContainer)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                Str.checklist_title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Black,
                color = Color(0xFF006C47),
            )
            Text(Str.checklist_1, style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
            Text(Str.checklist_2, style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
            Text(Str.checklist_3, style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
        }

        // ---------------- developer card — elegant colored, at the end of the guide
        // Fully responsive (fillMaxWidth, weight, wrapping — no fixed widths); every color
        // comes from MaterialTheme.colorScheme roles so it reads correctly in dark + light.
        val uriHandler = LocalUriHandler.current
        val accentOn = scheme.onPrimaryContainer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 4.dp)
                .clip(StudioShapes.extraExtraLarge)
                .background(scheme.primaryContainer)
                .border(1.dp, scheme.primary.copy(alpha = 0.35f), StudioShapes.extraExtraLarge)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(Res.drawable.developer_karber),
                        contentDescription = Str.developer_name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = Str.developer_title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentOn.copy(alpha = 0.72f),
                    )
                    Text(
                        text = Str.developer_name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = accentOn,
                    )
                    Text(
                        text = Str.developer_role,
                        style = MaterialTheme.typography.bodySmall,
                        color = accentOn.copy(alpha = 0.78f),
                    )
                }
            }
            Button(
                onClick = { try { uriHandler.openUri(DEV_GITHUB_URL) } catch (_: Throwable) {} },
                
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            ) {
                Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(Str.developer_github, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(
                    text = Str.developer_github_short,
                    style = MaterialTheme.typography.labelMedium,
                    color = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.82f),
                    maxLines = 1,
                )
            }
        }
    }
}

private const val DEV_GITHUB_URL = "https://github.com/Nightjar-source"

@Composable
private fun GuideLabelValue(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = com.appprint.studio.ui.theme.glassInkMuted(),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 20.sp,
        )
    }
}

@Composable
private fun GuideBullet(text: String) {
    Row(modifier = Modifier.padding(start = 4.dp)) {
        Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black)
        Spacer8()
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = com.appprint.studio.ui.theme.glassInkMuted(),
            lineHeight = 20.sp,
        )
    }
}

