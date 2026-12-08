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
