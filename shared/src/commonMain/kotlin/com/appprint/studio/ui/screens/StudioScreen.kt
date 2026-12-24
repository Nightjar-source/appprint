@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.appprint.studio.ui.screens

import com.appprint.studio.core.text.fmt

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.appprint.studio.ui.StudioSection
import com.appprint.studio.ui.TabatiViewModel
import com.appprint.studio.ui.components.Chrome
import com.appprint.studio.ui.components.overlayVerticalScrollbar
import com.appprint.studio.ui.components.pressScale
import com.appprint.studio.ui.platform.PlatformBackHandler
import com.appprint.studio.ui.strings.Str
import com.appprint.studio.ui.theme.Motion
import com.appprint.studio.ui.theme.StudioShapes

/**
 * The Studio — the canvas fills the screen; sections open as a side panel on
 * medium+ or a bottom drawer on compact, exactly like the design.
 */
@Composable
fun StudioScreen(
    viewModel: TabatiViewModel,
    onImportMenu: () -> Unit,
    onReplaceImage: (Long) -> Unit,
    onPickGallery: () -> Unit = onImportMenu,
    onCaptureCamera: () -> Unit = onImportMenu,
    // Dialog/sheet state is owned by AppRoot so a single Back handler can dismiss in order.
    deletePageIdx: Int?,
    onDeletePageIdxChange: (Int?) -> Unit,
    swapFromId: Long?,
    onSwapFromIdChange: (Long?) -> Unit,
    clearAllOpen: Boolean,
    onClearAllOpenChange: (Boolean) -> Unit,
    // AdMob banner slot — rendered above the canvas but below every dialog/sheet.
    adBanner: @Composable (Modifier) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val showRail = Chrome.railVisible()
    val isExpanded = Chrome.isExpanded()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var dialogAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var longPressAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        val floatingPanelWidth = if (isExpanded) 410.dp else 370.dp
        val panelOpen = showRail && state.section != StudioSection.SHEET
        // While the window floats, the sheet slides to the opposite side and shrinks just
        // enough to stay fully visible — a live preview beside the settings, not behind them.
        val previewInset by animateDpAsState(
            targetValue = if (panelOpen) floatingPanelWidth else 0.dp,
            animationSpec = Motion.waterDp(),
            label = "settingsPreviewInset",
        )
        // True edge-to-edge: the paper canvas fills the entire screen (no reserved band).
        // The floating bars are 100% transparent glass with no color blocks, so the sheet
        // legitimately extends to every screen edge underneath them — exactly like the HTML.
        // True edge-to-edge: the adaptive canvas fills the whole screen. On medium+ and
        // foldables the editing panel FLOATS above it instead of shrinking the workspace.
        SheetCanvas(
            state = state,
            viewModel = viewModel,
            modifier = Modifier.fillMaxSize(),
            previewInset = previewInset,
            onPickGallery = onPickGallery,
            onCaptureCamera = onCaptureCamera,
            onAddDemoCards = viewModel::addSamples,
            onLongPressAnchor = { longPressAnchor = it },
        )
        if (state.cards.isNotEmpty()) {
            // Floating page strip — clears the rail on the start side, remaining fully
            // transparent itself. It must stay FULL WIDTH when a settings window opens:
            // the window is docked BELOW this strip (PanelScaffold caps its top at
            // `topReserve + 12 + 36 + 8`), so shrinking the strip by the panel width only
            // removed usable width and clipped its pills — on medium screens the content
            // no longer fit, `clipToBounds` cut the last pill mid-way and the leftover
            // fragment («البدء من جديد» / «ترتيب ذكي») read as a solid color block over
            // the toolbar. No inset, no clipping.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .clipToBounds()
                    .padding(top = Chrome.topReserve() + 12.dp),
            ) {
                SheetPageBar(
                    state = state,
                    onSelectPage = viewModel::currentPage,
                    onAddSheet = viewModel::addSheet,
                    onRequestDelete = { page, anchor -> dialogAnchor = anchor; onDeletePageIdxChange(page) },
                    onArrange = viewModel::arrangeSmart,
                    onOpenArrange = { viewModel.setSection(com.appprint.studio.ui.StudioSection.PAPER) },
                    onResetAll = { anchor -> dialogAnchor = anchor; onClearAllOpenChange(true) },
                )
            }
        }

        // ----------------------------------------- floating side panel (medium+ / foldable)
        AnimatedVisibility(
            visible = panelOpen,
            // Official M3 Expressive tokens: spatial springs for slide/scale,
            // effects springs for fade — centered on the system motion scheme.
            // The settings window now truly emerges from the screen edge, like a sheet of
            // water: full-width travel on a light spring, no expensive scale of a big surface.
            enter =
                // No fadeIn: the glass body must be at full opacity from the first frame, so a
                // settings window can never be seen «without a background». Slide + soft scale
                // alone read as a sheet of water arriving from the screen edge.
                slideInHorizontally(animationSpec = Motion.waterOffset(), initialOffsetX = { if (rtl) -(it + 24) else it + 24 }) +
                    scaleIn(initialScale = 0.95f, animationSpec = Motion.water()),
            exit = slideOutHorizontally(animationSpec = Motion.waterOffset(), targetOffsetX = { if (rtl) -(it + 24) else it + 24 }) +
                scaleOut(targetScale = 0.95f, animationSpec = Motion.water()),
            modifier = Modifier
                // Docked at the bottom edge of large screens like an M3 Expressive
                // floating panel, sized by its content instead of filling the height.
                .align(Alignment.BottomEnd)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 16.dp,
                ),
        ) {
            Box(
                // No nested animateContentSize here: the section AnimatedContent's SizeTransform
                // is the single owner of height changes (two springs fought and looked jerky).
                modifier = Modifier.width(floatingPanelWidth),
            ) {
                SectionHost(
                    state = state,
                    viewModel = viewModel,
                    onReplaceImage = onReplaceImage,
                    onClearAllRequest = { onClearAllOpenChange(true) },
                    onRequestSwap = { id -> onSwapFromIdChange(id) },
                )
            }
        }

        // --------------------------------------- bottom drawer (compact)
        AnimatedVisibility(
            visible = !showRail && state.section != StudioSection.SHEET,
            // Phones: the drawer rises from the bottom edge with the same liquid spring.
            // No fade — the frosted body stays opaque the whole way (never «background-less»).
            enter = slideInVertically(animationSpec = Motion.waterOffset(), initialOffsetY = { it }) +
                scaleIn(initialScale = 0.94f, animationSpec = Motion.water()),
            exit = slideOutVertically(animationSpec = Motion.waterOffset(), targetOffsetY = { it }) +
                scaleOut(targetScale = 0.94f, animationSpec = Motion.water()),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            SurfaceDrawer(
                state = state,
                viewModel = viewModel,
                onReplaceImage = onReplaceImage,
                onClearAllRequest = { onClearAllOpenChange(true) },
                onRequestSwap = { id -> onSwapFromIdChange(id) },
            )
        }

        // --------------------------------------- AdMob banner (canvas view only)
        // Below the nav pill on compact phones, at the bottom on large screens.
        // Every dialog/sheet below is composed AFTER this, so their scrims always cover
        // the banner — it can never sit on top of a window.
        if (state.section == StudioSection.SHEET) {
            adBanner(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (showRail) 16.dp else Chrome.bottomReserve()),
            )
        }

        // --------------------------------------- long-press quick sheet
        val longPressedId = state.longPressSheetCardId
        if (longPressedId != null) {
            key(longPressedId) {
                com.appprint.studio.ui.components.QuickActionsSheet(
                    state = state,
                    viewModel = viewModel,
                    onReplaceImage = onReplaceImage,
                    onRequestSwap = { dialogAnchor = longPressAnchor; onSwapFromIdChange(longPressedId) },
                    onDismiss = { longPressAnchor = null; viewModel.dismissLongPressSheet() },
                    anchorInRoot = longPressAnchor,
                )
            }
        }

        // ------------------------------------------ swap picker sheet
        val swapId = swapFromId
        if (swapId != null) {
            SwapPickerSheet(
                fromId = swapId,
                state = state,
                anchorInRoot = dialogAnchor,
                onSwap = { targetId ->
                    viewModel.swapCardsPositions(swapId, targetId)
                    dialogAnchor = null
                    onSwapFromIdChange(null)
                },
                onDismiss = { dialogAnchor = null; onSwapFromIdChange(null) },
            )
        }

        // ------------------------------------------ delete page dialog
        deletePageIdx?.let { idx ->
            val count = state.cards.count { it.page == idx }
            com.appprint.studio.ui.components.HtmlDialog(maxWidth = 384.dp, onDismiss = { dialogAnchor = null; onDeletePageIdxChange(null) }, anchorInRoot = dialogAnchor) { dismiss ->
                com.appprint.studio.ui.components.HtmlDialogHeader(Str.delete_page_title.fmt(idx + 1), dismiss)
                Text(
                    text = Str.delete_page_body.fmt(count),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp,
                )
                HtmlDialogButton(
                    container = MaterialTheme.colorScheme.primary,
                    content = MaterialTheme.colorScheme.onPrimary,
                    label = Str.delete_page_keep,
                    onClick = { viewModel.deletePageKeepCards(idx); dialogAnchor = null; onDeletePageIdxChange(null) },
                )
                HtmlDialogButton(
                    container = MaterialTheme.colorScheme.tertiary,
                    content = MaterialTheme.colorScheme.onTertiary,
                    label = Str.delete_page_cards,
                    onClick = { viewModel.deletePageWithCards(idx); dialogAnchor = null; onDeletePageIdxChange(null) },
                )
            }
        }

        // ------------------------------------------ clear all dialog
        if (clearAllOpen) {
            com.appprint.studio.ui.components.HtmlDialog(maxWidth = 320.dp, onDismiss = { dialogAnchor = null; onClearAllOpenChange(false) }, anchorInRoot = dialogAnchor) { dismiss ->
                com.appprint.studio.ui.components.HtmlDialogHeader(Str.clear_all_title, dismiss)
                Text(
                    text = Str.clear_all_body,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HtmlDialogButton(
                        container = MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = MaterialTheme.colorScheme.onSurface,
                        label = Str.clear_all_cancel,
                        onClick = { dialogAnchor = null; onClearAllOpenChange(false) },
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.ExtraBold,
                    )
                    HtmlDialogButton(
                        container = MaterialTheme.colorScheme.tertiary,
                        content = MaterialTheme.colorScheme.onTertiary,
                        label = Str.clear_all_confirm,
                        onClick = { viewModel.clearAll(); dialogAnchor = null; onClearAllOpenChange(false) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Section dispatcher shared by the side panel and the compact bottom drawer. */
@Composable
private fun SectionHost(
    state: com.appprint.studio.ui.TabatiUiState,
    viewModel: TabatiViewModel,
    onReplaceImage: (Long) -> Unit,
    onClearAllRequest: () -> Unit,
    onRequestSwap: (Long) -> Unit,
) {
    // One STABLE frosted frame for every settings section. It is now a real 3-layer surface
    // (`PanelGlassSurface`): blur layer → tonal body layer → content. The body is a sibling
    // painted AFTER the blur, so no Haze/Skia backend can draw the captured canvas over the
    // settings window (the reported «تختفي الخلفية الإعدادات» on the Guide page / PWA).
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var dialogAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var longPressAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    CompositionLocalProvider(LocalPanelFrame provides false) {
        com.appprint.studio.ui.components.PanelGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = com.appprint.studio.ui.theme.StudioShapes.extraExtraLarge,
            rimRadius = 48.dp,
        ) {
            AnimatedContent(
                targetState = state.section,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    // LTR: forward enters from the right; Arabic mirrors it (physical direction).
                    //
                    // No overlap (no text stacking) AND no empty-panel gap:
                    //  * ExitTransition.None — outgoing panel removed IMMEDIATELY (never two panels drawn).
                    //  * SizeTransform uses a water spring — container height grows/shrinks fluidly.
                    //  * Incoming panel enters at 72 % alpha (never from 0): the old fade-from-zero
                    //    left the glass frame completely empty for a few frames on section switches,
                    //    which read as «الخلفية تختفي بعد ظهورها».
                    val sign = if (forward != rtl) 1 else -1
                    (fadeIn(initialAlpha = 0.72f, animationSpec = Motion.effects()) +
                        slideInHorizontally(animationSpec = Motion.waterOffset()) { sign * it / 4 } +
                        scaleIn(initialScale = 0.96f, animationSpec = Motion.water())) togetherWith
                        ExitTransition.None using
                        SizeTransform(clip = true) { _, _ -> Motion.waterSize() }
                },
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopStart,
                label = "settingsSection",
            ) { section ->
                SectionPanel(
                    section = section,
                    state = state,
                    viewModel = viewModel,
                    onReplaceImage = onReplaceImage,
                    onClearAllRequest = onClearAllRequest,
                    onRequestSwap = onRequestSwap,
                )
            }
        }
    }
}

@Composable
private fun SectionPanel(
    section: StudioSection,
    state: com.appprint.studio.ui.TabatiUiState,
    viewModel: TabatiViewModel,
    onReplaceImage: (Long) -> Unit,
    onClearAllRequest: () -> Unit,
    onRequestSwap: (Long) -> Unit,
) {
    var cardsTypeExpanded by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(true) }
    when (section) {
        StudioSection.PAPER -> PaperPanel(state = state, viewModel = viewModel)
        StudioSection.CARDS -> CardsPanel(
            state = state,
            viewModel = viewModel,
            onReplaceImage = onReplaceImage,
            onClearAllRequest = onClearAllRequest,
            onRequestSwap = onRequestSwap,
            typeExpanded = cardsTypeExpanded,
            onTypeExpandedChange = { cardsTypeExpanded = it },
        )
        StudioSection.ENHANCE -> EnhancePanel(state = state, viewModel = viewModel)
        StudioSection.BORDERS -> BordersPanel(state = state, viewModel = viewModel)
        StudioSection.GUIDE -> GuidePanel(state = state, viewModel = viewModel)
        StudioSection.SHEET -> Unit
    }
}

/** Compact bottom drawer hosting the same panels. */
@Composable
private fun SurfaceDrawer(
    state: com.appprint.studio.ui.TabatiUiState,
    viewModel: TabatiViewModel,
    onReplaceImage: (Long) -> Unit,
    onClearAllRequest: () -> Unit,
    onRequestSwap: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    // On a phone the panel is a FLOATING card too: rounded on every side, with a visible
    // gap above and below it so the canvas shows through — never a slab with a hard line.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = Chrome.EdgeInset,
                end = Chrome.EdgeInset,
                bottom = Chrome.bottomReserve(),
            ),
    ) {
        SectionHost(
            state = state,
            viewModel = viewModel,
            onReplaceImage = onReplaceImage,
            onClearAllRequest = onClearAllRequest,
            onRequestSwap = onRequestSwap,
        )
    }
}

