package com.appprint.studio.ui

import com.appprint.studio.core.text.fmt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appprint.studio.core.arrange.SheetArranger
import com.appprint.studio.core.export.PrintGeometry
import com.appprint.studio.core.coroutines.AppDispatchers
import com.appprint.studio.core.model.AppTheme
import com.appprint.studio.core.model.ArrangeMode
import com.appprint.studio.core.model.CardItem
import com.appprint.studio.core.model.CardType
import com.appprint.studio.core.model.CropRect
import com.appprint.studio.core.model.normalized
import com.appprint.studio.core.model.EnhanceSettings
import com.appprint.studio.core.model.FrameStyle
import com.appprint.studio.core.model.Orientation
import com.appprint.studio.core.model.PaperPreset
import com.appprint.studio.core.model.SheetBackground
import com.appprint.studio.core.model.SheetFrame
import com.appprint.studio.core.model.SheetSettings
import com.appprint.studio.core.model.UiSnapshot
import com.appprint.studio.core.platform.PlatformActions
import kotlinx.serialization.json.Json
import com.appprint.studio.ui.strings.Str
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One-shot message routed to the snackbar. */
data class TabatiToast(val message: String)

/** Editor sections — mirror the design's `activeSection`. */
enum class StudioSection {
    SHEET, PAPER, CARDS, ENHANCE, BORDERS, GUIDE;

    val isEditingTab: Boolean get() = this != SHEET
}

/** Mergeable document state — single source of truth (UDF). */
data class TabatiUiState(
    val theme: AppTheme = AppTheme.SYSTEM,
    val section: StudioSection = StudioSection.SHEET,
    val settings: SheetSettings = SheetSettings(),
    val cards: List<CardItem> = emptyList(),
    val selectedCardId: Long? = null,
    val activePage: Int = 0,
    /** Minimum TOTAL page count requested by the user; combined with card pages via max(). */
    val forcedPages: Int = 0,
    /** Zoom mode for the canvas: FIT (auto) or MANUAL (percent). */
    val zoomMode: ZoomMode = ZoomMode.FIT,
    val manualZoomPercent: Float = 100f,
    /** Enhance target scope: single card or all cards with images. */
    val enhanceScope: EnhanceScope = EnhanceScope.SINGLE,
    /** Non-null when applying enhancement with scope=ALL needs confirmation. */
    val pendingBulkPatch: EnhanceSettings? = null,
    /** Card long-pressed for the quick context sheet (430 ms hold). */
    val longPressSheetCardId: Long? = null,
    /** One-shot request to open the manual crop editor in «التحسين» for the selected card. */
    val openManualCropRequest: Boolean = false,
    /** True while a bulk enhance pixel pass is running. */
    val processing: Boolean = false,
    val toast: TabatiToast? = null,
    /** Compare (un-enhanced) preview toggle. */
    val compareBefore: Boolean = false,
) {
    val selectedCard: CardItem? get() = cards.firstOrNull { it.id == selectedCardId }
    val pageCount: Int get() = maxOf((cards.maxOfOrNull { it.page } ?: -1) + 1, forcedPages).coerceAtLeast(1)
    val cardsOnPage: List<CardItem> get() = cards.filter { it.page == activePage }
}

enum class ZoomMode { FIT, MANUAL }
enum class EnhanceScope { SINGLE, ALL }

/**
 * Pure page arithmetic used by the `+` button.
 *
 * `pageCount = max(cardPages, forcedPages)`, so incrementing `forcedPages` by one is **not**
 * the same as adding a page: with one card on page 0 the first tap went from `forcedPages 0→1`
 * while `pageCount` stayed `max(1,1) = 1` — the sheet only appeared on the second tap. Setting
 * the minimum to `pageCount + 1` guarantees exactly one new page on **every** tap.
 */
internal fun TabatiUiState.withAddedSheet(): TabatiUiState {
    val addedPageIndex = pageCount
    return copy(
        forcedPages = pageCount + 1,
        activePage = addedPageIndex,
        toast = TabatiToast(Str.new_sheet),
    )
}

/**
 * «طبعتي — استوديو الطباعة الذكي» — حالة التطبيق كاملة.
 * كل الطفرات تمر عبر pushUndo() (ما عدا إعادة التعبئة التلقائية وعمليات السحب).
 * النوافذ الجانبية/الحوارات تقرأ من هنا — لا توجد حالة محلية مزدوجة.
 */
class TabatiViewModel : ViewModel() {

    private var idCounter = 100L
    private fun nextId(): Long = idCounter++

    private val _state = MutableStateFlow(TabatiUiState(theme = PlatformActions.loadTheme()))
    val state: StateFlow<TabatiUiState> = _state.asStateFlow()

    private val undoStack = ArrayDeque<TabatiUiState>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    init {
        restoreSnapshot()
    }

    /** Restore the exact previous session (images already imported, placement, zoom, section). */
    private fun restoreSnapshot() {
        val json = PlatformActions.loadUiSnapshot() ?: return
        runCatching {
            val snap = Json.decodeFromString<UiSnapshot>(json)
            if (snap.version != 1) return
            idCounter = snap.nextId.coerceAtLeast(100L)
            // Sessions saved with the earlier DPI-based sizing can hold oversized cards.
            // Repair them per saved sheet so reload never drops pages or groups everything on 0.
            val cards = SheetArranger.migrateOversized(snap.cards, snap.settings)
            _state.value = TabatiUiState(
                theme = snap.theme,
                section = runCatching { StudioSection.valueOf(snap.section) }.getOrDefault(StudioSection.SHEET),
                settings = snap.settings,
                cards = cards,
                selectedCardId = snap.selectedCardId,
                activePage = snap.activePage.coerceAtLeast(0),
                forcedPages = snap.forcedPages.coerceAtLeast(0),
                zoomMode = runCatching { ZoomMode.valueOf(snap.zoomMode) }.getOrDefault(ZoomMode.FIT),
                manualZoomPercent = snap.manualZoomPercent.coerceIn(50f, 200f),
                enhanceScope = runCatching { EnhanceScope.valueOf(snap.enhanceScope) }.getOrDefault(EnhanceScope.SINGLE),
                compareBefore = snap.compareBefore,
            )
        }
    }

