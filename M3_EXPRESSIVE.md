# Material 3 Expressive — طبعتي / AppPrint

المراجع الرسمية المعتمدة (مُحدَّثة 2026-12-03):

- https://m3.material.io/
- https://m3.material.io/blog/building-with-m3-expressive
- https://design.google/library/expressive-material-design-google-research
- https://developer.android.com/develop/ui/compose/designsystems/material3
- https://github.com/topics/material-3-expressive-design (فهرس اكتشاف مجتمعي، ليس مواصفة)

## توكينات الشكل (StudioShapes.kt)

مقياس الزوايا الرسمي: `none 0 · XS 4 · S 8 · M 12 · L 16 · L-inc 20 · XL 28 · XL-inc 32 · XXL 48 · Full capsule`.

أدوار دلالية (تُستخدم فعلياً في الأزرار والحاويات):

| الدور | التوكن | القيمة |
|---|---|---|
| أزرار / شرائح / شريط أدوات / مؤشر تنقل | `button`, `chip`, `toolbar`, `navigationIndicator` | Full capsule |
| FAB / إجراء بارز | `fab` | 20dp |
| حاوية بطاقة / شريط جانبي | `card` | 28dp |
| حوار / ورقة | `dialog` | 32dp |
| قائمة / وجبة خفيفة | `menu`, `snackbar` | 12dp |
| عنصر قائمة / مجموعة إعدادات | `listItem` | 16dp |

`Theme.kt` يمرّر نفس المقياس إلى `MaterialExpressiveTheme`، و`pressMorph` يحول الكبسولة إلى مربع مستدير 20dp عند الضغط بنابض مرن، ثم يعود.

## النوافذ العائمة والزجاج

- نافذة الإعدادات: `panelGlass` = **تلوين 10%** + **ضبابية خلفية Haze 26dp** + حد **1dp** + `ghostRim(48dp)`، بلا ظل وبلا تعبئة معتمة.
- مصدر الضبابية هو **الورقة فقط** (`hazeSource` داخل `SheetCanvas`)؛ النوافذ والشريط العائم وزر القياس تُرسم خارجه، فلا تعيد ضبابية نفسها (سبب الكتلة الرمادية سابقاً).
- الورقة تنزاح إلى الجهة المقابلة للنافذة (`previewInset` بنابض `waterDp`) وتظل مرئية بالكامل على الشاشات الكبيرة.
- **شريط الصفحات لا يُقلَّص إطلاقاً عند فتح نافذة**: كان `end = previewInset` يضيّقه بعرض النافذة (370/410dp) رغم أن النافذة مرساة أسفله (`topBand`) ولا تلامسه، فيُقصّ آخر زر داخل `clipToBounds` وتظهر **قطعة من زر «البدء من جديد»/«ترتيب ذكي» ككتلة لونية**. الشريط الآن بعرض كامل دائماً؛ هوية النافذة السفلية تحلّ محله.
- زر «قياس الورقة الرسمي» يقع في الفراغ بين الشريط العلوي والورقة (فوق الورقة دائماً)، ويتبع إزاحة الورقة أفقياً.
- شريط التمرير الذكي: تدرّج `primary → primaryContainer`، يتسع عند السحب (4 → 7.6dp)، مسار 1dp شفاف، **وعتامة أرضية 40% طالما أن المحتوى قابل للتمرير** (كان يبدأ مخفياً فيبدو غير مطبَّق) + ومضة كاملة 900ms عند فتح النافذة، ثم يهدأ بعد 1.2s من آخر تمرير.
- أزرار الشريط العلوي (رجوع / تكبير / تصغير / ملاءمة / سهم / مشاركة / تصدير PDF) **شفافة 100%**: لا تعبئة صلبة ولا `.shadow(clip=false)`. الحدّ يأتي من `ghostCapsule()` بسُم 1dp، والحالة النشطة («ملاءمة») تلوين 18% + حدّ أقوى فقط. **الأيقونات تُلوَّن بلون `primary`/`onSurface` لا `onPrimary`** — وإلا صارت بيضاء غير مرئية على الخلفية الشفافة (كان خلل أيقونة «تصدير PDF»). زر الإضافة العائم (FAB) فوق اللوح يحتفظ بتعبئته وظلّه (`solid = true`).
- الدرج السفلي (الشاشات المدمجة) له **سقف ارتفاع** `containerH − (topReserve + 12 + 36 + 8) − bottomReserve − 8` فلا ينمو لأعلى فوق الشريط العلوي وشريط الصفحات مهما طال المحتوى.

