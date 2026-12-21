# Khaled MK Coloring

تطبيق أندرويد خفيف لتلوين الأطفال باللمس، مبني بـ Kotlin + Jetpack Compose، ويعمل بدون خدمات Google.

## الخصائص

- لوحة تلوين باللمس (فرشاة، ممحاة، ألوان، تراجع/إعادة، مسح).
- استيراد الصور وملفات PDF عبر Android SAF، وتحويل صفحات PDF إلى لوحات تلوين عبر PdfRenderer المدمج.
- حفظ اللوحة محليًا.
- زر قفل الطفل (Screen Pinning / Lock Task) مع خروج البالغ.
- لا Firebase ولا Play Services.

## البناء

```bash
export ANDROID_HOME=$HOME/.local/opt/android-sdk
./gradlew assembleDebug
```