    /** Persist everything the user changed — called debounced from AppRoot. */
    fun persistState() {
        val s = _state.value
        val snap = UiSnapshot(
            theme = s.theme,
            section = s.section.name,
            settings = s.settings,
            cards = s.cards,
            selectedCardId = s.selectedCardId,
            activePage = s.activePage,
            forcedPages = s.forcedPages,
            zoomMode = s.zoomMode.name,
            manualZoomPercent = s.manualZoomPercent,
            enhanceScope = s.enhanceScope.name,
            compareBefore = s.compareBefore,
            nextId = idCounter,
        )
        runCatching { PlatformActions.saveUiSnapshot(Json.encodeToString(snap)) }
    }

    private fun pushUndo() {
        undoStack.addLast(_state.value.copy(toast = null))
        while (undoStack.size > 50) undoStack.removeFirst()
        _canUndo.value = true
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        _state.update { current ->
            prev.copy(theme = current.theme, section = current.section, toast = null)
        }
        _canUndo.value = undoStack.isNotEmpty()
    }

    private fun setProcessing(value: Boolean) = _state.update { it.copy(processing = value) }
    private fun toast(message: String) = _state.update { it.copy(toast = TabatiToast(message)) }
    fun toastCameraUnavailable() = toast(Str.camera_unavailable)
    fun consumeToast() = _state.update { it.copy(toast = null) }

    private fun repack(cards: List<CardItem>, strategy: String = "smart", preserveManual: Boolean = true): List<CardItem> =
        SheetArranger.arrange(cards, _state.value.settings, strategy, preserveManual).cards

    // ------------------------------------------------------------------ theme

    fun cycleTheme() = _state.update { s ->
        val next = when (s.theme) {
            AppTheme.SYSTEM -> AppTheme.DARK
            AppTheme.DARK -> AppTheme.LIGHT
            AppTheme.LIGHT -> AppTheme.SYSTEM
        }
        PlatformActions.saveTheme(next)
        s.copy(theme = next)
    }

    fun setSection(section: StudioSection) = _state.update { s ->
        if (section != StudioSection.ENHANCE) {
            s.copy(section = section)
        } else {
            // Opening «التحسين» from the nav (or long-press) must show usable controls:
            // keep a selected card with an image, otherwise auto-pick the first real card.
            val current = s.cards.firstOrNull { it.id == s.selectedCardId }
            if (current != null && current.imageUri != null) {
                s.copy(section = section)
            } else {
                // Prefer a card the user can actually see on the current sheet.
                val next = s.cardsOnPage.firstOrNull { it.imageUri != null }
                    ?: s.cards.firstOrNull { it.imageUri != null }
                    ?: s.cardsOnPage.firstOrNull()
                    ?: s.cards.firstOrNull()
                s.copy(section = section, selectedCardId = next?.id ?: s.selectedCardId)
            }
        }
    }

    // ------------------------------------------------------------------ sheet config

    private fun updateSettings(transform: (SheetSettings) -> SheetSettings) {
        _state.update { s ->
            val next = transform(s.settings)
            val repackWith = next != s.settings
            s.copy(
                settings = next,
                cards = if (s.cards.isEmpty() || !repackWith) s.cards else repack(s.cards),
                activePage = 0,
            )
        }
    }

    fun setPaperPreset(key: String) = updateSettings { it.copy(presetKey = key) }

    fun setCustomPaper(widthMm: Float, heightMm: Float) =
        updateSettings { it.copy(presetKey = PaperPreset.CUSTOM.key, customWidthMm = widthMm, customHeightMm = heightMm) }

    fun setOrientation(orientation: Orientation) = updateSettings { it.copy(orientation = orientation) }
    fun setMargin(value: Float) = updateSettings { it.copy(marginMm = value.coerceIn(0f, 25f)) }
    fun setGap(value: Float) = updateSettings { it.copy(gapMm = value.coerceIn(2f, 10f)) }
    fun setMode(mode: ArrangeMode) = updateSettings { it.copy(mode = mode) }
    fun setGroupSmart(enabled: Boolean) = updateSettings { it.copy(groupSmart = enabled) }
    fun setAutoArrange(enabled: Boolean) = _state.update { it.copy(settings = it.settings.copy(autoArrangeOnAdd = enabled)) }
    fun setAllowMultiPage(enabled: Boolean) = _state.update { it.copy(settings = it.settings.copy(allowMultiPage = enabled)) }

    fun setFrame(transform: (SheetFrame) -> SheetFrame) =
        _state.update { it.copy(settings = it.settings.copy(frame = transform(it.settings.frame))) }

    fun setFrameBackground(background: SheetBackground) = setFrame { it.copy(background = background) }
    fun setFrameThickness(value: Float) = setFrame { it.copy(thickness = value.coerceIn(0f, 3f)) }
    fun setShowGrid(enabled: Boolean) = _state.update { it.copy(settings = it.settings.copy(showGrid = enabled)) }
    fun setFrameColor(hex: Long) = setFrame { it.copy(colorHex = hex) }
    fun setFrameStyle(style: FrameStyle) = setFrame { it.copy(style = style) }
    fun toggleAllFrames() = setFrame { frame -> if (frame.allFramesOff) frame.copy(sheet = true, card = true, guides = true, ruler = true) else frame.copy(sheet = false, card = false, guides = false, ruler = false) }

    // ------------------------------------------------------------------ add / import