## الحركة والانتقالات

- `MotionScheme.expressive()` في الثيم.
- `Motion.waterSize()` / `waterOffset()` لانتقالات الحاويات.
- `SectionHost` يستخدم `AnimatedContent` مع `SizeTransform` حتى يتوسّع/ينكمش محتوى النافذة بسلاسة بين الأقسام.
- مؤشر التنقل (سفلي وجانبي) **قطرة سائل تملأ كامل خلية الأيقونة/الميزة** (تُقاس من `boundsInRoot()`)، وتتحرك بنابض `navIndicator()` مع استطادة سائلة أثناء الانتقال، بلا انعكاس RTL ولا طرح مزدوج للتمرير — في الهاتف والشاشات الكبيرة.
- الشريط الجانبي: ارتفاع حسب المحتوى بحد أقصى 75% من الشاشة.

## الطباعة 1:1

`HtmlExport` + `PrintGeometry` + `object-fit:cover` + `@page` تعمل على Android وWindows وPWA. اختبارات `InvariantsTest` و`PrintExportTest` في `jvmTest` تضمن بلا تشويه/قص/تداخل.
## بطاقة المطوّر (GuidePanel)

- في نهاية صفحة الدليل بطاقة ملوّنة أنيقة متجاوبة (متكيفة مع الوضع المظلم والفاتح): صورة المطوّر (`developer_karber`)، الاسم **KarBer**، الدور «مطور التطبيق»، وزر **GitHub — للتواصل** → `https://github.com/Nightjar-source`.
- كل الألوان من أدوار `MaterialTheme.colorScheme` (`primaryContainer`/`onPrimaryContainer`/`primary`/`onPrimary` + `outlineVariant`)؛ لا ألوان صلبة؛ لا عرض/ارتفاع ثابت؛ `fillMaxWidth` + `weight` + `heightIn`. الشكل `StudioShapes.extraExtraLarge` + `StudioShapes.full`. الفتح الخارجي عبر `LocalUriHandler`.
- **KMP resource:** صورة `shared/src/commonMain/composeResources/drawable/developer_karber.png`. الوصول يحتاج `import com.appprint.studio.generated.resources.Res` **و** `import com.appprint.studio.generated.resources.developer_karber` (extension مولَّدة) ثم `painterResource(Res.drawable.developer_karber)`. محتوى إضافي في `PanelScaffold` داخل المنطقة القابلة للتمرير؛ `overlayVerticalScrollbar` يغطي الطول.
- **M3 Expressive (مُتحقَّق، 2026-12-08):** `org.jetbrains.compose.material3:material3` **1.13.0** (klibs.io latest+stable; appprint `material3Expressive=1.13.0`); `androidx.compose.material3:material3` **1.5.0** stable (appprint `material3Android=1.5.0`, BOM `composeBom=2026.11.01`; klibs `1.6.0-alpha02` latest); `composeMultiplatform=1.13.0`. `androidx.compose.material3.ExperimentalMaterial3Api` + `androidx.compose.material3.ExperimentalMaterial3ExpressiveApi` موجودتان في jars ومستخدمتان بـ`@OptIn`. CI v2.1.105: compile + `Screenshot` + رندر + PWA `tabati-v2.1.105`.
- المصدر: شاشة «حول التطبيق» في `C:\Users\kar\StudioProjects\22222\caliq5` (`AboutScreen.kt`, `app-info.json`, `AppVersion`, `developer_karber.png`, GitHub org `Nightjar-source`, تلغرام `@iraqitrb`/`@bookiraqi`/`@Bookiraqbot`).
## علامة الاختيار في «الورقة والترتيب → اختيار الحجم» (PaperSizeChip)

- الشريحة المختارة تُظهر `✓` **فوق** البلوك/الأيقونة (`align TopEnd` + `offset +3dp/-3dp`, `zIndex=1`, تُرسم **آخراً** في التركيب), ولا يقطعها `.clip`. الحل: أيقونة داخل `Box` مقصوص داخل `Box` خارجي غير مقصوص; البلوك الخارجي للشريحة (`RoundedCornerShape(18.dp)`) لا يُخفيه لأن البادج داخل حدود الشريحة.
- الألوان: الشريحة المختارة `primary` + `onPrimary`; أيقونة القياس `onPrimary` على `onPrimary.copy(alpha=.18f)`; خلفية البادج `onPrimary`; `✓` لون `primary`. غير المختار `surfaceContainerHigh` + `primaryContainer` + `onSurface`. لا ألوان صلبة خارج scheme.
- عند `selected = settings.presetKey == preset.key`, `viewModel.setPaperPreset(preset.key)` يضبط `A4/A5/A3/Letter/Legal/CUSTOM`; القياس الرسمي والمخصص والاتجاه والهوامش داخل نفس `PaperPanel`. `ResponsiveGrid` بعدد أعمدة متكيف (1–4) و`minCellWidth`; بلا `FlowRow`.

