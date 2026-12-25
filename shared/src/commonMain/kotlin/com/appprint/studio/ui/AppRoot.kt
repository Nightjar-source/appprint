@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.appprint.studio.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import com.appprint.studio.core.model.AppTheme
import com.appprint.studio.ui.components.AppSnackbar
import com.appprint.studio.ui.components.Chrome
import com.appprint.studio.ui.components.LocalLiquidGlass
import com.appprint.studio.ui.components.liquidGlass
import com.appprint.studio.ui.components.ShareSheet
import com.appprint.studio.ui.components.overlayVerticalScrollbar
import com.appprint.studio.ui.components.fogEdges
import com.appprint.studio.ui.components.pressScale
import com.appprint.studio.ui.platform.PlatformBackHandler
import com.appprint.studio.ui.screens.StudioScreen
import com.appprint.studio.ui.strings.Str
import com.appprint.studio.ui.theme.Motion
import com.appprint.studio.ui.theme.StudioShapes
import com.appprint.studio.ui.theme.ghostCapsule
import com.appprint.studio.ui.theme.navIndicatorColors
import com.appprint.studio.ui.theme.pressMorph
import com.appprint.studio.ui.theme.pressMorphSurface
import com.appprint.studio.ui.theme.rememberGlassBodies
import com.appprint.studio.ui.theme.TabatiTheme
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * «طبعتي — استوديو الطباعة الذكي 1:1» root:
 * edge-to-edge screens + floating chrome (Reem Kufi wordmark top bar, nav pill/rail),
 * Navigation-free section switching per the approved HTML design.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(
    viewModel: TabatiViewModel = remember { TabatiViewModel() },
    // AdMob banner slot (Android-only implementation supplied by the launcher activity).
    adBanner: @Composable (Modifier) -> Unit = {},
    // Shows a full-screen interstitial, then runs the action when the ad is closed.
    showInterstitial: ((onClosed: () -> Unit) -> Unit)? = null,
    // Robolectric/RenderShader test hosts cannot build Haze's AGSL runtime effect. Screenshot
    // tests pass false to keep the exact same layout with a plain translucent fallback.
    glassEnabled: Boolean = true,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Persist the full session (settings, cards, placement, zoom) after any change — the
    // debounce keeps DataStore writes cheap while guaranteeing a sudden exit restores it.
    LaunchedEffect(
        state.settings, state.cards, state.activePage, state.section, state.theme,
        state.zoomMode, state.manualZoomPercent, state.selectedCardId, state.forcedPages,
        state.enhanceScope, state.compareBefore,
    ) {
        delay(400)
        viewModel.persistState()
    }
    TabatiTheme(theme = state.theme) {
        // One capture state for the whole studio canvas; the floating chrome samples it.
        val hazeState = rememberHazeState()
        val pickImages = com.appprint.studio.core.platform.rememberImagePickerLauncher(maxItems = 100) { uris ->
            viewModel.importImages(uris)
        }
        val onCamera = com.appprint.studio.core.platform.rememberCameraCaptureLauncher { path ->
            if (path != null) viewModel.importCapture(path) else viewModel.toastCameraUnavailable()
        }
        val replaceRequest = remember { mutableStateOf<Long?>(null) }
        val replaceLauncher = com.appprint.studio.core.platform.rememberImagePickerLauncher(maxItems = 1) { uris ->
            val id = replaceRequest.value
            replaceRequest.value = null
            if (id != null && uris.isNotEmpty()) viewModel.replaceCardImage(id, uris.first())
        }
        val onReplaceImage: (Long) -> Unit = { id ->
            replaceRequest.value = id
            replaceLauncher()
        }
        // Export-completion notifications: ask for POST_NOTIFICATIONS every time an export
        // starts while it is still denied (Android 13+). The system dialog therefore appears
        // on each download, exactly as required; when granted, the notification opens the file.
        val notificationPermissionRequester = com.appprint.studio.core.platform.rememberNotificationPermissionRequester()

        var shareSheetOpen by remember { mutableStateOf(false) }
        var importMenuOpen by remember { mutableStateOf(false) }
        var addMenuAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
        var shareAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
        // Dialog/sheet state lives here so one Back handler can close them in strict order.
        var deletePageIdx by remember { mutableStateOf<Int?>(null) }
        var swapFromId by remember { mutableStateOf<Long?>(null) }
        var clearAllOpen by remember { mutableStateOf(false) }

        // edge-to-edge: status + navigation bar icons always contrast the current surface
        val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
        val barDark = when (state.theme) {
            AppTheme.DARK -> true
            AppTheme.LIGHT -> false
            AppTheme.SYSTEM -> systemDark
        }
        LaunchedEffect(barDark) {
            com.appprint.studio.core.platform.PlatformUi.syncSystemBars(barDark)
        }

        // The platform splash is kept until content is laid out — no artificial wait or blank.

        // one-shot toast → global snackbar, auto-expires; the snackbar itself animates in/out
        // fluidly (`.m3-float-enter` — scale/lift spring) via its `visible` state, like the
        // design's M3 Expressive Island motion.
        val toast = state.toast
        var toastVisible by remember { mutableStateOf(false) }
        var toastMsg by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(toast) {
            if (toast == null) {
                toastVisible = false
                toastMsg = null
                return@LaunchedEffect
            }
            toastMsg = toast.message
            toastVisible = true
            delay(3200)
            viewModel.consumeToast()
        }

        CompositionLocalProvider(LocalLiquidGlass provides (if (glassEnabled) hazeState else null)) {
        Surface(
            color = androidx.compose.ui.graphics.Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // Adaptive backdrop from the active Material 3 scheme.
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            ) {
                // interstitial helper — the action always runs exactly once: after the ad closes
                // (or immediately when no interstitial is wired, e.g. desktop/iOS/tests).
                val withInterstitial: (() -> Unit) -> Unit = { action ->
                    val show = showInterstitial
                    if (show != null) show(action) else action()
                }

                Box(modifier = Modifier.fillMaxSize()) {
                StudioScreen(
                    viewModel = viewModel,
                    onImportMenu = { importMenuOpen = true },
                    onReplaceImage = onReplaceImage,
                    onPickGallery = pickImages,
                    onCaptureCamera = onCamera,
                    deletePageIdx = deletePageIdx,
                    onDeletePageIdxChange = { deletePageIdx = it },
                    swapFromId = swapFromId,
                    onSwapFromIdChange = { swapFromId = it },
                    clearAllOpen = clearAllOpen,
                    onClearAllOpenChange = { clearAllOpen = it },
                    adBanner = adBanner,
                )
                }
                // No status-bar scrim: the system bars are transparent and show the same
                // canvas background; content is offset with insets instead of a color band.
                FloatingTopBar(
                    state = state,
                    onBackToSheet = { viewModel.setSection(StudioSection.SHEET) },
                    onCycleTheme = viewModel::cycleTheme,
                    onShare = { withInterstitial { shareSheetOpen = true } },
                    onShareAnchor = { shareAnchor = it },
                    onExportPdf = {
                        withInterstitial {
                            notificationPermissionRequester()
                            viewModel.downloadPdf()
                        }
                    },
                    onZoomIn = { viewModel.zoomStep(+15f) },
                    onZoomOut = { viewModel.zoomStep(-15f) },
                    onZoomFit = viewModel::zoomFit,
                    onZoomToggle = {
                        if (state.zoomMode == com.appprint.studio.ui.ZoomMode.FIT) {
                            viewModel.setZoomMode(com.appprint.studio.ui.ZoomMode.MANUAL)
                            viewModel.setManualZoom(130f)
                        } else {
                            viewModel.zoomFit()
                        }
                    },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                val showRail = Chrome.railVisible()
                if (!showRail) {
                    FloatingNavPill(
                        current = state.section,
                        onSelect = viewModel::setSection,
                        onAdd = { importMenuOpen = !importMenuOpen },
                        cardsCount = state.cards.size,
                        menuOpen = importMenuOpen,
                        onAddAnchor = { addMenuAnchor = it },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                } else {
                    // The add action is a standalone floating circle, isolated from the rail
                    // capsule on phones, tablets, foldables and split-screen alike.
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(
                                start = Chrome.EdgeInset + cutoutStartPadding(),
                                top = Chrome.topReserve(),
                                bottom = 16.dp,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircleActionButton(
                            // Toggle: the same button morphs `+` ⇄ `−` and closes the menu.
                            onClick = { importMenuOpen = !importMenuOpen },
                            contentDescription = Str.add_images,
                            size = 56.dp,
                            container = MaterialTheme.colorScheme.primary,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            // Standalone FAB over the canvas (not over an app bar): keep fill.
                            solid = true,
                            elevated = true,
                            modifier = Modifier
                                .testTag("nav-add")
                                .onGloballyPositioned { addMenuAnchor = it.boundsInRoot() },
                        ) {
                            MorphAddIcon(
                                expanded = importMenuOpen,
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                        FloatingRail(
                            current = state.section,
                            onSelect = viewModel::setSection,
                            cardsCount = state.cards.size,
                        )
                    }
                }
                // toast at the top, under the floating bar (design: fixed top-16 = 64dp + safe-top)
                if (toastMsg != null && toastVisible) {
                    AppSnackbar(
                        message = toastMsg ?: "",
                        busy = state.processing,
                        visible = toastVisible,
                        onDismiss = viewModel::consumeToast,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            // No fillMaxWidth: the pill wraps its text and shrinks with it.
                            .padding(top = statusTopSafe() + 64.dp),
                    )
                }
            }
        }
        }

        // ---------------------------------------------------- import menu sheet
        if (importMenuOpen) {
            com.appprint.studio.ui.components.ImportMenuSheet(
                onPickFromGallery = pickImages,
                onCapturePhoto = onCamera,
                onAddDemoCards = viewModel::addSamples,
                onDismiss = { importMenuOpen = false },
                hasCards = state.cards.isNotEmpty(),
                anchorInRoot = addMenuAnchor,
            )
        }

        // ---------------------------------------------------- share dialog
        if (shareSheetOpen) {
            com.appprint.studio.ui.components.ShareSheet(
                pageCount = state.pageCount,
                currentPage = state.activePage,
                onDirectPrint = { notificationPermissionRequester(); viewModel.printPdf() },
                onSavePngCurrent = { notificationPermissionRequester(); viewModel.downloadPng(state.activePage) },
                onSaveAllPngs = { notificationPermissionRequester(); viewModel.downloadAllPngs() },
                onSaveHtml = { notificationPermissionRequester(); viewModel.downloadHtml() },
                onSharePdf = viewModel::sharePdf,
                onSharePreview = { notificationPermissionRequester(); viewModel.sharePreview() },
                onDismiss = { shareSheetOpen = false; shareAnchor = null },
                anchorInRoot = shareAnchor,
            )
        }

        // Single, LAST-registered Back handler: it wins over the sheets' own handlers and
        // dismisses strictly topmost-first. Without this, ModalBottomSheet could close
        // visually while our flag stayed true, so the next Back exited the app.
        val anyOverlayOpen = importMenuOpen || shareSheetOpen || deletePageIdx != null ||
            swapFromId != null || clearAllOpen || state.longPressSheetCardId != null ||
            state.section != StudioSection.SHEET || state.selectedCardId != null
        PlatformBackHandler(enabled = anyOverlayOpen) {
            when {
                importMenuOpen -> importMenuOpen = false
                shareSheetOpen -> shareSheetOpen = false
                deletePageIdx != null -> deletePageIdx = null
                swapFromId != null -> swapFromId = null
                clearAllOpen -> clearAllOpen = false
                state.longPressSheetCardId != null -> viewModel.dismissLongPressSheet()
                state.section != StudioSection.SHEET -> viewModel.setSection(StudioSection.SHEET)
                state.selectedCardId != null -> viewModel.selectCard(null)
            }
        }

    }
}

// ---------------------------------------------------------- top bar

@OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.animation.ExperimentalSharedTransitionApi::class,
)
@Composable
private fun FloatingTopBar(
    state: com.appprint.studio.ui.TabatiUiState,
    onBackToSheet: () -> Unit,
    onCycleTheme: () -> Unit,
    onShare: () -> Unit,
    onExportPdf: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomFit: () -> Unit,
    onZoomToggle: () -> Unit,
    /** Live bounds of the share button - its dialog grows from it and returns to it. */
    onShareAnchor: (androidx.compose.ui.geometry.Rect?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // One shared-element host for the whole bar: the Fit/130 % control is the SAME button in
    // both layouts — trailing at rest, inside the zoom cluster while editing. Previously it was
    // destroyed on the right and recreated on the left (two holes, no travel). With a shared
    // element it flies across the bar as one liquid surface, in either direction, RTL included.
    androidx.compose.animation.SharedTransitionLayout(modifier = modifier) {
        TopBarRow(
            state = state,
            onBackToSheet = onBackToSheet,
            onCycleTheme = onCycleTheme,
            onShare = onShare,
            onShareAnchor = onShareAnchor,
            onExportPdf = onExportPdf,
            onZoomIn = onZoomIn,
            onZoomOut = onZoomOut,
            onZoomFit = onZoomFit,
            onZoomToggle = onZoomToggle,
        )
    }
}

@OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.animation.ExperimentalSharedTransitionApi::class,
)
@Composable
private fun androidx.compose.animation.SharedTransitionScope.TopBarRow(
    state: com.appprint.studio.ui.TabatiUiState,
    onBackToSheet: () -> Unit,
    onCycleTheme: () -> Unit,
    onShare: () -> Unit,
    onShareAnchor: (androidx.compose.ui.geometry.Rect?) -> Unit = {},
    onExportPdf: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomFit: () -> Unit,
    onZoomToggle: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isEditing = state.section != StudioSection.SHEET
    val barHeight = Chrome.topBarHeight()
    val actionTouch = remember { MutableInteractionSource() }
    val fitFlight = rememberSharedContentState(key = "topbar-fit-flight")

    Row(
        modifier = Modifier
            .widthIn(max = 1024.dp)
            .padding(start = Chrome.EdgeInset + cutoutStartPadding(), top = statusTopSafe() + Chrome.TopBarGapDp, end = Chrome.EdgeInset)
            .height(barHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // ONE owner for the back-button ⇄ wordmark/zoom swap.
        //
        // Previously the back button animated its own width (`expandHorizontally`) while a
        // second `AnimatedContent` animated the wordmark's width — two independent springs
        // arriving at different moments for the *same* anchored (start) edge. That is exactly
        // the «حرطة» the customer filmed: the back button and the wordmark each slid on their
        // own schedule, so nothing looked glued to the bar.
        //
        // Now the whole leading cluster is a single `AnimatedContent`: one fade, one scale and
        // one water size transform per direction, so «زر الرجوع ⇄ اسم التطبيق» reads as one
        // continuous liquid surface, RTL and LTR alike.
        AnimatedContent(
            targetState = isEditing,
            transitionSpec = {
                (fadeIn(animationSpec = Motion.effects()) +
                    scaleIn(initialScale = 0.92f, animationSpec = Motion.water())) togetherWith
                    (fadeOut(animationSpec = Motion.effects()) +
                        scaleOut(targetScale = 0.92f, animationSpec = Motion.water())) using
                    // clip=false: the swap happens inside the bar, so nothing may be cut while
                    // the ripple/shadow of the buttons crosses the animating bounds.
                    SizeTransform(clip = false) { _, _ -> Motion.waterSize() }
            },
            contentAlignment = Alignment.CenterStart,
            label = "topBarLeading",
        ) { editing ->
            // Scope of this branch, captured so the Fit control can be a *shared element*
            // between the two layouts (trailing ⇄ zoom cluster) instead of vanishing.
            val branchScope: androidx.compose.animation.AnimatedVisibilityScope = this
            Row(
                modifier = Modifier.heightIn(min = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (editing) {
                    CircleActionButton(
                        onClick = onBackToSheet,
                        contentDescription = Str.back_to_sheet,
                        size = 40.dp,
                        container = scheme.secondaryContainer,
                        tint = scheme.onSecondaryContainer,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(19.dp))
                    }
                    Row(
                        // NO parent `.clip(StudioShapes.full)`: a capsule clip on this row shaved
                        // the pressed +/- circle/rounded-square corners into triangular color
                        // blocks. Each CircleActionButton owns its own shape clip.
                        modifier = Modifier.padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CircleActionButton(onClick = onZoomOut, contentDescription = Str.zoom_out, size = 40.dp, container = scheme.surfaceContainerHigh, tint = scheme.onSurface) {
                            Icon(Icons.Filled.ZoomOut, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        CircleActionButton(
                            onClick = onZoomFit,
                            contentDescription = Str.zoom_fit,
                            size = 40.dp,
                            container = if (state.zoomMode == com.appprint.studio.ui.ZoomMode.FIT) scheme.primary else scheme.surfaceContainerHigh,
                            tint = if (state.zoomMode == com.appprint.studio.ui.ZoomMode.FIT) scheme.onPrimary else scheme.onSurface,
                            active = state.zoomMode == com.appprint.studio.ui.ZoomMode.FIT,
                            modifier = Modifier.sharedElement(
                                sharedContentState = fitFlight,
                                animatedVisibilityScope = branchScope,
                            ),
                        ) {
                            Icon(Icons.Filled.FitScreen, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        CircleActionButton(onClick = onZoomIn, contentDescription = Str.zoom_in, size = 40.dp, container = scheme.surfaceContainerHigh, tint = scheme.onSurface) {
                            Icon(Icons.Filled.ZoomIn, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            // The pill must stay a 40dp capsule: the min height lives on the
                            // outer row for layout, but the *glass* body needs it too, or the
                            // wordmark reads as a thin strip of text.
                            .heightIn(min = 40.dp)
                            .liquidGlass(StudioShapes.full, elevation = 18.dp)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        com.appprint.studio.ui.components.TabatiLogoMark(size = 22.dp)
                        Text(
                            text = "طبعتي",
                            fontFamily = com.appprint.studio.ui.theme.rememberReemKufiFamily(),
                            fontWeight = FontWeight.Bold,
                            fontSize = androidx.compose.ui.unit.TextUnit(17f, androidx.compose.ui.unit.TextUnitType.Sp),
                            letterSpacing = androidx.compose.ui.unit.TextUnit(0.4f, androidx.compose.ui.unit.TextUnitType.Sp),
                            color = scheme.onSurface,
                            maxLines = 1,
                        )
                        SurfaceChip(text = "${state.settings.presetKey} (${state.cards.size})")
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // Fit↔130% zoom toggle — fluid M3 Expressive appear/disappear alongside the wordmark.
        // `expand/shrinkHorizontally` animate the *space* the button occupies; with fade+scale
        // alone the reserved width collapsed in a single frame when editing started, which is
        // the small horizontal jump felt while the PDF/share toolbar reshuffled.
        AnimatedVisibility(
            visible = !isEditing,
            enter = fadeIn(Motion.effects()) +
                scaleIn(initialScale = 0.7f, animationSpec = Motion.water()) +
                expandHorizontally(animationSpec = Motion.waterSize()),
            exit = fadeOut(Motion.effects()) +
                scaleOut(targetScale = 0.7f, animationSpec = Motion.water()) +
                shrinkHorizontally(animationSpec = Motion.waterSize()),
        ) {
            CircleActionButton(
                onClick = onZoomToggle,
                contentDescription = if (state.zoomMode == com.appprint.studio.ui.ZoomMode.FIT) Str.zoom_in else Str.zoom_fit,
                size = 40.dp,
                container = scheme.surfaceContainerHigh,
                tint = scheme.onSurface,
                modifier = Modifier.sharedElement(
                    sharedContentState = fitFlight,
                    animatedVisibilityScope = this,
                ),
            ) {
                // The Fit↔130% glyph springs through a small morph instead of a hard swap.
                AnimatedContent(
                    targetState = state.zoomMode == com.appprint.studio.ui.ZoomMode.FIT,
                    transitionSpec = {
                        (fadeIn(Motion.effects()) + scaleIn(initialScale = 0.55f, animationSpec = Motion.water())) togetherWith
                            (fadeOut(Motion.fast()) + scaleOut(targetScale = 0.55f, animationSpec = Motion.fast()))
                    },
                    label = "zoomGlyph",
                ) { isFit ->
                    Icon(
                        if (isFit) Icons.Filled.ZoomIn else Icons.Filled.FitScreen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        // theme cycle — تلقائي / فاتح / داكن (dedicated M3 Expressive «Auto» icon per state)
        val themeIcon = when (state.theme) {
            AppTheme.SYSTEM -> Icons.Filled.Palette
            AppTheme.DARK -> Icons.Filled.LightMode
            AppTheme.LIGHT -> Icons.Filled.DarkMode
        }
        CircleActionButton(
            onClick = onCycleTheme,
            contentDescription = themeDescription(state.theme),
            size = 40.dp,
            container = scheme.surfaceContainerHigh,
            tint = scheme.onSurface,
        ) {
            // M3 Expressive icon morph: the palette/light/dark glyph springs between states.
            AnimatedContent(
                targetState = themeIcon,
                transitionSpec = {
                    (fadeIn(Motion.effects()) + scaleIn(initialScale = 0.5f, animationSpec = Motion.water())) togetherWith
                        (fadeOut(Motion.fast()) + scaleOut(targetScale = 0.5f, animationSpec = Motion.fast()))
                },
                label = "themeIcon",
            ) { icon ->
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        // share — glass circle
        CircleActionButton(
            onClick = onShare,
            contentDescription = Str.share,
            size = 40.dp,
            container = scheme.secondaryContainer,
            tint = scheme.onSecondaryContainer,
            modifier = Modifier.onGloballyPositioned { onShareAnchor(it.boundsInRoot()) },
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        // export PDF — primary action: a solid brand circle so «طباعة» reads as a button again.
        CircleActionButton(
            onClick = onExportPdf,
            contentDescription = Str.export_pdf,
            size = 40.dp,
            container = scheme.primary,
            tint = scheme.onPrimary,
            solid = true,
        ) {
            AnimatedContent(
                targetState = state.processing,
                transitionSpec = {
                    (fadeIn(Motion.effects()) + scaleIn(initialScale = 0.6f, animationSpec = Motion.water())) togetherWith
                        (fadeOut(Motion.effects()) + scaleOut(targetScale = 0.6f, animationSpec = Motion.water()))
                },
                label = "pdfBusy",
            ) { busy ->
                if (busy) {
                    // M3 Expressive morphing loading indicator (official replacement for the
                    // indeterminate spinner) — a shape that morphs while the PDF is built.
                    // `onPrimary`: the button now carries a solid brand fill.
                    androidx.compose.material3.LoadingIndicator(
                        color = scheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun statusTopSafe(): androidx.compose.ui.unit.Dp =
    androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

/**
 * DESIGN glass pill: CSS `color-mix(surface-low 90%, transparent)` + `backdrop-filter: blur(22px)`
 * + white top sheen. Compose has no backdrop-filter, so we approximate with a translucent
 * vertical gradient (bright top → tinted bottom) + hairline border + the design's 2-layer shadow.
 */
private fun themeDescription(theme: AppTheme): String = when (theme) {
    AppTheme.SYSTEM -> "المظهر: ${Str.theme_auto}"
    AppTheme.LIGHT -> "المظهر: ${Str.theme_light}"
    AppTheme.DARK -> "المظهر: ${Str.theme_dark}"
}

@Composable
private fun SurfaceChip(text: String) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .height(22.dp)
            .clip(StudioShapes.full)
            .background(scheme.secondaryContainer)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 10.sp,
            color = scheme.onSecondaryContainer,
            maxLines = 1,
        )
    }
}

/**
 * M3 Expressive title-bar action button — 40/44dp, floating.
 *
 * Delegates to [com.appprint.studio.ui.components.ExpressiveIconButton]: a **real tonal
 * body** (buttons on the bar are never transparent ghosts), the official liquid press morph
 * (circle → rounded square with near-sharp corners) and a clipped ripple so the touch is
 * always visible.
 *
 * `solid` paints the full brand fill plus an outer shadow — used by the standalone FAB and
 * the primary «طباعة/PDF» action. `active` shows the selection fill (e.g. «ملاءمة» FIT).
 */
@Composable
private fun CircleActionButton(
    onClick: () -> Unit,
    contentDescription: String,
    size: androidx.compose.ui.unit.Dp,
    container: androidx.compose.ui.graphics.Color,
    tint: androidx.compose.ui.graphics.Color,
    elevated: Boolean = false,
    solid: Boolean = false,
    /** Toggled selection (e.g. «ملاءمة» FIT): the selection fill, never a ghost. */
    active: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val animatedContainer by animateColorAsState(container, Motion.waterColor(), label = "circleContainer")
    val animatedTint by animateColorAsState(tint, Motion.waterColor(), label = "circleTint")
    val bg = if (solid || active) {
        animatedContainer
    } else {
        animatedContainer.copy(alpha = 0.96f)
    }
    val border = scheme.outlineVariant.copy(
        alpha = when {
            solid -> 0.35f
            active -> 0.70f
            else -> 0.55f
        },
    )
    val elevation = when {
        solid && elevated -> 12.dp
        solid -> 10.dp
        else -> 0.dp
    }
    com.appprint.studio.ui.components.ExpressiveIconButton(
        onClick = onClick,
        contentDescription = contentDescription,
        size = size,
        containerColor = bg,
        contentColor = animatedTint,
        borderColor = border,
        elevation = elevation,
        modifier = modifier,
        content = content,
    )
}

// ---------------------------------------------------------- destinations

private data class Destination(
    val section: StudioSection,
    val label: String,
    val icon: ImageVector,
)

private val DESTINATIONS = listOf(
    Destination(StudioSection.SHEET, Str.section_sheet, Icons.Filled.Layers),
    // Nav caption only — the settings window still titles this section «الورقة والترتيب».
    Destination(StudioSection.PAPER, Str.section_arrange_nav, Icons.Filled.Description),
    Destination(StudioSection.CARDS, Str.section_cards, Icons.Filled.Dashboard),
    Destination(StudioSection.ENHANCE, Str.section_enhance, Icons.Filled.AutoFixHigh),
    Destination(StudioSection.BORDERS, Str.section_borders, Icons.Filled.BorderOuter),
    Destination(StudioSection.GUIDE, Str.section_guide, Icons.Filled.Info),
)


/** Floating pill (compact) — standalone + circle beside the pill, badge on البطاقات. */
@Composable
private fun FloatingNavPill(
    current: StudioSection,
    onSelect: (StudioSection) -> Unit,
    onAdd: () -> Unit,
    cardsCount: Int,
    /** True while the «إضافة بطاقات» dialog is open: the `+` morphs into `−`. */
    menuOpen: Boolean = false,
    onAddAnchor: (androidx.compose.ui.geometry.Rect) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val density = androidx.compose.ui.platform.LocalDensity.current
    val navBottom = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateBottomPadding() + Chrome.EdgeInset

    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val selectedIndex = DESTINATIONS.indexOfFirst { it.section == current }.coerceAtLeast(0)
    // The droplet is painted on the pill's own glass, and the scheme may be wallpaper-derived
    // (AppTheme.SYSTEM → Material You). Solve its fill + ink against the real body so it can
    // never sit at 1.2:1 like M3's raw `secondaryContainer` does. Same helper on the rail.
    val bodies = rememberGlassBodies(scheme.surfaceContainerLow, scheme)
    val nav = remember(bodies, scheme.secondaryContainer) {
        navIndicatorColors(scheme.secondaryContainer, bodies)
    }
    // Root-space measurements: the capsule hugs the real icon row and is placed in the pill's
    // own coordinates, so a wrapped Arabic caption can never shift it off the glyph.
    var containerTop by remember { mutableStateOf(0f) }
    val iconBounds = remember { androidx.compose.runtime.mutableStateMapOf<Int, Rect>() }

    Row(
        modifier = modifier.fillMaxWidth().padding(
            start = Chrome.EdgeInset + cutoutStartPadding(),
            top = 0.dp,
            end = Chrome.EdgeInset,
            bottom = navBottom,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        // standalone + — outside the pill, the one accented control
        val addInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(12.dp, StudioShapes.full, clip = false)
                // Stable circle (no wedge/triangle morph) + liquid press scale, matching M3 expressive.
                .clip(StudioShapes.full)
                .background(scheme.primary, StudioShapes.full)
                .pressScale(addInteraction)
                .clickable(
                    interactionSource = addInteraction,
                    indication = ripple(color = scheme.onPrimary.copy(alpha = 0.28f)),
                    onClick = onAdd,
                )
                .onGloballyPositioned { onAddAnchor(it.boundsInRoot()) }
                .testTag("nav-add")
                .semantics { role = Role.Button; contentDescription = Str.add_images },
            contentAlignment = Alignment.Center,
        ) {
            MorphAddIcon(expanded = menuOpen, tint = scheme.onPrimary)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(Chrome.NavBarDp)
                .widthIn(max = 512.dp)
                .testTag("nav-pill")
                .liquidGlass(StudioShapes.full, elevation = 18.dp),
        ) {
            // Deterministic, direction-explicit cell geometry. `navCellLeftPx` is the ONE
            // source of truth: the icon Row is pinned to the same direction and the droplet is
            // placed with physical `place()` pixels, so the two can never mirror against each
            // other. (The old `offset { IntOffset(maxWidth - (i+1)*cellW) }` overlaid a
            // physical offset on a layout-aligned Box: in Arabic the droplet landed under the
            // mirror-image tab.)
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    // Root-space top of the pill: the indicator's y is measured from the live
                    // icon row and converted into this container's coordinates.
                    .onGloballyPositioned { containerTop = it.boundsInRoot().top },
            ) {
                val count = DESTINATIONS.size
                val wPx = constraints.maxWidth.toFloat()
                val hPx = constraints.maxHeight.toFloat()
                val cellW = navCellWidthPx(count, wPx)
                val gap = with(density) { 3.dp.toPx() }
                // ══ M3 Expressive active indicator ══════════════════════════════════════
                // The indicator IS the whole cell (caliq5: `tabWidth − 4dp`) — it must cover
                // the icon **and** the caption, so there is no 62 dp badge cap left to push the
                // label onto bare glass. The gap keeps neighbouring cells visually separate.
                val indH = (hPx - gap * 2f)
                    .coerceAtLeast(with(density) { 40.dp.toPx() })
                    .coerceAtMost(hPx)
                val indW = (cellW - with(density) { 4.dp.toPx() })
                    .coerceAtLeast(with(density) { 28.dp.toPx() })
                    .coerceAtMost(cellW)
                var dragXPx by remember { mutableStateOf<Float?>(null) }
                val safeCellW = cellW.coerceAtLeast(1f)
                val displayIndex = if (dragXPx != null) {
                    val slot = ((dragXPx!! / safeCellW).toInt()).coerceIn(0, count - 1)
                    if (rtl) count - 1 - slot else slot
                } else {
                    selectedIndex
                }
                val targetX = if (dragXPx != null) {
                    val raw = dragXPx!! - indW / 2f
                    val minX = navCellLeftPx(0, count, wPx, rtl) + (cellW - indW) / 2f
                    val maxX = navCellLeftPx(count - 1, count, wPx, rtl) + (cellW - indW) / 2f
                    raw.coerceIn(minOf(minX, maxX), maxOf(minX, maxX))
                } else {
                    navCellLeftPx(selectedIndex, count, wPx, rtl) + (cellW - indW) / 2f
                }
                // The droplet is now the full cell height, so it is simply centred in the
                // pill: y never changes while dragging (only x travels), exactly like the
                // caliq5 rail/bottom pill.
                val targetY = ((hPx - indH) / 2f).coerceAtLeast(0f)
                val droplet = remember { Animatable(targetX) }
                val dropletY = remember { Animatable(targetY) }
                LaunchedEffect(targetX) {
                    // caliq5 liquid spring: follows finger / settles with same expressive spring.
                    if (dragXPx != null) {
                        droplet.animateTo(targetX, spring(dampingRatio = 0.65f, stiffness = 300f))
                    } else {
                        droplet.animateTo(targetX, Motion.navIndicator())
                    }
                }
                LaunchedEffect(targetY) {
                    if (dragXPx != null) {
                        dropletY.animateTo(targetY, spring(dampingRatio = 0.65f, stiffness = 300f))
                    } else {
                        dropletY.animateTo(targetY, Motion.navIndicator())
                    }
                }
                val dir = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                Layout(
                    content = {
                        // One liquid droplet: a capsule hugging the icon, icon + caption on top.
                        Box(
                            modifier = Modifier
                                .width(with(density) { indW.toDp() })
                                .height(with(density) { indH.toDp() })
                                .testTag("nav-droplet")
                                .graphicsLayer {
                                    // Stretch only: the spring *position* is applied by the
                                    // physical `place()` below. Reading the animation inside a
                                    // graphicsLayer would keep semantics bounds (tests + a11y)
                                    // at the initial cell, so position must stay in layout.
                                    val speed = kotlin.math.abs(droplet.velocity)
                                    val stretch = (speed / 5200f).coerceIn(0f, 0.20f)
                                    scaleX = 1f + stretch
                                    scaleY = 1f - stretch * 0.35f
                                }
                                .clip(StudioShapes.full)
                                .background(nav.fill)
                                .border(1.dp, nav.ink.copy(alpha = 0.18f), StudioShapes.full),
                        )
                        // Direction is pinned, never inherited: the placement below assumes it.
                        CompositionLocalProvider(LocalLayoutDirection provides dir) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(count, wPx, rtl) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            dragXPx = down.position.x.coerceIn(0f, size.width.toFloat())
                                            down.consume()
                                            do {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull() ?: break
                                                val posX = change.position.x.coerceIn(0f, size.width.toFloat())
                                                dragXPx = posX
                                                if (change.pressed) change.consume()
                                            } while (event.changes.any { it.pressed })
                                            val releasedX = dragXPx ?: down.position.x.coerceIn(0f, size.width.toFloat())
                                            // Physical left-to-right slot -> destination index. In RTL the Row
                                            // lays out index 0 at the rightmost, so the visual order is mirrored.
                                            val slot = ((releasedX / safeCellW).toInt()).coerceIn(0, count - 1)
                                            val idx = if (rtl) count - 1 - slot else slot
                                            dragXPx = null
                                            onSelect(DESTINATIONS[idx].section)
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DESTINATIONS.forEachIndexed { index, destination ->
                                    NavPillItem(
                                        destination = destination,
                                        selected = destination.section == current,
                                        badge = if (destination.section == StudioSection.CARDS && cardsCount > 0) cardsCount.toString() else null,
                                        onSelect = { onSelect(destination.section) },
                                        selectedInk = nav.ink,
                                        labelInk = if (destination.section == current) {
                                            com.appprint.studio.ui.theme.accessibleInk(scheme.onSurface, bodies)
                                        } else {
                                            com.appprint.studio.ui.theme.accessibleInk(scheme.onSurfaceVariant, bodies)
                                        },
                                        onIconBounds = { iconBounds[index] = it },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    },
                ) { measurables, c ->
                    val items = measurables[1].measure(Constraints.fixed(c.maxWidth, c.maxHeight))
                    val drop = measurables[0].measure(
                        Constraints.fixed(indW.toInt(), indH.toInt()),
                    )
                    layout(items.width, items.height) {
                        // Physical placement: no alignment, no RTL mirroring, no dp rounding.
                        // `place` only positions the child (no re-measure), so the spring is
                        // cheap while `getUnclippedBoundsInRoot()` still reports the real cell.
                        // **Droplet first, items on top** — Compose draws later children over
                        // earlier ones, and the capsule must sit *behind* the icon, not cover it
                        // (verified against the generated screenshots: an opaque fill drawn last
                        // swallowed the glyph entirely).
                        drop.place(
                            x = droplet.value.roundToInt(),
                            y = dropletY.value.roundToInt(),
                        )
                        items.place(0, 0)
                    }
                }
            }
        }
    }
}

/**
 * M3 Expressive `+` ⇄ `−` morph.
 *
 * A single 180° rotation combined with a cross-fade + scale of the two glyphs reads as one
 * liquid control changing state, not two icons swapping. Driven by the real sheet state so it
 * animates both on press and while the «إضافة بطاقات» dialog is open.
 */
@Composable
private fun MorphAddIcon(expanded: Boolean, tint: androidx.compose.ui.graphics.Color) {
    // ONE glyph morph, not two overlapping icons: the horizontal bar is permanent and the
    // vertical bar collapses (scaleY 1 -> 0) while the whole glyph rotates 180°. Draw-phase
    // graphicsLayer only — no AnimatedContent bounds, no clipping, no shaved «مثلث».
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = Motion.water(),
        label = "addMorphRotation",
    )
    val verticalBar by animateFloatAsState(
        targetValue = if (expanded) 0f else 1f,
        animationSpec = Motion.fast(),
        label = "addMorphVerticalBar",
    )
    Box(
        modifier = Modifier
            .size(24.dp)
            .graphicsLayer { rotationZ = rotation },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.size(24.dp)) {
            val barW = 18.dp.toPx()
            val barH = 2.8.dp.toPx()
            val r = barH / 2f
            val cx = size.width / 2f
            val cy = size.height / 2f
            drawRoundRect(
                color = tint,
                topLeft = androidx.compose.ui.geometry.Offset(cx - barW / 2f, cy - barH / 2f),
                size = androidx.compose.ui.geometry.Size(barW, barH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
            )
            val vh = barH * verticalBar
            if (vh > 0.1f) {
                drawRoundRect(
                    color = tint,
                    topLeft = androidx.compose.ui.geometry.Offset(cx - barH / 2f, cy - vh / 2f),
                    size = androidx.compose.ui.geometry.Size(barH, vh),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(minOf(r, vh / 2f), minOf(r, vh / 2f)),
                )
            }
        }
    }
}

@Composable
private fun NavPillItem(
    destination: Destination,
    selected: Boolean,
    badge: String?,
    onSelect: () -> Unit,
    /** Ink solved against the droplet fill — white on a dark fill, slate on a light one. */
    selectedInk: androidx.compose.ui.graphics.Color,
    /** Ink solved against the glass body — used by the caption and the unselected icon. */
    labelInk: androidx.compose.ui.graphics.Color,
    /** Live bounds of the icon row, so the parent can centre the capsule on it. */
    onIconBounds: (Rect) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    // A 2x system font would push the two-line caption out of the 56 dp pill and clip it
    // mid-glyph. Above 1.25x the icon carries the tab on its own (the accessibility label is
    // untouched), so the visible caption is dropped instead of being cut in half.
    val showLabel = androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.25f
    // Icon: on the droplet fill when selected. Caption: *always* on the glass, never on the
    // fill — the capsule ends at the icon, which is exactly what M3 Expressive specifies.
    val iconColor by animateColorAsState(
        targetValue = if (selected) selectedInk else labelInk,
        animationSpec = Motion.waterColor(),
        label = "pillIconColor",
    )
    val labelColor by animateColorAsState(
        // The droplet now covers the whole cell (caliq5 proportions), so a SELECTED caption
        // sits on the fill and must use the fill-solved ink (≥ 4.5:1 on the droplet);
        // unselected captions sit on the glass and keep the glass-solved ink.
        targetValue = if (selected) selectedInk else labelInk,
        animationSpec = Motion.waterColor(),
        label = "pillLabelColor",
    )
    val iconScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (selected) 1.10f else 1f,
        animationSpec = Motion.water(),
        label = "pillIconScale",
    )
    Column(
        modifier = modifier
            // Fill the whole 56 dp pill cell: a wrap-content Column left a 41 dp tall tap
            // target, i.e. 7 dp below the Material 3 minimum and a dead strip above and below
            // the icon. The caption is centred, so the visual result is unchanged.
            .fillMaxHeight()
            // Selection/tap is handled by the parent bar pointerInput (caliq5-style liquid
            // drag + tap). Keep semantics so TalkBack announces the tab state and can activate it.
            // `mergeDescendants = true` restores what `.selectable(...)` gave us before the
            // drag rework: the caption Text and the icon's contentDescription merge INTO this
            // node, so the tab reads «الدليل، محدد» — without it the node only carries
            // role/selected/onClick and tests (and TalkBack) see NO label at all.
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
                onClick(label = destination.label, action = { onSelect(); true })
            }
            .testTag("nav-item-${destination.section.name}")
            .padding(vertical = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (showLabel) {
            Arrangement.spacedBy(1.dp, Alignment.CenterVertically)
        } else {
            Arrangement.Center
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .onGloballyPositioned { onIconBounds(it.boundsInRoot()) },
            contentAlignment = Alignment.Center,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    destination.icon,
                    contentDescription = destination.label,
                    tint = iconColor,
                    modifier = Modifier
                        .size(17.dp)
                        .graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                )
                if (badge != null) {
                    // Keep the count inside the nav container (anchored to icon, not rail edge).
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 10.dp, y = (-6).dp)
                            .defaultMinSize(minWidth = 18.dp, minHeight = 16.dp)
                            .clip(StudioShapes.full)
                            .background(scheme.tertiary)
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onTertiary,
                            fontSize = 8.5.sp,
                            lineHeight = 9.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (showLabel) {
            Text(
                text = destination.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    // M3 active indicator emphasises icon + label; selected caption goes heavier
                    // than the unselected ones instead of relying on colour alone.
                    fontWeight = if (selected) FontWeight.Black else FontWeight.ExtraBold,
                    // 11 sp, not 10: Cairo's Arabic descenders (ـج/ر/و/ي) were the part being
                    // cut at the pill's bottom edge.
                    lineHeight = 11.sp,
                ),
                color = labelColor,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// ---------------------------------------------------------- side rail

@Composable
private fun FloatingRail(
    current: StudioSection,
    onSelect: (StudioSection) -> Unit,
    cardsCount: Int,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val density = androidx.compose.ui.platform.LocalDensity.current
    val windowInfo = androidx.compose.ui.platform.LocalWindowInfo.current
    val screenH = with(density) { windowInfo.containerSize.height.toDp() }
    // M3 adaptive rail: content-sized on normal windows, but never taller than
    // 75% of the available screen on very tall displays — no empty rail column.
    val maxRailH = (screenH * 0.75f).coerceAtLeast(240.dp)
    val railW = Chrome.adaptiveRailWidth()

    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    var containerRect by remember { mutableStateOf(Rect.Zero) }
    val selectedIndex = DESTINATIONS.indexOfFirst { it.section == current }.coerceAtLeast(0)
    // Same solved indicator as the phone pill — one definition, identical rendering on
    // compact / medium / expanded / foldable.
    val bodies = rememberGlassBodies(scheme.surfaceContainerLow, scheme)
    val nav = remember(bodies, scheme.secondaryContainer) {
        navIndicatorColors(scheme.secondaryContainer, bodies)
    }
    val cell = bounds[selectedIndex]
    // ══ Same M3 Expressive indicator as the phone pill ═════════════════════════════════
    // caliq5 proportions: the droplet spans the whole rail cell (see indW/indH below) so it
    // reads as the reference pill, and the selected caption sits on the fill (ink solved).
    val railCellW = if (cell != null) cell.width.toFloat() else with(density) { 88.dp.toPx() }
    val railCellH = if (cell != null) cell.height.toFloat() else with(density) { 72.dp.toPx() }
    val gapDp = 4.dp
    // caliq5 proportions: the droplet spans the WHOLE rail cell (tabWidth − 4dp), so it covers
    // the icon **and** the caption — not a small icon badge capped at 56dp.
    val indW = with(density) { (railCellW - 4.dp.toPx()).toDp() }
        .coerceIn(44.dp, (railW - 4.dp).coerceAtLeast(44.dp))
    val indH = with(density) { (railCellH - gapDp.toPx() * 2f).toDp() }
        .coerceIn(44.dp, 64.dp)
    val indHPx = with(density) { indH.toPx() }
    // Root coordinates stay glued to the selected cell even when the rail scrolls; no
    // double scroll subtraction, no RTL mirroring, no index math.
    val selectedY = if (cell != null) cell.top - containerRect.top + with(density) { gapDp.toPx() } else 0f
    // Vertical drag-follow (caliq5-style): while dragging the droplet tracks the finger in
    // container-local coordinates; on release we select the destination under the finger.
    var dragY by remember { mutableStateOf<Float?>(null) }
    val targetY = if (dragY != null) {
        (dragY!! - indHPx / 2f).coerceIn(0f, (containerRect.height - indHPx).coerceAtLeast(0f))
    } else {
        selectedY
    }
    val droplet = remember { Animatable(0f) }
    var placed by remember { mutableStateOf(false) }
    LaunchedEffect(selectedIndex, targetY, bounds.size, containerRect, dragY != null) {
        if (bounds.isEmpty() && dragY == null) return@LaunchedEffect
        if (!placed) {
            droplet.snapTo(targetY)
            placed = true
        } else if (dragY != null) {
            // caliq5 liquid follow
            droplet.animateTo(targetY, spring(dampingRatio = 0.65f, stiffness = 300f))
        } else {
            droplet.animateTo(targetY, Motion.navIndicator())
        }
    }
    val railScroll = rememberScrollState()

    Box(
        modifier = modifier
            .widthIn(min = railW, max = railW)
            .heightIn(max = maxRailH), // wrap content; cap only on tall screens
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { containerRect = it.boundsInRoot() }
                .liquidGlass(
                    // Oval (capsule) body — the side rail now reads as the same «بيضاوي»
                    // language as the bottom pill instead of a 28dp rounded rectangle.
                    StudioShapes.full,
                    elevation = 18.dp,
                )
                // Drag-follow like caliq5 rail: track finger in container-local Y and select on release.
                .pointerInput(DESTINATIONS.size, bounds.size) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        dragY = down.position.y.coerceIn(0f, size.height.toFloat())
                        // Do not consume down so child clickables still work for taps.
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            val posY = change.position.y.coerceIn(0f, size.height.toFloat())
                            dragY = posY
                            if (change.pressed) change.consume()
                        } while (event.changes.any { it.pressed })
                        val releasedY = dragY ?: down.position.y.coerceIn(0f, size.height.toFloat())
                        // Map release point (container-local) to destination via measured bounds.
                        val releaseRootY = containerRect.top + releasedY
                        val idx = bounds.entries
                            .minByOrNull { (_, r) -> kotlin.math.abs(r.center.y - releaseRootY) }
                            ?.key
                            ?: ((releasedY / (size.height.toFloat() / DESTINATIONS.size.coerceAtLeast(1))).toInt())
                                .coerceIn(0, DESTINATIONS.lastIndex)
                        dragY = null
                        onSelect(DESTINATIONS[idx.coerceIn(0, DESTINATIONS.lastIndex)].section)
                    }
                },
        ) {
            Box {
                // One spring-driven droplet filling the whole rail cell, with a liquid stretch.
                Box(
                    modifier = Modifier
                        .width(indW)
                        .height(indH)
                        .graphicsLayer {
                            // Already root-relative; never subtract scroll twice.
                            translationY = droplet.value
                            val speed = kotlin.math.abs(droplet.velocity)
                            val stretch = (speed / 5200f).coerceIn(0f, 0.20f)
                            scaleY = 1f + stretch
                            scaleX = 1f - stretch * 0.35f
                        }
                        .clip(StudioShapes.navigationIndicator)
                        .background(nav.fill)
                        .border(1.dp, nav.ink.copy(alpha = 0.18f), StudioShapes.navigationIndicator)
                        .align(Alignment.TopCenter),
                )
                Column(
                    modifier = Modifier
                        .verticalScroll(railScroll)
                        .overlayVerticalScrollbar(railScroll)
                        .fogEdges(
                            state = railScroll,
                            color = scheme.surfaceContainerLow.copy(alpha = 0.06f),
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    DESTINATIONS.forEachIndexed { index, destination ->
                        RailItem(
                            destination = destination,
                            selected = destination.section == current,
                            badge = if (destination.section == StudioSection.CARDS && cardsCount > 0) cardsCount.toString() else null,
                            onSelect = { onSelect(destination.section) },
                            selectedInk = nav.ink,
                            labelInk = if (destination.section == current) {
                                com.appprint.studio.ui.theme.accessibleInk(scheme.onSurface, bodies)
                            } else {
                                com.appprint.studio.ui.theme.accessibleInk(scheme.onSurfaceVariant, bodies)
                            },
                            modifier = Modifier.onGloballyPositioned { bounds[index] = it.boundsInRoot() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun cutoutStartPadding(): androidx.compose.ui.unit.Dp =
    androidx.compose.foundation.layout.WindowInsets.displayCutout.asPaddingValues()
        .calculateStartPadding(LocalLayoutDirection.current)

@Composable
private fun RailItem(
    destination: Destination,
    selected: Boolean,
    badge: String?,
    onSelect: () -> Unit,
    selectedInk: androidx.compose.ui.graphics.Color,
    labelInk: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val iconColor by animateColorAsState(
        targetValue = if (selected) selectedInk else labelInk,
        animationSpec = Motion.waterColor(),
        label = "railIconColor",
    )
    val labelColor by animateColorAsState(
        // Full-cell droplet (caliq5 proportions): the selected caption sits on the fill and
        // must use the fill-solved ink; unselected captions stay on the glass.
        targetValue = if (selected) selectedInk else labelInk,
        animationSpec = Motion.waterColor(),
        label = "railLabelColor",
    )
    val iconScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (selected) 1.10f else 1f,
        animationSpec = Motion.water(),
        label = "railIconScale",
    )
    Column(
        modifier = modifier
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onSelect)
            // Same tab semantics as the bottom pill: state is announced, not just the role.
            .semantics { role = Role.Tab; this.selected = selected }
            .height(72.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    destination.icon,
                    contentDescription = destination.label,
                    tint = iconColor,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                )
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 10.dp, y = (-6).dp)
                            .defaultMinSize(minWidth = 18.dp, minHeight = 16.dp)
                            .clip(StudioShapes.full)
                            .background(scheme.tertiary)
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            badge,
                            color = scheme.onTertiary,
                            fontSize = 8.5.sp,
                            lineHeight = 9.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        Text(
            text = destination.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
            color = labelColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