    /** Import image URIs — auto-detect the card type from aspect ratio (النمط العربي). */
    fun importImages(sources: List<String>) {
        if (sources.isEmpty()) return
        pushUndo()
        viewModelScope.launch {
            setProcessing(true)
            val settingsNow = _state.value.settings
            val printableW = maxOf(30f, settingsNow.sheetWidthMm - settingsNow.marginMm * 2f)
            val printableH = maxOf(30f, settingsNow.sheetHeightMm - settingsNow.marginMm * 2f)
            val imported = withContext(AppDispatchers.io) {
                sources.mapNotNull { source -> PlatformActions.importImage(source) }
            }
            if (imported.isEmpty()) {
                setProcessing(false)
                toast(Str.images_only)
                return@launch
            }
            val newCards = imported.map { img ->
                val detection = SheetArranger.detectFromRatio(
                    img.widthPx.toFloat(), img.heightPx.toFloat(), img.dpi, printableW, printableH,
                )
                CardItem(
                    id = nextId(),
                    typeKey = detection.typeKey,
                    name = detection.name,
                    baseWidthMm = detection.widthMm,
                    baseHeightMm = detection.heightMm,
                    widthMm = detection.widthMm,
                    heightMm = detection.heightMm,
                    imageUri = img.privatePath,
                    imageWidthPx = img.widthPx,
                    imageHeightPx = img.heightPx,
                    enhance = EnhanceSettings.IDENTITY,
                    detectedLabel = detection.label,
                )
            }
            val combined = _state.value.cards + newCards
            val arranged = if (_state.value.settings.autoArrangeOnAdd) {
                SheetArranger.arrange(combined, _state.value.settings, "smart", preserveManual = true).cards
            } else combined
            _state.update {
                it.copy(
                    cards = arranged,
                    selectedCardId = newCards.first().id,
                    activePage = arranged.lastOrNull()?.page ?: 0,
                    section = StudioSection.SHEET,
                    processing = false,
                    toast = TabatiToast(Str.added_images.fmt(newCards.size)),
                )
            }
        }
    }

    fun importCapture(source: String) = importImages(listOf(source))

    /** HTML `addDemoCards`: national + passport + residence, one tap, smart-arranged. */
    fun addSamples() {
        pushUndo()
        val samples = listOf(
            CardType.NATIONAL, CardType.PASSPORT, CardType.RESIDENCE,
        ).map { type ->
            CardItem(
                id = nextId(),
                typeKey = type.key,
                name = type.labelAr,
                baseWidthMm = type.widthMm,
                baseHeightMm = type.heightMm,
                widthMm = type.widthMm,
                heightMm = type.heightMm,
                isSample = true,
            )
        }
        _state.update {
            val combined = it.cards + samples
            val arranged = SheetArranger.arrange(combined, it.settings, "smart", preserveManual = true).cards
            it.copy(
                cards = arranged,
                selectedCardId = samples.first().id,
                section = StudioSection.SHEET,
                toast = TabatiToast(Str.added_samples),
            )
        }
    }

    fun addSampleOfType(type: CardType) = addSamplesOfType(listOf(type))

    /**
     * Creates one empty CUSTOM-size card with the millimetres the user typed and returns its id,
     * so the caller can open the image picker straight away. This is what makes «قياس مخصص»
     * reachable even when no card is selected yet.
     */
    fun addCustomCard(widthMm: Float, heightMm: Float): Long {
        pushUndo()
        val id = nextId()
        val w = widthMm.coerceIn(20f, 500f)
        val h = heightMm.coerceIn(20f, 500f)
        val card = CardItem(
            id = id,
            typeKey = CardType.CUSTOM.key,
            name = CardType.CUSTOM.labelAr,
            baseWidthMm = w,
            baseHeightMm = h,
            widthMm = w,
            heightMm = h,
            enhance = EnhanceSettings.IDENTITY,
            detectedLabel = CardType.CUSTOM.labelAr,
        )
        _state.update { s ->
            val combined = s.cards + card
            val arranged = if (s.settings.autoArrangeOnAdd) {
                SheetArranger.arrange(combined, s.settings, "smart", preserveManual = true).cards
            } else combined
            s.copy(
                cards = arranged,
                selectedCardId = id,
                activePage = arranged.firstOrNull { it.id == id }?.page ?: (arranged.lastOrNull()?.page ?: 0),
            )
        }
        return id
    }

    fun addSamplesOfType(types: List<CardType>) {
        pushUndo()
        val cards = types.map { type ->
            CardItem(
                id = nextId(),
                typeKey = type.key,
                name = type.labelAr,
                baseWidthMm = type.widthMm,
                baseHeightMm = type.heightMm,
                widthMm = type.widthMm,
                heightMm = type.heightMm,
                isSample = true,
            )
        }
        _state.update {
            val arranged = SheetArranger.arrange(it.cards + cards, it.settings, "smart", preserveManual = true).cards
            it.copy(cards = arranged, selectedCardId = cards.first().id, section = StudioSection.SHEET)
        }
    }

    /** Optional scanner-edge trimming (saved with the document settings). */
    fun setAutoCropEdges(enabled: Boolean) = updateSettings { it.copy(autoCropEdges = enabled) }

    /** Add one (empty) sheet — kept until the user deletes it. */
    /** Auto-crop white scanner borders of the selected card's image, rewriting it in place. */
    fun autoCropSelected() {
        val id = _state.value.selectedCardId ?: return
        val path = _state.value.cards.firstOrNull { it.id == id }?.imageUri ?: return
        viewModelScope.launch {
            setProcessing(true)
            val newPath = withContext(AppDispatchers.io) { PlatformActions.autoCropImage(path, id) }
            setProcessing(false)
            if (newPath != null) {
                _state.update { s ->
                    s.copy(
                        cards = s.cards.map { if (it.id == id) it.copy(imageUri = newPath, enhancedImageUri = newPath) else it },
                        toast = TabatiToast(Str.crop_success),
                    )
                }
            } else {
                toast(Str.cropped_none)
            }
        }
    }