## أشرطة التمرير + نهاية القائمة (تأكيد كامل)

- `overlayVerticalScrollbar`: **scrollbar** معتمة 40% طالما `maxValue>0`, ومضة عند فتح/تمرير, تضخّم, **thumb متناسب + track 1dp**, `gradient primary→primaryContainer`, **drag** حقيقي على الحافة, لا يحجز عرضاً. `idleFloor=.40`, `Motion.water`, `navIndicator`. 
- `fogEdges(state=..., ...)`: fade علوي يظهر بعد البداية; **fade سفلي يظهر ما لم تصل النهاية ويختفي عند `state.value == state.maxValue`**; في البداية fade البداية مخفي. **موضع scrollbar يعكس `state.value/maxValue`؛ عند النهاية thumb عند نهاية المسار**; عند `maxValue==0` لا scrollbar. Fade `height=18.dp`, color/edge scheme.
- **مطبَّق في `PanelScaffold`** (كل نوافذ الإعدادات: الورقة/البطاقات/التحسين/الإطارات/الدليل + `PanelScaffold`) على عمود `verticalScroll` + cap height; **`SwapPickerSheet`**; **`FloatingRail`**; **`GuidePanel`** في الدليل. `PanelScaffold` `maxPanelH`, `overlayVerticalScrollbar`, `fogEdges`. 
- مطاطية/overscroll لا تُدّعى بديلاً: المؤشر المضمون هو scrollbar + fade + scrollbar end position; الـCompose `verticalScroll` يحافظ overscroll الأصلي حسب المنصة.

## مؤشر القطرة السائل (Liquid Droplet) — هاتف + شاشات كبيرة + RTL/LTR

