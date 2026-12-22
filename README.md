# Khaled MK Coloring — تلوين خالد (v3.0.0)

تطبيق أندرويد خفيف لتلوين الأطفال باللمس، مبني بـ Kotlin + Jetpack Compose، بواجهة عربية RTL، ويعمل بدون خدمات Google ولا يطلب أي صلاحية من المستخدم (لا إنترنت ولا تخزين).

## الخصائص

- **تلوين باللمس**: 3 أدوات (فرشاة، دلو، ممحاة)، و3 أحجام للفرشاة (8/16/28 بكسل-صفحة)، و12 لونًا في شريطين أسفل الشاشة.
- **الدلو**: نقرة واحدة تملأ المنطقة المغلقة تحت الإصبع (`FloodFill.kt`، خوارزمية scanline) دون عبور الخطوط أو التلوين السابق؛ السحب بالدلو يُتجاهل، والملء يُسجَّل في التراجع.
- **شاشة رئيسية**: تلوين جاهز / رسم حر / صورة من الجهاز / رسوماتي، بأيقونات vector مدمجة بدل الإيموجي.
- **صفحات جاهزة**: 72 صفحة مصنفة:
  - 24 صفحة مرسومة بكود `StarterPages.kt` (fallback دائم)،
  - 48 صفحة من مكتبة CC0 (16 حيوان، 12 ديناصور، 20 مركبة/طبيعة/أشكال) في `assets/pages/`.
- **صورة ← خطوط تلوين**: الصور الفردية المستوردة تمر عبر Sobel (`LineArt.kt`) فتُصبح خطوطًا سوداء على أبيض 720×960 قابلة للتلوين بالدلو؛ صفحات PDF تُعرض كما هي.
- **رسم حر**: صفحة بيضاء للرسم والتلوين.
- **رسوماتي**: حفظ الرسومات محليًا وإعادة فتحها.
- **استيراد صور وPDF**: عبر منتقي ملفات النظام (SAF) بدون أي صلاحية تخزين؛ صفحات PDF عبر `PdfRenderer` المدمج (حتى 8 صفحات، حد أقصى 1400px للصفحة).
- **تنقل بين الصفحات**: كل صفحة تحتفظ بتلوينها عند الانتقال.
- **تراجع/إعادة**: حتى 6 خطوات، مع مسح فوري.
- **حفظ اللوحة**: على Android 10+ تُحفظ PNG في `Pictures/KhaledMKColoring` وتظهر في المعرض؛ على الإصدارات الأقدم داخل مجلد التطبيق.
- **قفل الطفل**: زر «قفل» يفعّل Screen Pinning عبر `startLockTask()`، وتُعطَّل كل أزرار التحرير أثناء القفل. الخروج يتطلب ضغطًا مطولًا 3 ثوانٍ على «خروج البالغ».
- **شاشة تبقى مضاءة** أثناء التلوين (`FLAG_KEEP_SCREEN_ON`).
- **بدون إنترنت وبدون تتبّع**: لا Firebase، لا Play Services، ولا صلاحيات يطلبها التطبيق من المستخدم.

## مكتبة الصفحات (48 صفحة CC0)

