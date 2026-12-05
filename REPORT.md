# گزارش تحویل WordPath

تاریخ ساخت: ۵ دسامبر ۲۰۲۶

## ۱. خروجی‌ها

| خروجی | مسیر |
|---|---|
| فایل نصب APK | [`releases/WordPath-1.0.0-debug.apk`](releases/WordPath-1.0.0-debug.apk) |
| SHA-256 | `6c138eaf74657b27e247d82b07cf8219e100db4393a609072a4d8af2b1bd9348` |
| خروجی Gradle | `app/build/outputs/apk/debug/app-debug.apk` |
| کد منبع | `app/src/main/java/ir/wordpath/app/` |
| دیکشنری | `app/src/main/assets/dictionary.db` |
| مستندات | `README.md` |
| مجوزها و منابع | `THIRD_PARTY_NOTICES.md` و `LICENSES/` |
| CI | `.github/workflows/build-apk.yml` |

- بسته: `ir.wordpath.app.debug`
- نسخه: `1.0.0-debug` (versionCode 1)
- minSdk 26 / targetSdk 35
- امضا: کلید debug استاندارد اندروید؛ فقط برای نصب مستقیم و تست، نه انتشار در Google Play.
- حجم APK: ۹۲٬۵۹۶٬۴۱۶ بایت (حدود ۸۸٫۳ MiB).
- مجوزهای نهایی APK: `POST_NOTIFICATIONS`، `RECEIVE_BOOT_COMPLETED`، `WAKE_LOCK`، `FOREGROUND_SERVICE` و مجوز داخلی broadcast. **`INTERNET` و `ACCESS_NETWORK_STATE` وجود ندارند.**

## ۲. قابلیت‌های تحویل‌شده

| درخواست | وضعیت | توضیح |
|---|---|---|
| اندروید بومی Kotlin/Compose/Material 3 | ✅ | Compose BOM 2024.12.01، Room، DataStore، WorkManager |
| کاملاً آفلاین و بدون حساب | ✅ | مجوز اینترنت از manifest نهایی حذف شده است |
| دیکشنری داخلی ≥ ۱۰٬۰۰۰ کلمه | ✅ | ۳۱٬۹۹۷ مدخل، ۷۴٬۸۶۰ sense، ۶۲٬۹۶۴ ترجمه، ۱۳٬۱۰۳ IPA |
| داده با مجوز معتبر | ✅ | ویکی‌واژه CC BY-SA 4.0، CMUdict، FrequencyWords MIT، Tatoeba CC BY 2.0 FR |
| جست‌وجو، پیشنهاد، شکل پایه | ✅ | FTS + `englishWordCandidates` |
| افزودن با تایپ/Paste/Share/Process Text/چند کلمه | ✅ | `MainActivity` و `AddWordScreen` |
| صفحه‌ی کلمه با معانی جدا، POS، مثال، مترادف/متضاد، فرم‌ها | ✅ | `WordDetailScreen` |
| IPA و تلفظ US/UK آفلاین | ✅ / محدود | TTS اندروید + بررسی صدای آفلاین؛ نیازمند بسته‌ی صوتی دستگاه |
| CEFR و collocations | ⚠️ موجود نیست | منبع مجاز موجود نبود؛ رابط صریح «موجود نیست» نشان می‌دهد |
| SM-2، مرور روزانه، آمار، هدف، یادآوری | ✅ | `SpacedRepetition`، `ReminderWorker`، `ProgressScreen` |
| هشت نوع تمرین | ✅ | `ExerciseGenerator` و `PracticeScreen` |
| متن‌خوانی با لمس کلمه | ✅ | `ReadingScreen` |
| OCR آفلاین | ✅ | ML Kit bundled Latin |
| دستیار آفلاین | ✅ | قالبی/داده‌محور، بدون مدل زبانی و بدون ارسال داده |
| پوشه، علاقه‌مندی، ویرایش/حذف | ✅ | Room + UI |
| پشتیبان JSON، بازیابی، CSV | ✅ | SAF + `BackupRepository` |
| تم روشن/تاریک، فونت وزیرمتن، RTL، ۵ تب | ✅ | `Theme.kt`، `WordPathNav.kt` |
| تست واحد و UI | ✅ | ۱۹ تست JVM، همه موفق |
| GitHub Actions | ✅ | تست + ساخت APK و آپلود artifact |

## ۳. گزارش تست‌ها

فرمان اجرا:

```bash
JAVA_HOME=/tmp/tools/jdk ANDROID_HOME=/tmp/tools/sdk ./gradlew :app:testDebugUnitTest --no-daemon
```