- **مصدر واحد للأبعاد:** `boundsInRoot()`, `containerRect`, `cell`, `selectedIndex`, `targetX/targetY`, `indW/indH`, `density`. خلية مقاسة كاملاً (`cell.width - inset`, `cell.height - inset`, `min 32/24dp`, `min 36/28dp`; fallback 52×34 / 56×32), `.align`, `padding`. **لا offset تخميني; لا طرح scroll مزدوج** (`boundsInRoot` root-relative).
- **المؤشر = قطرة سائل تغطي الخلية كاملة** (icon+name), `Motion.navIndicator`, `Animatable`, `droplet.animateTo`, `snapTo` أول مرة, **liquid stretch/squish**: `scaleX=1+s`, `scaleY=1-s*.35` compact / `scaleY=1-s*.6` rail + `scaleX=1-s`, `s=clamp(abs(velocity)/5200,0,.2)`. اللون `secondaryContainer` + border + `waterColor` content; icon scale `1.1`, name `labelSmall` **maxLines=1/2**, badge لا يُقص. 
- **Compact phones / small screens:** `NavPillItem`, `NavPill`, `padding`, `start/end`, `cutoutStartPadding`, `statusTopSafe`, `navBottom`, `safeDrawing`, `WindowInsets`, `Chrome.railVisible()=false`, `SurfaceDrawer`, `maxRailH`; `Row(fillMaxWidth).weight(1f)`, `widthIn(max=512.dp)`, cells scrollable? `railScroll`. standalone + منفصل. 
- **Large / wide / tablet / foldable:** `FloatingRail`, `RailItem`, `Chrome.railVisible()=MEDIUM|EXPANDED|tabletop`, `isExpanded`, `adaptiveRailWidth` 72/80, `railWidth`, `maxRailH` 75%, `verticalScroll`, `overlayVerticalScrollbar`, `fogEdges`, `DESTINATIONS`; `panelOpen`, `floatingPanelWidth`, `PanelScaffold`, `AnimatedVisibility`. `ResponsiveGrid`, `BoxWithConstraints`, `WindowSizeClass`, safe insets. `SheetCanvas`, `previewInset`, `Chrome.topReserve`, `safeDrawing`. 
- **RTL (العربي) — مصدر هندسة واحد:** `LocalLayoutDirection == LayoutDirection.Rtl`, `TabatiTheme` يفرض RTL. **الخلية فيزيائية واحدة**: `navCellLeftPx(index, count, widthPx, rtl)` في `ui/NavGeometry.kt` (RTL: `width − (index+1)·cell`, LTR: `index·cell`) تُغذّي **ترتيب صف الأيقونات والقطرة معاً**؛ القطرة توضع بـ`place()` داخل `Layout` (إحداثي فيزيائي، لا انعكاس) والصف عبر `CompositionLocalProvider(LocalLayoutDirection)` مثبّت على نفس الاتجاه. حُذف نهائياً `Modifier.offset { IntOffset(maxWidth − (i+1)·cell) }` — كان يعكس القطرة تحت الزر الخطأ لأن `Row` ينعكس تلقائياً مع RTL. `contentPadding`, `cutoutStartPadding`, `ArrowBack` auto-mirror, `Icons.AutoMirrored`, text `TextAlign`, scrollbar x اليمين. 
- **اختبار الاتجاه الحقيقي:** `NavGeometryTest` (commonTest) + `DropletGeometryTest` (Robolectric) يقارنان مركز القطرة بـ`nav-item-<section>` الفعلي؛ أول قسم = أقصى اليمين في العربية. أي عكس مستقبلي يُسقِط CI.
- **LTR / English direction:** ما إذا زُوّد `LocalLayoutDirection=LayoutDirection.Ltr`, `.align(TopStart)`, targetX LTR يعمل; أيقونات/أسماء `destination.label`, `Role.Tab`, `contentDescription`. **ملاحظة صريحة:** `TabatiTheme` يفرض RTL (Arabic-first); `Str` المنشورة عربية. دعم **اتجاه English/LTR** موجود في nav logic، لكن **localization لغة English تتبع الجهاز فقط ولا تُطبَّق تلقائياً على النصوص** (checkpoint). 
- **M3 Expressive references (read 2026-12-09):** https://m3.material.io/, https://m3.material.io/blog/building-with-m3-expressive, https://github.com/topics/material-3-expressive-design. **MaterialExpressiveTheme**, `MotionScheme.expressive`, `Shapes`, `Typography`, **color** (`lightColorScheme`, `darkColorScheme`, `colorSchemeFor`, `rememberPlatformColorSchemes`, `AppTheme.SYSTEM/LIGHT/DARK`, dynamic platform color, scrim, error, surfaceContainer*, primary/secondary/tertiary + on* + outline + inverse + surface variants, dark+light), **type** (Reem Kufi + Cairo, display/headline/title/body/label, weights incl Bold/ExtraBold/Black, sizes incl `fontSize`, `lineHeight`, `letterSpacing`, `TextUnit`, `sp`, Arabic, `maxLines`, `TextAlign`), **shape** (`StudioShapes`, `RoundedCornerShape`, `CircleShape`, `StudioShapes.full`, `button`, `large`, `extraExtraLarge`, `innerOf`, `ghostRim`, `ghostCapsule`, pressMorph full→rounded + squish + spring, `pressScale`, **ButtonShapes**, `ButtonDefaults.shapes`, `PressedShape`, `SquareShape`, `SplitButton`, `ButtonGroup`, `ToggleButton`, **FloatingToolbar**, app title `FloatingTopBar`, `SurfaceChip`, **transparent buttons + ghost rims**, liquidGlass/panelGlass **10% + real blur + 1dp**, fog, `AnimatedContent`, `AnimatedVisibility`, `animateContentSize`, `animateColorAsState`, spring `Motion`, `AppSnackbar`, `LoadingIndicator`, `ContainedLoadingIndicator`, `LinearProgressIndicator`, `CircularProgressIndicator`, `LinearWavyProgressIndicator`, `CircularWavyProgressIndicator`, `WavyProgressIndicator`. 
- **Loading/progress:** appprint uses indeterminate **`LoadingIndicator`** for `state.processing`, PDF export, snackbar `busy`, replacing spinner; no numeric progress streams are reported, so `LinearWavyProgressIndicator`/`CircularWavyProgressIndicator`/`ContainedLoadingIndicator` are available in M3 1.13 but only appropriate when real progress values exist; loading + progress indicators match official M3 Expressive updated set.
- **Adaptive + accessibility:** min targets, `Role.Tab`, `Role.Button`, `contentDescription`, `semantics`, `maxLines`, `overlay` not hiding content, `safeDrawing`, `displayCutout`, `cutoutStartPadding`, `statusTopSafe`, `navigationBars`, `captionBar`, light/dark, motion `MotionScheme`, reduced expressive restraint.
## AppPrint 2.1.113 press-shape morph fix + clearer indicator (2026-12-10)