    /** Apply an official Iraqi type to a card — dims + name + reset auto-shrink. */
    fun applyCardType(id: Long, type: CardType, repackCards: Boolean = true) {
        pushUndo()
        _state.update { s ->
            val changed = s.cards.map { c ->
                if (c.id != id) c
                else c.copy(
                    typeKey = type.key,
                    name = type.labelAr,
                    baseWidthMm = type.widthMm,
                    baseHeightMm = type.heightMm,
                    widthMm = type.widthMm,
                    heightMm = type.heightMm,
                    autoRotated = false,
                    autoShrunk = false,
                    manualPlacement = if (repackCards) false else c.manualPlacement,
                    detectedLabel = "تم ضبط القياس إلى ${type.labelAr}",
                )
            }
            s.copy(
                cards = if (repackCards) repack(changed, preserveManual = false) else changed,
                toast = TabatiToast("تم ضبط القياس إلى ${type.labelAr}"),
            )
        }
    }

    fun addSheet() {
        pushUndo()
        _state.update { it.withAddedSheet() }
    }

    // ------------------------------------------------------------------ selection & editing

    // Selecting/deselecting must NOT dismiss the long-press quick sheet: an empty-canvas
    // tap can race the card's pointer-up. The dialog dismisses itself explicitly.
    fun selectCard(id: Long?) = _state.update { it.copy(selectedCardId = id) }
    /** Direct card patch by id (border / guides toggles — no undo per tap). */
    fun updateCard(id: Long, transform: (CardItem) -> CardItem) = _state.update { s ->
        s.copy(cards = s.cards.map { if (it.id == id) transform(it) else it })
    }

    /** Patch the selected card directly (e.g. border/guides toggles). */
    fun updateSelectedCard(transform: (CardItem) -> CardItem) = _state.update { s ->
        val id = s.selectedCardId ?: return@update s
        s.copy(cards = s.cards.map { if (it.id == id) transform(it) else it })
    }
    fun currentPage(page: Int) = _state.update { it.copy(activePage = page.coerceIn(0, (it.pageCount - 1).coerceAtLeast(0)), selectedCardId = null) }
    fun openLongPressSheet(id: Long) = _state.update {
        // Selecting here too so panels opened from the long-press sheet (e.g. التحسين)
        // have a selectedCard to operate on instead of showing the empty prompt.
        it.copy(longPressSheetCardId = id, selectedCardId = id)
    }
    fun dismissLongPressSheet() = _state.update { it.copy(longPressSheetCardId = null) }

    /** Quick action precise crop: open the enhance panel with the manual crop editor expanded. */
    fun requestManualCrop() = _state.update { it.copy(openManualCropRequest = true) }
    fun consumeManualCropRequest() = _state.update { it.copy(openManualCropRequest = false) }
    fun toggleCompareBefore() = _state.update { it.copy(compareBefore = !it.compareBefore) }
    fun setZoomMode(mode: ZoomMode) = _state.update { it.copy(zoomMode = mode) }
    fun setManualZoom(percent: Float) = _state.update { it.copy(manualZoomPercent = percent.coerceIn(50f, 200f)) }
    fun zoomFit() = _state.update { it.copy(zoomMode = ZoomMode.FIT, manualZoomPercent = 100f) }
    fun zoomStep(deltaPercent: Float) = _state.update {
        it.copy(zoomMode = ZoomMode.MANUAL, manualZoomPercent = (it.manualZoomPercent + deltaPercent).coerceIn(50f, 200f))
    }

    /** Drag-to-move (mm), clamped inside the sheet. Does NOT push undo (matches design). */
    fun moveCard(id: Long, xMm: Float, yMm: Float) = _state.update { s ->
        val bound = if (s.settings.frame.guides) s.settings.marginMm else 0f
        s.copy(
            cards = s.cards.map { c ->
                if (c.id != id) c
                else c.copy(
                    xMm = xMm.coerceIn(bound, maxOf(bound, s.settings.sheetWidthMm - bound - c.widthMm)),
                    yMm = yMm.coerceIn(bound, maxOf(bound, s.settings.sheetHeightMm - bound - c.heightMm)),
                    manualPlacement = true,
                )
            },
        )
    }