نتیجه: **BUILD SUCCESSFUL — ۱۹ تست، ۰ خطا، ۰ شکست**

| کلاس تست | تعداد | چه چیزی بررسی شد |
|---|---|---|
| `SpacedRepetitionTest` | ۵ | فاصله‌ی اول/دوم/سوم، وضعیت‌ها، ریست پس از پاسخ غلط، کف ease=1.3، نگاشت کیفیت |
| `ExerciseGeneratorTest` | ۴ | دسترس‌پذیری هر ۸ نوع، صحت گزینه‌ها و ایندکس پاسخ، پاسخ تایپی املاء، نبود داده‌ی جعلی |
| `DictionaryAssetTest` | ۵ | `PRAGMA integrity_check`، ≥۱۰٬۰۰۰ مدخل، ترجمه برای همه‌ی مدخل‌ها، IPA، FTS، مثال Tatoeba، نبود sense یتیم |
| `TextUtilsTest` | ۳ | نرمال‌سازی، `studies→study`، `running→run`، توکن‌سازی |
| `TagPillUiTest` | ۲ | رندر و کلیک Compose با Robolectric (`@Config(sdk=34)`) |

اعتبارسنجی‌های ساخت و APK:

- `:app:assembleDebug` → **BUILD SUCCESSFUL**
- `apksigner verify` → امضای معتبر debug، یک signer
- `aapt2 dump permissions` → نبود `INTERNET`
- `aapt dump badging` → `sdkVersion:26`، `targetSdkVersion:35`، برچسب `WordPath`
- وجود `assets/dictionary.db` و مدل bundled OCR در APK
- SHA-256 فایل APK محاسبه و در `releases/WordPath-1.0.0-debug.apk.sha256` ثبت شد

### آنچه اجرا نشد

- نصب و اجرای APK روی گوشی/شبیه‌ساز انجام نشد؛ این محیط KVM/دستگاه اندروید ندارد. بنابراین رفتار بصری صفحه‌ها، پخش واقعی TTS، OCR با دوربین و اعلان یادآوری روی دستگاه **دیده نشده‌اند**.
- تست instrumentation (`connectedAndroidTest`) اجرا نشد؛ تست‌های UI موجود با Robolectric روی JVM اجرا شدند.
- GitHub Actions با موفقیت اجرا شد: [run 47552000117](https://github.com/alieyalie9-star/Hk/actions/runs/47552000117) روی commit `27c9126`؛ همه‌ی stepها از جمله تست‌ها، ساخت APK و آپلود artifact موفق بودند.

## ۴. داده و مجوز

- `dictionary.db` اثری مشتق از ویکی‌واژه است و تحت CC BY-SA 4.0 منتشر می‌شود.
- ترجمه‌های فارسی از داده‌ی مشتق ویکی‌واژه (`hudaiapa88/dict`) می‌آیند؛ ممکن است شامل معانی قدیمی/محاوره‌ای باشند.
- مثال‌های دارای ترجمه از Tatoeba (CC BY 2.0 FR) هستند و منبعشان در برنامه نمایش داده می‌شود.
- فونت Vazirmatn تحت OFL 1.1 است.
- متن کامل مجوزها در `LICENSES/` موجود است.

## ۵. موارد ناتمام / محدودیت‌ها

1. **بسته‌ی صوتی TTS** بخشی از اپ نیست؛ اگر دستگاه صدای آفلاین نداشته باشد تلفظ پخش نمی‌شود. اپ وضعیت را بررسی و راهنمایی می‌کند.
2. **CEFR و collocations** داده‌ی مجاز نداشتند و عمداً جعل نشده‌اند؛ در رابط «موجود نیست» نمایش داده می‌شود.
3. **آزمون روی دستگاه واقعی** انجام نشده است؛ پیش از انتشار عمومی باید روی چند گوشی (اندروید ۸ تا ۱۵) نصب و مسیرهای اصلی بررسی شوند.
4. **APK دیباگ** است؛ برای انتشار به کلید release و تنظیم signingConfig نیاز است.
5. **OCR** فقط لاتین است (مدل bundled لاتین ML Kit).
6. **دستیار** مدل زبانی نیست؛ پاسخ‌های قالبی مبتنی بر دیکشنری است.
7. CI در commit `27c9126` موفق بود. APK در artifact با نام `wordpath-debug-apk` قابل دانلود است. (GitHub برای فایل ۸۸ مگابایتی APK هشدار «بزرگ‌تر از ۵۰ مگابایت» می‌دهد، اما فایل پذیرفته و push شد.)