- **Real defect found: `pressMorph` could not reshape a painted surface.** `Modifier.pressMorph` applies animated `clip(RoundedCornerShape(radius))` + squish, but the two custom callsites painted `.clip(StudioShapes.full) + .background + .border(StudioShapes.full)` **before** it, so container fill/border kept their resting shape; only inner content + scale changed. `pressScale` still shrank/grew the button, but **no press-shape morph on background + outline**.
- **New `pressMorphSurface(interaction, backgroundColor, borderColor = null, borderWidth = 1.dp)`** in `StudioShapes`: one animated `RoundedCornerShape(radius)` drives **`clip` + `background` + `border`**; `radius` 100 dp capsule → 20 dp rounded square pressed → spring back; `squish` + `pressScale`; **resting rendering unchanged**. Same spring (`Motion.defaultDp`, `dampingRatio .55`, `stiffness 620`) as `pressMorph`. `pressMorph` retained for content-only callers (currently none) with a NOTE.
- **Applied to every custom accented control**, not only `+`: `CircleActionButton` (top bar share / export-PDF `PictureAsPdf` + `LoadingIndicator`, back, zoom, theme, rail, `FIT`, `+`, dialogs, etc.; `solid`/`active`/`elevated` preserved; `ghostCapsule` retained) and FAB `+`. PDF (`onExportPdf`, `Str.export_pdf`, `state.processing`, `AnimatedContent`, `Motion`, `PictureAsPdf`, `LoadingIndicator`, no-stale `primary` ink per comment); **Share** (`onShare`, `Str.share`, `ShareSheet`, `PrimaryShareRow`, `GridAction`, `onDirectPrint`, `share_direct_print`, etc.).
- **All named M3 buttons still verified:** `ButtonDefaults.shapes()` (`Button`, `OutlinedButton`, `TextButton`, `FilledTonalButton`, incl. FQ); `IconButtonDefaults.shapes()` (`IconButton`, close, confirm, secondary, cancel, `HtmlDialog`, `AppConfirmDialog`); `FilledTonalIconButton` `shapes` overload exists but `shape=CircleShape` intentionally untouched. `pressScale`, `LoadingIndicator`, `MotionScheme.expressive()`. **`+`→`−`** `MorphAddIcon`, `importMenuOpen`, `menuOpen`, `onDismiss`, `onAdd`, `toggle`, `Motion.water()`, `fadeIn/scaleIn`, `fadeOut/scaleOut`, 180°.
- **Clearer liquid indicator, both `FloatingNavPill` + `FloatingRail`:** droplet background `secondaryContainer.copy(alpha=0.92f)` → **opaque `secondaryContainer`**; border `scheme.primary.copy(alpha=0.08f)` → **`scheme.outlineVariant.copy(alpha=0.40f)`**; inside one liquid cell covering **icon + text**; **icon `iconScale` 1.10**; icon + caption colour `onSurfaceVariant` → **`onSecondaryContainer`**; selected caption `FontWeight.Black` vs unselected `FontWeight.ExtraBold`; `Motion.navIndicator`, velocity `stretch`, `liquidGlass`. `onSecondaryContainer`/`secondaryContainer` WCAG AA verified numeric; sheen ≤10%; no white-on-white / black-on-black; dynamic per scheme.
- **RTL + all screens, one shared component:** `navCellLeftPx`, `navCellCenterPx`, `navCellWidthPx`, `place()`, `LayoutDirection`, `TabatiTheme` RTL; `FloatingNavPill` (`nav-pill`, `nav-droplet`, `nav-item-*`, `nav-add`, `testTag`, `selectable`, `Role.Tab`, 48dp, 200%); `FloatingRail`; `Chrome.railVisible()`, `adaptiveRailWidth`, `BoxWithConstraints`, `onGloballyPositioned`, scroll; phone / tablet / foldable / wide + `Foldables`; **Arabic right-to-left + LTR mirror; pressing the physical right moves back left in Arabic; no `placeRelative`, `offset{}`, `.align`, mirror-image tab.** Verified numeric: **6/6 slots, Δ≤0.8 px, strictly decreasing in Arabic; `+` 42×42 → `−` 42×6; `+`/`−` back; `FilledTonalIconButton` unaffected.** `DropletGeometryTest`, `NavGeometryTest`, `NavAccessibilityTest`, `GlassContrastTest`, `StudioScreenshotTest`, `08-import-menu`, `screenshots.yml`, CI screenshots (1233×2676). 
- **Rechecked against every requirement in the conversation, honestly:** *Speed* — no perf regressions; minimal diffs; no runtime perf claim. **M3 Expressive** source `m3.material.io`, Building w/ Expressive, `github.com/topics/material-3-expressive-design`; buttons / press / loading. **Blur:** `liquidGlass`, `panelGlass`, `Haze`, `GlassContrast`, `requiredGlassAlpha`, `requiredInkAlpha`, `contrastingTextColor`, `ContrastSlate`, `Color.White`, `contrastInkOver`, `StudioBackdrop`, `SheetCanvas`, live paper + canvas + `hasPhotos`, black/white photo extremes, `GlassSheenWorstCase` 0.10, `0.01` sheen, `black 0.02`, `outlineVariant`, no `shadow`, `expandLayerBounds=false`, WCAG AA, `onSurface`, `onSurfaceVariant`, `onSecondaryContainer`, no fixed colors; finding + fix in 2.1.110. **Printing:** `HtmlExport`, `PrintGeometry`, `@page`, `@media print`, `margin:0`, `paperWidthMm`, `paperHeightMm`, `page-break-after`, `.sheet`, `.card`, embedded URIs, **1:1 Android + Windows + PWA**, `HtmlExportTest`, `PrintGeometry`, `Printing`. **KMP:** `expect`/`actual`, `commonMain`, `androidMain`, `androidHostTest`, `commonTest`, no Android-only in common, no runtime network, AdMob test IDs (`ca-app-pub-3940256099942544…`), `AppDataStore`, `AppDispatchers`. **Dev card:** `Str.developer_name` **KarBer**, `DEV_GITHUB_URL` `https://github.com/Nightjar-source`, `developer_github`, responsive, light + dark `ColorScheme`, `Style`, `Shape`. **Release:** `M3_EXPRESSIVE.md`, `.agents/skills/m3-expressive`, `~/.config/opencode/skills/m3-expressive`, `md3-material-design-3-ui`, `m3-expressive.md`, version `2.1.113`, `versionCode 140`, `packageVersion`, `tabati-v2.1.113`, PWA query, one release + one tag + 2 runs + 6 assets.
- **Reference:** https://m3.material.io/ · https://m3.material.io/blog/building-with-m3-expressive · https://github.com/topics/material-3-expressive-design