- المصدر: [Openclipart](https://openclipart.org/) برخصة CC0 1.0 (محتوى ملك عام).
- `art/pages/manifest.csv`: 48 صفًا — `id,folder,title_ar,source_url,license,author` (المؤلف مأخوذ من صفحة العمل الأصلية).
- `art/pages/LICENSES.md`: جدول التراخيص الكامل، و`art/pages/contact_sheet.png`: ورقة معاينة لكل الصفحات.
- `scripts/build_pages.py`: ينزّل SVG إن لم يكن في `art/pages/svg/` (مستبعد من git)، يحوّله بـ `rsvg-convert` بهامش 28px إلى PNG رمادي 720×960، يتحقق (أبيض ≥ 60%، حبر ≥ 0.5%) ويكتب الأصول إلى `app/src/main/assets/pages/<folder>/<id>.png` مع `index.csv` وجدول التراخيص وورقة المعاينة.
- **التخزين في git**: الصور الثنائية محفوظة كنص base64 في `art/pages/png_b64/<folder>/<id>.png.b64` (48 ملفًا)؛ مهمة Gradle `decodePageAssets` تفكّها إلى `app/build/generated/pages-assets/pages/` وتضيفها إلى assets قبل كل بناء، فلا يحتاج البناء من نسخة جديدة إلى `rsvg-convert` ولا إنترنت. ملفات `assets/pages/*/*.png` و`art/pages/contact_sheet.png` مولّدة ومستبعدة من git، و`--check` يستعيد أي PNG محلي ناقص من نسخته النصية.

```bash
python3 scripts/build_pages.py           # بناء الصفحات (يحتاج rsvg-convert وPillow)
python3 scripts/build_pages.py --check   # التحقق فقط: OK: 48 pages (animals=16, dinosaurs=12, shapes=20)
```

## التوافق

- **Android**: من 7.0 (API 24) حتى Android 15 (API 35)، بما في ذلك Android 12 (API 31/32).
- **HarmonyOS 2.0.0**: يشغّل ملفات APK عبر طبقة توافق AOSP، والتطبيق لا يحتاج خدمات Google.
- **الأجهزة**: هواتف وتابلتات، يدعم الاتجاهين. التطبيق يمنع إعادة إنشاء الشاشة عند الدوران حتى لا يضيع الرسم.

## البناء

يتطلب JDK 17 و Android SDK (platform 35 و build-tools 35.0.0). المشروع لا يحتاج NDK.

```bash
export ANDROID_HOME=$HOME/.local/opt/android-sdk
chmod +x gradlew   # بعد الاستنساخ من GitHub قد يفقد الملف بت التنفيذ
./gradlew assembleRelease
```

مهمة `decodePageAssets` تعمل تلقائيًا قبل البناء وتفكّ `art/pages/png_b64/` إلى `app/build/generated/pages-assets/pages/` (48 صورة)، فلا تحتاج إلى `rsvg-convert` ولا إنترنت لبناء نسخة من المستودع.

الناتج: `app/build/outputs/apk/release/app-release.apk` (نحو 2.96 MB مع مكتبة الصفحات).

لبناء نسخة التطوير:

```bash
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # FloodFillTest + LineArtTest + PageFitTest
./gradlew lintDebug            # فحص Android Lint
```

ملاحظة: `gradlew` يحمّل Gradle 8.9 تلقائيًا إذا لم يكن مثبتًا، ولا يعتمد على `gradle-wrapper.jar`.

نسخة release موقّعة بمفتاح debug للتركيب المباشر (sideload) على الجهاز. للنشر على متجر استبدل التوقيع بمفتاح خاص بك.

## التثبيت على التابلت

عبر USB:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

أو انقل ملف APK إلى التابلت، وافتحه من مدير الملفات، واسمح بتثبيت التطبيقات من مصادر غير رسمية عند الطلب.

## القفل

- اضغط «قفل»؛ سيطلب النظام تأكيد تثبيت الشاشة (Screen Pinning) في المرة الأولى («App is pinned → GOT IT»).
- بعد التفعيل يختفي زر الخروج العادي، ويظهر «خروج البالغ» الذي يحتاج ضغطًا مطولًا 3 ثوانٍ.
- زر الرجوع يُعطَّل أثناء القفل.
- إن رفض الجهاز أو النظام تثبيت الشاشة لتطبيق غير مالك للجهاز، تظهر رسالة «تعذّر تفعيل القفل على هذا الجهاز».

## البنية

```
app/src/main/java/com/khaledmk/coloring/
  MainActivity.kt              التنقل بين الشاشات والقفل
  data/FloodFill.kt            الدلو (fillPixels نقية + حدود السطوع/التلوين)
  data/LineArt.kt              sobelEdges نقية + toLineArt للصور المستوردة
  data/ImportRepository.kt     استيراد الصور/PDF والحفظ في المعرض
  data/PageStore.kt            إنشاء طبقة الرسم ودمج الصفحة
  data/StarterPages.kt         24 صفحة بكود + قراءة مكتبة assets/pages
  data/DrawingsStore.kt        حفظ «رسوماتي»
  ui/ColoringScreen.kt         شاشة التلوين والأدوات والتراجع والحفظ
  ui/DrawingCanvas.kt          الرسم باللمس ونقرة الدلو
  ui/PageFit.kt                حساب ملاءمة الصفحة داخل الشاشة
  ui/Controls.kt               12 لونًا، الأدوات، الأحجام، أزرار vector
  ui/AppIcons.kt               أيقونات Material (Apache-2.0) مدمجة path data
  ui/Screens.kt                الرئيسية، المعرض، رسوماتي، بوابة الأهل
app/src/main/assets/pages/     48 صفحة PNG + index.csv
art/pages/                     manifest.csv, LICENSES.md, png_b64/ (48)، contact_sheet.png (مولّد)
scripts/build_pages.py         بناء/فحص مكتبة الصفحات
app/src/test/.../              FloodFillTest (6) + LineArtTest (5) + PageFitTest (4)
```

## حالة التحقق

- `assembleRelease` و`assembleDebug`: ناجحان. APK الإصدار 3.0.0 بحجم 2,959,247 بايت.
- `lintDebug`: 0 أخطاء، 5 تحذيرات.
- `testDebugUnitTest`: 15 اختبارًا ناجحًا (FloodFill 6، LineArt 5، PageFit 4).
- `python3 scripts/build_pages.py --check`: `OK: 48 pages (animals=16, dinosaurs=12, shapes=20); assets, base64 copies, index, licences and contact sheet valid`.
- اختبار على محاكي Android 12 (API 31) ببناء release:
  - الرئيسية ← فئة (26/18/28 = 72 صفحة) ← صفحة من الكود وصفحة من المكتبة (بومة) ← دلو يملأ البطن دون تجاوز الخطوط ← تراجع ← حفظ ← رسوماتي.
  - استيراد صورة → تحويلها إلى خطوط تلوين (Sobel).
  - القفل: `mLockTaskModeState=PINNED`، زر HOME لا يخرج، وضغط مطول 3 ثوانٍ على «خروج البالغ» يعيد `NONE`.
- **لم يُختبر على جهاز حقيقي**: التشغيل على Huawei MatePad Pro (MRX-W09) يحتاج تجربة يدوية.

## الترخيص

MIT. أيقونات الواجهة من Google Material Icons (Apache-2.0). صفحات المكتبة من Openclipart (CC0-1.0) كما في `art/pages/LICENSES.md`.