/** Floating page tabs + quick actions — individual translucent pills, exactly the design (no outer container). */
@Composable
private fun SheetPageBar(
    state: com.appprint.studio.ui.TabatiUiState,
    onSelectPage: (Int) -> Unit,
    onAddSheet: () -> Unit,
    onRequestDelete: (Int, androidx.compose.ui.geometry.Rect?) -> Unit,
    onArrange: () -> Unit,
    onOpenArrange: () -> Unit,
    onResetAll: (androidx.compose.ui.geometry.Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    LazyRow(
        modifier = modifier
            .fillMaxWidth(),
        // Start inset clears the floating side rail on large screens, but it is pure
        // transparent scroll space — no color block. Content still scrolls edge-to-edge.
        contentPadding = PaddingValues(
            start = if (Chrome.railVisible()) Chrome.adaptiveRailWidth() + Chrome.EdgeInset * 2 + 12.dp else 12.dp,
            end = 12.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // M3 Expressive page tabs — real FilterChips, selected state from the color scheme.
        items((0 until state.pageCount).toList(), key = { it }) { page ->
            val selected = state.activePage == page
            val cardsOnPage = state.cards.count { it.page == page }
            FilterChip(
                selected = selected,
                onClick = { onSelectPage(page) },
                label = {
                    Text(
                        text = "ورقة ${page + 1} (${cardsOnPage})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Filled.Description,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                },
                trailingIcon = if (state.pageCount > 1) {
                    {
                        // M3 Expressive close affordance: liquid circle → rounded square with
                        // a real ripple (never the hard wedge `IconButtonDefaults.shapes()` made).
                        var deleteAnchor by remember(page) { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
                        com.appprint.studio.ui.components.ExpressiveIconButton(
                            onClick = { onRequestDelete(page, deleteAnchor) },
                            contentDescription = "حذف الورقة",
                            size = 28.dp,
                            pressedRadius = 7.dp,
                            containerColor = scheme.errorContainer,
                            contentColor = scheme.onErrorContainer,
                            modifier = Modifier.onGloballyPositioned { deleteAnchor = it.boundsInRoot() },
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                } else null,
                shape = StudioShapes.button,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = scheme.surfaceContainerHigh,
                    labelColor = scheme.onSurface,
                    iconColor = scheme.onSurface,
                    selectedContainerColor = scheme.primary,
                    selectedLabelColor = scheme.onPrimary,
                    selectedLeadingIconColor = scheme.onPrimary,
                ),
                modifier = Modifier.heightIn(min = 36.dp),
            )
        }

        // M3 Expressive add-sheet button — liquid circle → rounded square on press, real ripple.
        item(key = "add-sheet") {
            com.appprint.studio.ui.components.ExpressiveIconButton(
                onClick = onAddSheet,
                contentDescription = Str.add_sheet,
                size = 40.dp,
                containerColor = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
                borderColor = scheme.outlineVariant.copy(alpha = 0.45f),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }

        // M3 filled-tonal button — smart arrange.
        item(key = "arrange") {
            FilledTonalButton(
                onClick = onArrange,
                
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.heightIn(min = 36.dp),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(5.dp))
                Text("ترتيب ذكي", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }

        // M3 filled-tonal button (tertiary) — reset the workspace.
        item(key = "reset-all") {
            var resetAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            FilledTonalButton(
                onClick = { onResetAll(resetAnchor) },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = scheme.tertiaryContainer,
                    contentColor = scheme.onTertiaryContainer,
                ),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .onGloballyPositioned { resetAnchor = it.boundsInRoot() },
            ) {
                Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(5.dp))
                Text("البدء من جديد", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
    }
}

/** Swap picker dialog — every OTHER card, name + page + size, tap to exchange placements. */
@Composable
private fun SwapPickerSheet(
    fromId: Long,
    state: com.appprint.studio.ui.TabatiUiState,
    anchorInRoot: androidx.compose.ui.geometry.Rect? = null,
    onSwap: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    com.appprint.studio.ui.components.HtmlDialog(maxWidth = 384.dp, onDismiss = onDismiss, anchorInRoot = anchorInRoot) { dismiss ->
        com.appprint.studio.ui.components.HtmlDialogHeader(Str.swap_with, dismiss)
        val swapScroll = rememberScrollState()
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .heightIn(max = 240.dp)
                .verticalScroll(swapScroll)
                .overlayVerticalScrollbar(swapScroll),
        ) {
            state.cards.filter { it.id != fromId }.forEach { card ->
                val swapInteraction = remember(card.id) { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale(swapInteraction)
                        .clip(StudioShapes.large)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable(interactionSource = swapInteraction, indication = null) { onSwap(card.id) }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = card.name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    Text(
                        text = "ورقة ${card.page + 1} • ${formatDim(card.widthMm)}×${formatDim(card.heightMm)}",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Full-width rounded-full dialog button in the design's colors. */
@Composable
private fun HtmlDialogButton(
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.Black,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressScale(interaction)
            .fillMaxWidth()
            .clip(StudioShapes.button)
            .background(container)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = fontWeight,
            color = content,
            maxLines = 1,
        )
    }
}

private fun formatDim(v: Float): String =
    "%.1f".fmt(v).trimEnd('0').trimEnd('.')