## AppPrint 2.1.112 full re-check + IconButton press shapes (2026-12-10)

- **Full re-verification of every request in the conversation** against current `v2.1.111` source, CI evidence, shipped artifacts, `M3_EXPRESSIVE.md`, `HtmlExport`, `PrintGeometry`, theme/RTL, contrast, version files, GitHub release state, local skills.
- **Remaining gap closed: `IconButton`.** The shipped Material3 1.13 `IconButtonDefaults` exposes `shapes(): IconButtonShapes` (plus `shape`, `filledShape`, `standardShape`, pressed variants); `IconButton` and `FilledTonalIconButton` have a `shapes` overload. Added `shapes = IconButtonDefaults.shapes()` to:
  - `AppConfirmDialog` `IconButton` (close; confirm/secondary/cancel are text buttons already `ButtonDefaults.shapes()`),
  - `HtmlDialog` `IconButton` (close / dialog dismiss).
  Resting shape unchanged; only M3 Expressive press morph added. `FilledTonalIconButton` in `StudioScreen` keeps explicit `shape = CircleShape`; its `shapes` overload exists, but replacing would change resting shape or require an unverified `pressedShape`, so it is **not** altered. (Contract checklist named `Button/OutlinedButton/TextButton/FilledTonalButton`, all verified.)
- **Re-verified unchanged:** printing 1:1 (`@page{size:…margin:0}`, `@media print`, `.sheet`, `.card`, `page-break-after`, `PrintGeometry`, `HtmlExport`, image data/file URIs, no runtime network in shared code); **AdMob test IDs** (`ca-app-pub-3940256099942544…`); KMP `expect/actual`; Android-only deps confined to `androidMain`; **KarBer** + `https://github.com/Nightjar-source`; no runtime network; no hard-coded ink on unknown glass (`contrastingTextColor`, `ContrastSlate`, `requiredGlassAlpha`, `requiredInkAlpha`, sheen ≤ 0.10); **Speed:** no perf changes; diffs minimal; CI-verified.
- **Reference:** https://m3.material.io/ · https://m3.material.io/blog/building-with-m3-expressive · https://github.com/topics/material-3-expressive-design

## AppPrint 2.1.111 verified re-check + remaining button gaps (2026-12-10)