    fun setCardAngle360(id: Long, rawAngle: Float, magneticSnap: Boolean = true): Float {
        // HTML: Math.round(rawAngle * 10) / 10 — one decimal of precision.
        var deg = ((kotlin.math.round(rawAngle * 10f) / 10f % 360f) + 360f) % 360f
        if (magneticSnap) {
            val snaps = listOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f, 360f)
            for (snap in snaps) {
                if (kotlin.math.abs(deg - snap) <= 4.5f) {
                    deg = if (snap == 360f) 0f else snap
                    break
                }
            }
        }
        _state.update { s ->
            s.copy(
                cards = s.cards.map { c ->
                    if (c.id != id) return@map c
                    val baseW = c.baseWidthMm
                    val baseH = c.baseHeightMm
                    // Exact-angle checks mirror the HTML so a free 90.5° stays a free rotation.
                    when (deg) {
                        0f, 180f -> c.copy(widthMm = baseW, heightMm = baseH, rotation = deg.toInt(), freeRotation = 0f, autoRotated = false)
                        90f, 270f -> c.copy(widthMm = baseH, heightMm = baseW, rotation = deg.toInt(), freeRotation = 0f, autoRotated = false)
                        else -> c.copy(widthMm = baseW, heightMm = baseH, rotation = 0, freeRotation = deg, autoRotated = false)
                    }
                },
            )
        }
        return deg
    }

    /**
     * Resize handle (mm), minimum 20 mm, never beyond sheet. No undo per event.
     * [repack] re-runs the strict zero-overlap packer after a committed size change from the
     * settings panel; drag handles leave it false so dragging stays smooth.
     */
    fun resizeCard(id: Long, widthMm: Float, heightMm: Float, repack: Boolean = false) = _state.update { s ->
        val bound = if (s.settings.frame.guides) s.settings.marginMm else 0f
        val maxW = maxOf(20f, s.settings.sheetWidthMm - bound - (s.cards.firstOrNull { it.id == id }?.xMm ?: 0f))
        val maxH = maxOf(20f, s.settings.sheetHeightMm - bound - (s.cards.firstOrNull { it.id == id }?.yMm ?: 0f))
        val resized = s.cards.map { c ->
            if (c.id != id) c
            else {
                val w = widthMm.coerceIn(20f, maxW)
                val h = heightMm.coerceIn(20f, maxH)
                // A resized card must leave its old pinned position before the zero-overlap
                // packer runs, otherwise it stays at the old x/y and covers its neighbours.
                c.copy(
                    baseWidthMm = w, baseHeightMm = h, widthMm = w, heightMm = h,
                    manualPlacement = if (repack) false else c.manualPlacement,
                )
            }
        }
        s.copy(cards = if (repack) repack(resized, preserveManual = false) else resized)
    }

    // ------------------------------------------------------------------ manual crop
    /** Precise manual crop edges in normalized source-image coordinates; applies to preview + print. */
    fun setManualCrop(id: Long, crop: CropRect?) {
        pushUndo()
        _state.update { s ->
            s.copy(cards = s.cards.map { c -> if (c.id == id) c.copy(crop = crop?.normalized()) else c })
        }
    }

    /** Auto-fit: centered crop matching the existing name-card/card ratio. */
    fun autoFitCropToCard(id: Long) {
        pushUndo()
        _state.update { s ->
            s.copy(cards = s.cards.map { c ->
                if (c.id != id) c else c.copy(
                    crop = PrintGeometry.fitToCard(c.imageWidthPx, c.imageHeightPx, c.widthMm, c.heightMm),
                )
            })
        }
    }

    fun resetManualCrop(id: Long) = setManualCrop(id, null)

    /** Long-press action: trim scanner borders on every card that has an image. */
    fun autoCropAll() {
        val targets = _state.value.cards.filter { !it.imageUri.isNullOrEmpty() }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            setProcessing(true)
            val changed = withContext(AppDispatchers.io) {
                targets.mapNotNull { c ->
                    val newPath = PlatformActions.autoCropImage(c.imageUri!!, c.id)
                    if (newPath != null) c.id to newPath else null
                }
            }
            setProcessing(false)
            if (changed.isEmpty()) { toast(Str.cropped_none); return@launch }
            val map = changed.toMap()
            _state.update { s ->
                s.copy(
                    cards = s.cards.map { c ->
                        val p = map[c.id] ?: return@map c
                        c.copy(imageUri = p, enhancedImageUri = p)
                    },
                    toast = TabatiToast(Str.crop_all_done),
                )
            }
        }
    }

    fun renameCard(id: Long, name: String) {
        _state.update { s -> s.copy(cards = s.cards.map { if (it.id == id) it.copy(name = name.trimStart().take(80)) else it }) }
    }

    fun deleteCard(id: Long) {
        pushUndo()
        _state.update { s ->
            val next = s.cards.filterNot { it.id == id }
            val nextId = next.firstOrNull()?.id
            s.copy(
                cards = next,
                selectedCardId = if (s.selectedCardId == id) nextId else s.selectedCardId,
                longPressSheetCardId = if (s.longPressSheetCardId == id) null else s.longPressSheetCardId,
                activePage = if (next.isEmpty()) 0 else s.activePage.coerceIn(0, maxOf(0, next.maxOf { it.page })),
                forcedPages = if (next.isEmpty()) 0 else s.forcedPages,
            )
        }
    }

    fun duplicateCard(id: Long) {
        pushUndo()
        _state.update { s ->
            val src = s.cards.firstOrNull { it.id == id } ?: return@update s
            val copy = src.copy(id = nextId(), manualPlacement = false)
            if (s.settings.autoArrangeOnAdd) {
                val arranged = SheetArranger.arrange(s.cards + copy, s.settings, "smart", preserveManual = true).cards
                s.copy(cards = arranged, selectedCardId = copy.id, toast = TabatiToast("تم نسخ البطاقة وإعادة الترتيب تلقائياً"))
            } else {
                val placed = copy.copy(
                    xMm = minOf(src.xMm + 8f, (s.settings.sheetWidthMm - src.widthMm).coerceAtLeast(0f)),
                    yMm = minOf(src.yMm + 8f, (s.settings.sheetHeightMm - src.heightMm).coerceAtLeast(0f)),
                )
                s.copy(cards = s.cards + placed, selectedCardId = placed.id, toast = TabatiToast("تم نسخ البطاقة"))
            }
        }
    }

    fun swapCardsPositions(idA: Long, idB: Long) {
        if (idA == idB) return
        pushUndo()
        _state.update { s ->
            val a = s.cards.firstOrNull { it.id == idA } ?: return@update s
            val b = s.cards.firstOrNull { it.id == idB } ?: return@update s
            s.copy(
                cards = s.cards.map { c ->
                    when (c.id) {
                        idA -> c.copy(xMm = b.xMm, yMm = b.yMm, page = b.page, manualPlacement = true)
                        idB -> c.copy(xMm = a.xMm, yMm = a.yMm, page = a.page, manualPlacement = true)
                        else -> c
                    }
                },
                activePage = b.page,
                longPressSheetCardId = null,
                toast = TabatiToast(Str.swapped.fmt(b.name, (b.page) + 1)),
            )
        }
    }

    fun moveCardToPage(id: Long, page: Int) {
        pushUndo()
        _state.update { s ->
            val card = s.cards.firstOrNull { it.id == id } ?: return@update s
            val target = page.coerceIn(0, (s.pageCount - 1).coerceAtLeast(0) + 1)
            val onTarget = s.cards.filter { it.page == target && it.id != id }
            val lowestBottom = onTarget.maxOfOrNull { it.yMm + it.heightMm } ?: s.settings.marginMm
            val nextY = (lowestBottom + s.settings.effectiveGapMm).coerceAtMost(maxOf(s.settings.marginMm, s.settings.sheetHeightMm - s.settings.marginMm - card.heightMm))
            s.copy(
                cards = s.cards.map { if (it.id == id) it.copy(page = target, xMm = s.settings.marginMm, yMm = nextY, manualPlacement = true) else it },
                activePage = target,
                longPressSheetCardId = null,
                toast = TabatiToast(Str.moved_page.fmt(target + 1)),
            )
        }
    }

    fun replaceCardImage(id: Long, uri: String) {
        pushUndo()
        _state.update { s ->
            s.copy(
                cards = s.cards.map {
                    if (it.id == id) it.copy(imageUri = uri, enhancedImageUri = uri, enhance = EnhanceSettings.IDENTITY, crop = null, imageWidthPx = 0, imageHeightPx = 0) else it
                },
                longPressSheetCardId = null,
                toast = TabatiToast(Str.replaced_image),
            )
        }
    }

    // ------------------------------------------------------------------ enhance

    fun setEnhanceScope(scope: EnhanceScope) = _state.update { it.copy(enhanceScope = scope) }

    /**
     * Update the selected card's enhance via [patch]. When scope is ALL and more
     * than one image card exists, the whole patch is deferred behind the
     * confirmation dialog (then applied to every image card identically).
     */
    fun updateSelectedEnhance(patch: (EnhanceSettings) -> EnhanceSettings) {
        val imageCards = _state.value.cards.count { it.imageUri != null }
        if (_state.value.enhanceScope == EnhanceScope.ALL && imageCards > 1) {
            val base = _state.value.selectedCard?.enhance ?: EnhanceSettings.IDENTITY
            _state.update { it.copy(pendingBulkPatch = patch(base)) }
            return
        }
        val selectedId = _state.value.selectedCardId ?: return
        _state.update { s ->
            s.copy(cards = s.cards.map { if (it.id == selectedId) it.copy(enhance = patch(it.enhance), bulkEnhanced = false) else it })
        }
    }

    fun confirmPendingBulkEnhance() {
        val patch = _state.value.pendingBulkPatch ?: return
        _state.update { it.copy(pendingBulkPatch = null) }
        _state.update { s -> s.copy(cards = s.cards.map { if (it.imageUri != null) it.copy(enhance = patch, bulkEnhanced = true) else it }) }
        // Real pixel pass happens on export; the preview ColorFilter approximates it instantly.
        toast(Str.enhance_applied_all.fmt(_state.value.cards.count { it.imageUri != null }))
    }

    fun dismissPendingBulk() = _state.update { it.copy(pendingBulkPatch = null) }

    /** «تحسين تلقائي» — scanner preset on top of the selected card (bypasses bulk confirm). */
    fun autoEnhanceSelected() {
        val imageCards = _state.value.cards.count { it.imageUri != null }
        if (_state.value.enhanceScope == EnhanceScope.ALL && imageCards > 1) {
            _state.update { it.copy(pendingBulkPatch = EnhanceSettings.AUTO) }
            return
        }
        _state.update { s ->
            val id = s.selectedCardId
            val cards = if (id == null) s.cards else s.cards.map { if (it.id == id) it.copy(enhance = EnhanceSettings.AUTO, bulkEnhanced = false) else it }
            s.copy(cards = cards, toast = TabatiToast(Str.enhance_auto_done))
        }
    }

    /** Quick-action «تحسين تلقائي» from the long-press sheet — applies to THIS card only. */
    fun autoEnhanceSelectedDirect(id: Long) {
        _state.update { s ->
            s.copy(
                cards = s.cards.map { if (it.id == id) it.copy(enhance = EnhanceSettings.AUTO, bulkEnhanced = false) else it },
                toast = TabatiToast("تم التحسين التلقائي للبطاقة"),
            )
        }
    }

    fun resetSelectedEnhance() = updateSelectedEnhance { EnhanceSettings.IDENTITY }

    /** «↺ إعادة تعيين هذه البطاقة للأصل» — identity enhance, before/after off, toast. */
    fun resetSelectedEnhanceOriginal() {
        _state.update { s ->
            val id = s.selectedCardId
            val cards = if (id == null) s.cards else s.cards.map { if (it.id == id) it.copy(enhance = EnhanceSettings.IDENTITY, bulkEnhanced = false) else it }
            s.copy(cards = cards, compareBefore = false, toast = TabatiToast(Str.enhance_reset_one))
        }
    }

    /** Queue an absolute enhance patch for confirmation (bulk scope or «نسخ التحسين للكل»). */
    fun requestPendingBulkEnhance(patch: EnhanceSettings) =
        _state.update { it.copy(pendingBulkPatch = patch) }

    /** «الميلان الدقيق» — tilt applies to the selected card only, never through bulk confirm. */
    fun setTiltSelected(value: Float) = _state.update { s ->
        val id = s.selectedCardId ?: return@update s
        s.copy(cards = s.cards.map { if (it.id == id) it.copy(enhance = it.enhance.copy(tilt = value.coerceIn(-15f, 15f))) else it })
    }

    fun resetAllEnhance() {
        _state.update { s -> s.copy(cards = s.cards.map { it.copy(enhance = EnhanceSettings.IDENTITY, bulkEnhanced = false) }, toast = TabatiToast(Str.enhance_reset_all)) }
    }

    // ------------------------------------------------------------------ export / print / share

    /** «زر PDF» — builds the 300 DPI PDF and saves it straight to the user's Downloads folder. */
    fun downloadPdf() {
        viewModelScope.launch {
            val s = _state.value
            if (s.cards.isEmpty()) { toast(Str.empty_for_export); return@launch }
            setProcessing(true)
            val bytes = withContext(AppDispatchers.io) {
                PlatformActions.prepareImagesForExport(s.cards)
                PlatformActions.exportPdf(s.cards, s.settings, s.pageCount)
            }
            setProcessing(false)
            if (bytes == null || !PlatformActions.downloadToDownloads("طبعتي-${s.settings.presetKey}.pdf", bytes)) {
                toast(Str.empty_for_export)
                return@launch
            }
            toast(Str.pdf_saved.fmt(s.pageCount, s.settings.sheetWidthMm.toInt(), s.settings.sheetHeightMm.toInt()))
            // export-completion notification (permission gate lives inside the platform action)
            PlatformActions.showExportNotification(
                title = Str.export_notif_title,
                body = Str.pdf_saved.fmt(s.pageCount, s.settings.sheetWidthMm.toInt(), s.settings.sheetHeightMm.toInt()),
                path = "طبعتي-${s.settings.presetKey}.pdf",
            )
        }
    }

    /** «طباعة مباشرة» — hands the PDF straight to the system print service. */
    fun printPdf() {
        viewModelScope.launch {
            val s = _state.value
            if (s.cards.isEmpty()) { toast(Str.empty_for_export); return@launch }
            setProcessing(true)
            val bytes = withContext(AppDispatchers.io) {
                PlatformActions.prepareImagesForExport(s.cards)
                PlatformActions.exportPdf(s.cards, s.settings, s.pageCount)
            }
            if (bytes == null) { setProcessing(false); toast(Str.empty_for_export); return@launch }
            val accepted = PlatformActions.printPdf(
                pdfBytes = bytes,
                pageCount = s.pageCount,
                sheetWidthMm = s.settings.sheetWidthMm,
                sheetHeightMm = s.settings.sheetHeightMm,
                jobName = "طبعتي-${s.settings.presetKey} (${s.pageCount} أوراق PDF)",
            )
            setProcessing(false)
            if (accepted) {
                toast(Str.print_accepted)
            } else {
                // print service unavailable — save instead so the user still gets the file
                val saved = withContext(AppDispatchers.io) {
                    PlatformActions.downloadToDownloads("طبعتي-${s.settings.presetKey}.pdf", bytes)
                }
                toast(Str.print_fallback)
                if (saved) {
                    PlatformActions.showExportNotification(
                        title = Str.export_notif_title,
                        body = Str.print_fallback,
                        path = "طبعتي-${s.settings.presetKey}.pdf",
                    )
                }
            }
        }
    }

    /** «مشاركة للتطبيقات» — the PDF as a file through the system share sheet. */
    fun sharePdf() {
        viewModelScope.launch {
            val s = _state.value
            if (s.cards.isEmpty()) { toast(Str.empty_for_export); return@launch }
            setProcessing(true)
            val bytes = withContext(AppDispatchers.io) {
                PlatformActions.prepareImagesForExport(s.cards)
                PlatformActions.exportPdf(s.cards, s.settings, s.pageCount)
            }
            if (bytes == null) { setProcessing(false); toast(Str.empty_for_export); return@launch }
            val path = withContext(AppDispatchers.io) {
                PlatformActions.writeExport("طبعتي-${s.settings.presetKey}.pdf", bytes)
            } ?: run { setProcessing(false); toast(Str.empty_for_export); return@launch }
            setProcessing(false)
            withContext(AppDispatchers.io) {
                PlatformActions.shareFile(path, "application/pdf", subject = "ورقة طباعة بمقياس حقيقي 1:1 (${s.settings.presetKey})")
            }
        }
    }

    /** «مشاركة معاينة الورقة» — يشارك صورة الورقة الحالية قبل الطباعة عبر تطبيقات التواصل. */
    fun sharePreview() {
        viewModelScope.launch {
            val s = _state.value
            if (s.cards.isEmpty()) { toast(Str.empty_for_export); return@launch }
            setProcessing(true)
            val bytes = withContext(AppDispatchers.io) {
                PlatformActions.prepareImagesForExport(s.cards)
                PlatformActions.exportPng(s.activePage, s.cards, s.settings)
            }
            if (bytes == null) { setProcessing(false); toast(Str.empty_for_export); return@launch }
            val name = "طبعتي-معاينة-${s.activePage + 1}.png"
            val path = withContext(AppDispatchers.io) { PlatformActions.writeExport(name, bytes) }
            setProcessing(false)
            if (path == null) { setProcessing(false); toast(Str.empty_for_export); return@launch }
            val opened = withContext(AppDispatchers.io) {
                PlatformActions.previewFile(path, "image/png")
            }
            setProcessing(false)
            toast(if (opened) Str.preview_opened else Str.preview_failed)
        }
    }

    /** Save one page as PNG into Downloads. */
    fun downloadPng(page: Int) {
        viewModelScope.launch {
            val s = _state.value
            if (s.cards.isEmpty()) { toast(Str.empty_for_export); return@launch }
            setProcessing(true)
            val bytes = withContext(AppDispatchers.io) {
                PlatformActions.prepareImagesForExport(s.cards)
                PlatformActions.exportPng(page, s.cards, s.settings)
            }
            setProcessing(false)
            if (bytes == null) { toast(Str.png_saved); return@launch }
            val ok = withContext(AppDispatchers.io) {
                PlatformActions.downloadToDownloads("طبعتي-ورقة-${page + 1}.png", bytes)
            }
            toast(if (ok) Str.png_saved else Str.empty_for_export)
            if (ok) {
                PlatformActions.showExportNotification(
                    title = Str.export_notif_title,
                    body = Str.png_saved,
                    path = "طبعتي-ورقة-${page + 1}.png",
                )
            }
        }
    }

    /** Save every page as PNG into Downloads (one toast, no chooser spam). */
    fun downloadAllPngs() {
        viewModelScope.launch {
            val s = _state.value
            if (s.cards.isEmpty()) { toast(Str.empty_for_export); return@launch }
            setProcessing(true)
            var saved = 0
            for (page in 0 until s.pageCount) {
                val bytes = withContext(AppDispatchers.io) {
                    PlatformActions.prepareImagesForExport(s.cards)
                    PlatformActions.exportPng(page, s.cards, s.settings)
                } ?: continue
                val ok = withContext(AppDispatchers.io) {
                    PlatformActions.downloadToDownloads("طبعتي-ورقة-${page + 1}.png", bytes)
                }
                if (ok) saved++
            }
            setProcessing(false)
            toast(if (saved > 0) Str.png_all_saved.fmt(saved) else Str.empty_for_export)
            if (saved > 0) {
                PlatformActions.showExportNotification(
                    title = Str.export_notif_title,
                    body = Str.png_all_saved.fmt(saved),
                    path = "طبعتي-ورقة-1.png",
                )
            }
        }
    }

    /** Write the standalone HTML print file into Downloads. */
    fun downloadHtml() {
        viewModelScope.launch {
            val s = _state.value
            if (s.cards.isEmpty()) { toast(Str.empty_for_export); return@launch }
            val html = withContext(AppDispatchers.io) {
                PlatformActions.prepareImagesForExport(s.cards)
                val pages = (0 until s.pageCount).map { p -> s.cards.filter { it.page == p } }
                com.appprint.studio.core.export.HtmlExport.build(pages, s.settings.sheetWidthMm, s.settings.sheetHeightMm, s.settings.marginMm, s.settings.frame) { card ->
                    card.imageUri?.let { PlatformActions.imageAsDataUri(it) } ?: ""
                }
            }
            val ok = withContext(AppDispatchers.io) {
                PlatformActions.downloadToDownloads("طبعتي-للطباعة.html", html)
            }
            toast(if (ok) Str.html_saved else Str.empty_for_export)
            if (ok) {
                PlatformActions.showExportNotification(
                    title = Str.export_notif_title,
                    body = Str.html_saved,
                    path = "طبعتي-للطباعة.html",
                )
            }
        }
    }

    // ------------------------------------------------------------------ pages

    fun deletePageKeepCards(page: Int) {
        pushUndo()
        _state.update { s ->
            val target = page.coerceIn(0, s.pageCount - 1)
            val countOnPage = s.cards.count { it.page == target }
            val shifted = s.cards.map { c ->
                when {
                    c.page == target -> c.copy(page = maxOf(0, target - 1), manualPlacement = false)
                    c.page > target -> c.copy(page = c.page - 1)
                    else -> c
                }
            }
            val repacked = SheetArranger.arrange(shifted, s.settings, "smart", preserveManual = true).cards
            if (countOnPage == 0) {
                s.copy(
                    cards = s.cards,
                    forcedPages = maxOf(0, s.forcedPages - 1),
                    activePage = if (target <= s.activePage) maxOf(0, s.activePage - 1) else s.activePage,
                    toast = TabatiToast(Str.deleted_page_empty),
                )
            } else {
                s.copy(
                    cards = repacked,
                    activePage = if (target <= s.activePage) maxOf(0, s.activePage - 1) else s.activePage,
                    toast = TabatiToast(Str.deleted_page_keep.fmt(countOnPage)),
                )
            }
        }
    }

    fun deletePageWithCards(page: Int) {
        pushUndo()
        _state.update { s ->
            val target = page.coerceIn(0, s.pageCount - 1)
            val countOnPage = s.cards.count { it.page == target }
            val remaining = s.cards
                .filterNot { it.page == target }
                .map { if (it.page > target) it.copy(page = it.page - 1) else it }
            s.copy(
                cards = remaining,
                forcedPages = if (remaining.isEmpty()) 0 else s.forcedPages,
                activePage = if (target <= s.activePage) maxOf(0, s.activePage - 1) else s.activePage.coerceAtLeast(0),
                selectedCardId = null,
                toast = TabatiToast(Str.deleted_page_cards.fmt(countOnPage)),
            )
        }
    }

    fun clearAll() {
        pushUndo()
        _state.update {
            it.copy(
                cards = emptyList(),
                selectedCardId = null,
                activePage = 0,
                forcedPages = 0,
                zoomMode = ZoomMode.FIT,
                manualZoomPercent = 100f,
                section = StudioSection.SHEET,
                toast = TabatiToast(Str.cleared),
            )
        }
    }

    fun arrangeSmart() {
        pushUndo()
        _state.update { s ->
            if (s.cards.isEmpty()) s.copy(toast = TabatiToast(Str.empty_for_export))
            else {
                val arranged = SheetArranger.arrange(s.cards, s.settings, "smart", preserveManual = false).cards
                s.copy(cards = arranged, toast = TabatiToast(Str.arrange_done.fmt(arranged.maxOf { it.page } + 1)))
            }
        }
    }

    /** «إعادة تجميع ذكي» — group like-sized neighbours again, manual placements released. */
    fun regroupSmart() {
        pushUndo()
        _state.update { s ->
            if (s.cards.isEmpty()) s.copy(toast = TabatiToast(Str.empty_for_export))
            else {
                val arranged = SheetArranger.arrange(
                    s.cards.map { it.copy(manualPlacement = false) },
                    s.settings.copy(groupSmart = true),
                    "smart",
                    preserveManual = false,
                ).cards
                s.copy(
                    cards = arranged,
                    settings = s.settings.copy(groupSmart = true),
                    toast = TabatiToast(Str.regroup_done),
                )
            }
        }
    }

    fun sortBySize() {
        pushUndo()
        _state.update { s ->
            if (s.cards.isEmpty()) s.copy(toast = TabatiToast(Str.empty_for_export))
            else {
                val arranged = SheetArranger.arrange(s.cards, s.settings, "size", preserveManual = false).cards
                s.copy(cards = arranged, toast = TabatiToast(Str.arrange_size.fmt(arranged.maxOf { it.page } + 1)))
            }
        }
    }
}
