# Khaled MK Coloring

تطبيق أندرويد خفيف لتلوين الأطفال باللمس، مبني بـ Kotlin + Jetpack Compose، ويعمل بدون خدمات Google.

## الخصائص

- لوحة تلوين باللمس (فرشاة، ممحاة، ألوان، تراجع/إعادة، مسح).
- استيراد الصور وملفات PDF عبر Android SAF، وتحويل صفحات PDF إلى لوحات تلوين عبر PdfRenderer المدمج.
- حفظ اللوحة محليًا في مساحة التطبيق.
- زر «قفل الطفل» يفعّل Screen Pinning / Lock Task متى دعم الجهاز ذلك، مع زر «خروج البالغ».
- لا Firebase ولا Play Services.

## البناء

export ANDROID_HOME=~/.local/opt/android-sdk
export ANDROID_NDK_HOME=~/.local/opt/android-ndk
./gradlew assembleDebug

يُنتج app/build/outputs/apk/debug/app-debug.apk.

## التوافق مع HarmonyOS 2.0.0

HarmonyOS 2.0.0 يعمل بطبقة توافق Android مبنية على AOSP، ويقبل تثبيت ملفات APK، لذلك هذا التطبيق مناسب له. الإصدار لا يتضمن خدمات Google، والتطبيق لا يحتاجها.

## التثبيت على التابلت

adb install -r app/build/outputs/apk/debug/app-debug.apk

إن رفض التابلت التثبيت عبر USB، انقل APK إلى التابلت وافتحه من مدير الملفات وفعّل خيار تثبيت التطبيقات من مصادر غير رسمية في الإعدادات.

## القفل

زر «قفل الطفل» يستدعي startLockTask(). على الأجهزة التي لا تسمح بتفعيله لتطبيق غير مالك للجهاز، يعمل التطبيق في وضع ملء الشاشة ويمكن تفعيل تثبيت الشاشة من إعدادات النظام. زر «خروج البالغ» يستدعي stopLockTask().

## ملاحظة البناء

gradlew يحمّل Gradle 8.9 تلقائيًا إذا لم يكن مثبتًا؛ لا يحتاج ملف gradle-wrapper.jar.

## الترخيص

MIT