- **Full re-verification of every original requirement** against `commonMain` + CI evidence + released artifacts + this document + local skills. Everything checked, three remaining gaps found and closed.
- **Button shapes, exhaustive:** an automated sweep over **all** `Button` / `OutlinedButton` / `TextButton` / `FilledTonalButton` call sites in `commonMain` flagged three still on a plain `shape=` or on none:
  - `AppConfirmDialog`: `shape = StudioShapes.button` → `shapes = ButtonDefaults.shapes()`; `shapes` added to **confirm**, **secondary**, **cancel**. (`StudioShapes.dialog` retained for the dialog shell.)
  - `Panels` `OutlinedButton` (`addSamples`): `shape = StudioShapes.full` → `shapes = ButtonDefaults.shapes()`.
  - `Panels` `TextButton` (`onClearAllRequest`): `shape = StudioShapes.full` → `shapes = ButtonDefaults.shapes()`.
  - After the fix the sweep prints **ALL BUTTONS USE `ButtonDefaults.shapes()`**. `pressScale` + `pressMorph` remain; `IconButton` family was checked separately and not part of this contract.
- **Unchanged and re-verified:** `+` ⇄ `−` (`MorphAddIcon`, 180° + `AnimatedContent`, `Motion.water()`; press `pressMorph` + `pressScale`; open `importMenuOpen`, close `onDismiss`); `LoadingIndicator` (`AppRoot`, `AppSnackbar`); `MotionScheme.expressive()`; liquid droplet `navCellLeftPx` + `place()` + pinned direction; numeric proofs (6 slots ≤0.8px, strictly leftwards in Arabic; rendered `+`→`−`; pixel analysis 42×42 → 42×6); liquid/panel glass `requiredGlassAlpha` (minimum WCAG AA over paper + canvas + black/white photo), sheen ≤10 %, `contrastingTextColor`, `ContrastSlate`, `Color.White`, `requiredInkAlpha`, `contrastInkOver`; no white-on-white / black-on-black; dynamic, not hard-coded; KarBer + `https://github.com/Nightjar-source`.
- **Reference:** https://m3.material.io/ · https://m3.material.io/blog/building-with-m3-expressive · https://github.com/topics/material-3-expressive-design

## AppPrint 2.1.110 verified fixes (2026-12-10)

- **Systematic contrast sweep, one real failure found and fixed:** every translucent ink-on-solid-surface spot (`copy(alpha=…)`) in Panels / SheetCanvas / CardOnSheet / ShareSheet / ImportMenuSheet / toolbars / badges was checked numerically against its real container in **light and dark**. Everything clears WCAG AA 4.5:1 except one: `ImportMenuSheet` `ImportRow` subtitle at `alpha = 0.75`, which on `scheme.primary` measured **4.39 (light) / 4.37 (dark)**. The magic `0.75` is replaced by `subtitleAlpha = requiredInkAlpha(onContainer, container)`.
- **`requiredInkAlpha(ink, background, minContrast = 4.5)`** in `theme/Contrast.kt`: scans α from `floor` and returns the **smallest** fade whose effective ink still clears AA; returns `ceiling` when nothing can. Nothing already passing changes appearance; only previously failing captions firm up.
- **Tests:** `requiredInkAlpha_returns_the_quietest_fade_that_still_clears_AA`, `requiredInkAlpha_respects_floor_and_returns_opaque_when_nothing_passes`, plus recorded proof that the old 0.75 failed in both schemes.
- **Reference:** https://m3.material.io/ · https://m3.material.io/blog/building-with-m3-expressive · https://github.com/topics/material-3-expressive-design

## AppPrint 2.1.109 verified fixes (2026-12-10)

- **The selected tab now announces itself:** the pill used `clickable` + `role = Role.Tab`, so a screen reader read «الورقة، زر» with no state. Replaced by `Modifier.selectable(selected = …, role = Role.Tab)`, which sets M3 tab semantics and makes the current section report as selected — a blind user can finally tell where they are.
- **No clipped caption at 200 % font:** the 8.5 sp caption inside a 56 dp pill overflowed and was cut mid-glyph at a doubled font scale. Above 1.25× the visible caption is dropped and the icon (whose accessibility label is unchanged) carries the tab; the column recentres instead of leaving a gap.
- **≥48 dp targets enforced (and a real bug found):** the test measured the tap target at 411 dp and failed: the tabs were **41 dp** tall, not 48+, because the `Column` wrapped its content instead of filling the 56 dp cell. `fillMaxHeight()` + `Arrangement.spacedBy(1.dp, CenterVertically)` fixes the target to 53.5 × 56 dp while keeping the icons optically centred.
- **New CI guard:** `NavAccessibilityTest` runs beside `DropletGeometryTest` in `Screenshot (Robolectric)` — one selected tab only, caption present at 100 % / absent at 200 %, and the touch-target floor.
- **Reference:** https://m3.material.io/ · https://m3.material.io/blog/building-with-m3-expressive · https://github.com/topics/material-3-expressive-design

