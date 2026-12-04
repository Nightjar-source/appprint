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
- زر «قياس الورقة الرسمي» يقع في الفراغ بين الشريط العلوي والورقة (فوق الورقة دائماً)، ويتبع إزاحة الورقة أفقياً.
- شريط التمرير الذكي: تدرّج `primary → primaryContainer`، يتسع عند السحب (4 → 7.6dp)، مسار 1dp شفاف، ويختفي بعد 1.2s.

## الحركة والانتقالات

- `MotionScheme.expressive()` في الثيم.
- `Motion.waterSize()` / `waterOffset()` لانتقالات الحاويات.
- `SectionHost` يستخدم `AnimatedContent` مع `SizeTransform` حتى يتوسّع/ينكمش محتوى النافذة بسلاسة بين الأقسام.
- مؤشر التنقل (سفلي وجانبي) **قطرة سائل تملأ كامل خلية الأيقونة/الميزة** (تُقاس من `boundsInRoot()`)، وتتحرك بنابض `navIndicator()` مع استطادة سائلة أثناء الانتقال، بلا انعكاس RTL ولا طرح مزدوج للتمرير — في الهاتف والشاشات الكبيرة.
- الشريط الجانبي: ارتفاع حسب المحتوى بحد أقصى 75% من الشاشة.

## الطباعة 1:1

`HtmlExport` + `PrintGeometry` + `object-fit:cover` + `@page` تعمل على Android وWindows وPWA. اختبارات `InvariantsTest` و`PrintExportTest` في `jvmTest` تضمن بلا تشويه/قص/تداخل.