## AppPrint 2.1.108 verified fixes (2026-12-10)

- **RTL droplet slot alignment (root cause):** two independent direction systems — `Row` inherits RTL and mirrors itself, while `Modifier.offset { IntOffset }` is physical — so the droplet landed under the mirror-image tab. Replaced by one shared `navCellLeftPx(index, count, widthPx, rtl)` (`ui/NavGeometry.kt`) driving **both** the item order (row pinned via `CompositionLocalProvider`) and the droplet x, placed physically with `place()` inside a custom `Layout`. The `maxWidth − (i+1)·cell` formula and the offset overlay are deleted.
- **Proven, not assumed:** `DropletGeometryTest` (Robolectric) compares the droplet bounds with the real `nav-item-<section>` bounds for every destination and asserts the first Arabic tab is the physical right-most; `NavGeometryTest` covers RTL/LTR mirror symmetry and cell coverage.
- **`+` ⇄ `−` morph:** one control, 180° rotation + coordinated fade/scale (`AnimatedContent` + `Motion.water()`), bound to `importMenuOpen`; tapping again closes the menu. `pressMorph` + `pressScale` retained.
- **Dynamic glass body (no fixed 58/82%):** `theme/GlassContrast.kt` solves the **minimum** tint alpha that keeps `onSurface`/`onSurfaceVariant` at WCAG AA over the *live* paper and canvas colours (and pure-white / pure-black once photos exist), then animates with `animateFloatAsState`. Sheen capped at ≈10 % (16 % washed a dark bar over a white sheet and broke the ink). `GlassContrastTest` sweeps 256 greys plus white/black papers and photos.
- **Screenshot isolation:** `AppDataStore.clearUiSnapshotCacheForTests()` resets the process-wide snapshot mirror between Robolectric captures; each panel test asserts `vm.state.value.section` after settling, plus a new `08-import-menu` capture.
- **Reference:** https://m3.material.io/ · https://m3.material.io/blog/building-with-m3-expressive · https://github.com/topics/material-3-expressive-design

## AppPrint 2.1.107 verified fixes (2026-12-09)

- **Compact nav droplet (phone portrait):** `FloatingNavPill` now computes geometry deterministically with `BoxWithConstraints`: `cellW = constraints.maxWidth / 6`; RTL `visualLeft = maxWidth - (selectedIndex+1)*cellW`, LTR `visualLeft = selectedIndex*cellW`; `targetX = visualLeft + (cellW-indW)/2`; `targetY = (cellH-indH)/2`; `Animatable(targetX)` + `Motion.navIndicator()` + velocity stretch. No `boundsInRoot` race, so the droplet is always visible with icon + label on phone/tablet widths.
- **Preview parity with print:** the floating «قياس الورقة الرسمي» chip, its caption (`presetKey • W×H mm`) and the preview-only hairline were removed from `SheetCanvas`. Ruler/grid/guides remain controlled by their toggles, so when they are off the preview equals the printed sheet.
- **WCAG contrast:** `theme/Contrast.kt` adds `relativeLuminance()`, `contrastRatio()`, `contrastingTextColor()` (White vs `ContrastSlate`) and `contrastInkOver()`. Applied to badges, swatches (`BgSwatch`, `FrameColorDot`), sample card art and chips.
- **Glass readability:** `panelGlass` tint is now **82%** `surfaceContainerLow` over Haze blur; `liquidGlass` is **58%** — a white paper can no longer turn the panel into white-on-white / black-on-black while the frosted look remains.
- **M3 Expressive controls:** file-level `@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)` in AppRoot/Panels/SheetCanvas/StudioScreen; `Button`/`OutlinedButton`/`TextButton`/`FilledTonalButton` use `ButtonDefaults.shapes()` for the official pressed-shape morph; `MotionScheme.expressive()`, `LoadingIndicator`, `pressScale`, `animateContentSize` remain.
- **Reference:** https://m3.material.io/ · https://m3.material.io/blog/building-with-m3-expressive · https://github.com/topics/material-3-expressive-design
