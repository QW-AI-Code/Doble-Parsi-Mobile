<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="96" height="96" alt="Doble Parsi" />

# دوبله پارسی — Doble Parsi V1.3.0

**دوبلهٔ زندهٔ هر صدایی که روی گوشی پخش می‌شود، با هوش مصنوعی + خروجی صوتی و زیرنویس**
_AI live dubbing for any audio playing on your Android phone, with audio and subtitle output_

Android 10+ (API 29) · Kotlin + Jetpack Compose · فارسی / English

پورت اندرویدی افزونهٔ کروم **دوبله پارسی** — ساخته‌شده توسط **[QW-AI-Code](https://github.com/QW-AI-Code)**

[دانلود APK از ریلیزها / Download the APK](../../releases/latest)

</div>

---

<div dir="rtl">

## فارسی

### چه می‌کند
افزونهٔ کروم فقط صدای تب مرورگر را می‌گرفت و روی موبایل کار نمی‌کرد. این اپ همان
موتور دوبله را با APIهای بومی اندروید اجرا می‌کند: صدای **هر اپی** که روی گوشی پخش
می‌شود (یوتیوب، تلگرام، اینستاگرام، مرورگر، پادکست، هر پلیری) را با
`MediaProjection` می‌گیرد، به `gemini-3.5-live-translate-preview` می‌فرستد و همان
لحظه دوبله را پخش می‌کند. مدل خودش **صدای گویندهٔ اصلی را تقلید می‌کند**؛ هیچ
«انتخاب صدا»یی لازم نیست.

در پایان هر جلسه، خروجی‌ها **هم‌نام خودِ ویدئو** ذخیره می‌شوند:

```
Download/Doble Parsi/<نام ویدئو>/
├── <نام ویدئو>.m4a            صدای دوبله (یا میکس دوبله و صدای اصلی)
├── <نام ویدئو>.srt            زیرنویس دوبله
└── <نام ویدئو>.original.srt   زیرنویس زبان مبدأ (اختیاری)
```

### نصب
۱. از بخش **[Releases](../../releases/latest)** فایل APK را بگیر. **یک فایل** هست:

| فایل | برای چه گوشی‌ای |
|---|---|
| `DobleParsi-1.3.0-universal.apk` | همهٔ گوشی‌های اندروید ۱۰ و بالاتر (هر معماری: arm64-v8a، armeabi-v7a، x86_64) |

> **چرا دیگر سه فایل نیست؟** در ریلیزهای قبلی هر سه APK دقیقاً ۴۱٫۸ مگابایت بودند.
> دلیلش باگ نبود، بی‌فایده بودن تفکیک ABI بود: این اپ **هیچ کتابخانهٔ بومی (`.so`)**
> ندارد (کاتلین + Compose + OkHttp و انکودر AAC خودِ اندروید). تفکیک ABI فقط پوشهٔ
> `lib/<abi>` را جدا می‌کند و وقتی چیزی برای جدا کردن نیست، هر سه فایل کپی بایت‌به‌بایت
> نسخهٔ یونیورسال می‌شوند. حالا یک APK یونیورسال ساخته می‌شود که روی همه نصب است، و
> در عوض حجم واقعی با **R8 + حذف منابع بی‌استفاده** کم شده است.

۲. در گوشی، «نصب از منابع نامشخص» را برای فایل‌منیجر یا مرورگرت روشن کن و APK را نصب کن.
۳. صحت فایل را می‌توانی با `SHA256SUMS.txt` همان ریلیز بررسی کنی.

### آموزش گام‌به‌گام
۱. اپ را باز کن.
۲. کلید API جِمینای را از [Google AI Studio](https://aistudio.google.com/apikey) بگیر و در کادر **کلید API جِمینای** بگذار. کلید فقط در حافظهٔ خصوصی همین اپ ذخیره می‌شود.
۳. **زبان دوبله** را انتخاب کن (پیش‌فرض: فارسی). ۳۱ زبان در فهرست است.
۴. کلیدهای بخش «خروجی‌ها و پخش» را تنظیم کن: پخش زندهٔ دوبله، کم‌کردن صدای اصلی، ذخیرهٔ صوت، ذخیرهٔ زیرنویس، زیرنویس زبان اصلی، دکمهٔ شناور.
۵. **شروع دوبله** را بزن. اندروید سه چیز می‌پرسد (فقط بار اول): اجازهٔ **میکروفون**، اجازهٔ **ضبط صدا/تصویر دستگاه** («Start now» را بزن) و اگر دکمهٔ شناور روشن است، اجازهٔ **نمایش روی برنامه‌های دیگر**.
۶. برو داخل یوتیوب/تلگرام/مرورگر و ویدئو را پخش کن. دوبله همان لحظه شنیده می‌شود.
۷. برای پایان: دکمهٔ شناور را لمس کن، یا از اعلان **پایان** را بزن، یا به اپ برگرد و **پایان دوبله** را بزن. دکمهٔ شناور بعد از پایان سرِ جایش می‌ماند؛ برای ویدئوی بعدی همان را بزن.
۸. اعلانِ «خروجی‌های دوبله ذخیره شد» فهرست فایل‌ها را نشان می‌دهد؛ فایل‌ها در `Download/Doble Parsi/<نام ویدئو>/` هستند.

> **برای این‌که فایل‌ها هم‌نام ویدئو ذخیره شوند**، یک بار دسترسی **«اعلان‌ها»** را
> برای دوبله پارسی روشن کن (اپ خودش با یک کارت پیشنهاد می‌دهد و مستقیم به همان
> صفحهٔ تنظیمات می‌برد). اندروید نام ویدئوی درحال‌پخش را فقط از طریق
> `MediaSession` می‌دهد و خواندن آن به این دسترسی نیاز دارد. اگر روشن نباشد، نام
> فایل «نام اپ پخش‌کننده + تاریخ و ساعت» می‌شود.

### دکمهٔ شناور (نسخهٔ بازنویسی‌شده)
دکمهٔ شناور دیگر فقط «دکمهٔ پایان» نیست؛ کنترل کامل جلسه است:

- **ظاهر حرفه‌ای**: بدنهٔ شیشه‌ای تیره، حلقهٔ گرادیان برند که در طول جلسه می‌چرخد، و
  کمان ثانیه‌شمار دور دکمه.
- **اکشن «یک نفر دارد حرف می‌زند»**: هنگام دوبله، پنج میله داخل دکمه با **بلندی
  واقعی صدای دوبله** بالا و پایین می‌روند (سطح صدا از خود پخش‌کنندهٔ دوبله خوانده
  می‌شود)، به‌علاوهٔ هالهٔ نبض‌دار پیرامون دکمه. هنگام اتصال، سه نقطهٔ نبض‌دار و هنگام
  ذخیره، اسپینر نشان داده می‌شود.
- **تایمر دوبله روی دکمه**: زمان ضبط (`دقیقه:ثانیه`) داخل خودِ دکمه، با ارقام فارسی.
- **ماندن دکمه بعد از پایان دوبله**: بار اول که **شروع دوبله** را می‌زنی دکمه ظاهر
  می‌شود و بعد از توقف **از بین نمی‌رود**؛ برای ویدئوی بعدی همان دکمه را بزن تا دوبلهٔ
  جدید شروع شود (اندروید برای هر ضبط جدید یک‌بار اجازهٔ ضبط می‌خواهد، اپ خودش باز
  می‌شود، اجازه را می‌گیرد و بدون لمس اضافه شروع می‌کند).
- **کم‌رنگ شدن، جمع شدن و جابه‌جایی خودکار**: در حالت بی‌کار کم‌رنگ می‌شود و به یک
  زبانهٔ باریک در لبهٔ صفحه جمع می‌شود؛ بعد از کشیدن، خودش به نزدیک‌ترین لبه می‌چسبد و
  جای آن ذخیره می‌شود. یک **حالت هوشمند** هم هست که دکمه را با وضعیت جلسه هماهنگ
  می‌کند.
- **اندازهٔ دکمه** قابل تنظیم است، و **لمس طولانی** دکمه را تا شروع بعدی حذف می‌کند.

همهٔ این‌ها در بخش **«دکمهٔ شناور»** تنظیمات اپ قابل روشن/خاموش کردن است.

### همگام‌سازی دوبله با صدای اصلی (پیش‌فرض‌های تازه)
- **شروع دوبله همزمان با صدای اصلی**: بافر اولیهٔ پخش‌کنندهٔ دوبله از ۱۸۰ به ۶۰
  میلی‌ثانیه رسیده و پیش‌فرض روشن است؛ «تاخیر عمدی دوبله» صفر است، یعنی دوبله همان
  لحظه‌ای که مدل حرف می‌زند شنیده می‌شود. اگر بخواهی می‌توانی تا ۱۵۰۰ میلی‌ثانیه تاخیر
  دستی بدهی.
- **صدای اصلی خیلی کم**: پیش‌فرض «پایین نگه‌داشتن صدای اصلی در تمام جلسه» روشن است
  (audio focus در کل جلسه گرفته می‌شود، نه فقط وسط جمله‌ها) و سهم صدای اصلی در فایل
  خروجی از ۷۲٪ به **۱۸٪** آمده است؛ با لغزندهٔ «بلندی صدای اصلی در فایل خروجی» قابل
  تغییر است.

### مانیتور مصرف توکن API جِمینای
کارت تازه‌ای در صفحهٔ اصلی، مصرف توکن کلید تو را نشان می‌دهد:

- **مصرف امروز**، توکن ورودی/خروجی، توکن صوتی ورودی/خروجی، تعداد نوبت‌های محاسبه‌شده،
  تعداد جلسه‌ها و بیشترین حجم کانتکست جلسه.
- **سقف روزانه و باقی‌مانده**: عددی که از AI Studio می‌گیری را وارد می‌کنی و اپ نوار
  پیشرفت، درصد مصرف و مقدار باقی‌مانده را نشان می‌دهد.
- **بازنشانی**: شمارندهٔ روزانه **نیمه‌شب به وقت پسیفیک** صفر می‌شود (همان قاعدهٔ RPD
  خودِ Gemini API) و زمان باقی‌مانده تا بازنشانی نمایش داده می‌شود.
- **خطای سهمیه**: اگر گوگل `429 / RESOURCE_EXHAUSTED` بدهد، پیام و زمان تلاش مجدد
  (`retryDelay`) در همان کارت نشان داده می‌شود.
- **تاریخچهٔ روزهای قبل** و دکمهٔ صفر کردن شمارنده.

اعداد از کجا می‌آید (بر اساس مستندات گوگل): هر پیام سرور در Live API می‌تواند بلوک
[`usageMetadata`](https://ai.google.dev/api/live#UsageMetadata) داشته باشد با
`promptTokenCount` / `responseTokenCount` / `totalTokenCount` و تفکیک به تفکیک
مودالیتی (AUDIO/TEXT). **گوگل هیچ API رسمی برای «مقدار باقی‌ماندهٔ سهمیه» ندارد**؛
[سقف‌ها](https://ai.google.dev/gemini-api/docs/rate-limits) (RPM/TPM/RPD/TPD) پروژه‌ای
هستند و در AI Studio دیده می‌شوند. پس اپ خودش می‌شمارد و عدد را با سقفی که وارد
کرده‌ای مقایسه می‌کند، و لینک [داشبورد رسمی مصرف](https://ai.dev/usage?tab=rate-limit)
هم در همان کارت است. چون Live API کانتکست هر نوبت را دوباره حساب می‌کند، این عدد
**تقریبی** است و مرجع نهایی همان داشبورد گوگل است.

### سازنده و کپی‌رایت
کارت **«سازنده و کپی‌رایت»** در پایین صفحه: **آیکون رسمی گیت‌هاب** با انیمیشن (حلقهٔ
گرادیان چرخان دور لوگو، نبض ملایم لوگو و یک چرخش کامل با هر لمس)، لینک مستقیم به
**[github.com/QW-AI-Code](https://github.com/QW-AI-Code)**، دکمه‌های «صفحهٔ گیت‌هاب» و
«ستاره در گیت‌هاب»، و متن کپی‌رایت رسمی. امضای سازنده در هر اجرا به‌صورت **رندوم** از
میان چند جملهٔ کوتاه انتخاب می‌شود و هدر کپی‌رایت
`Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code` روی **همهٔ فایل‌های
سورس** حک شده است.

### دسترسی‌هایی که می‌خواهد و دلیلش
| دسترسی | برای چه | اجباری؟ |
|---|---|---|
| میکروفون (`RECORD_AUDIO`) | اندروید ضبط صدای پخش‌شده را زیر همین اجازه قرار داده؛ صدای میکروفون خودت ضبط و ارسال نمی‌شود | بله |
| ضبط صدا/تصویر دستگاه (`MediaProjection`) | گرفتن صدای درحال‌پخش گوشی | بله |
| اعلان (`POST_NOTIFICATIONS`) | کنترل جلسه در نوار اعلان (سرویس پیش‌زمینه) | بله |
| اینترنت | اتصال WebSocket به Gemini Live | بله |
| نمایش روی برنامه‌های دیگر | دکمهٔ شناور برای پایان جلسه از داخل هر اپ | اختیاری |
| دسترسی اعلان‌ها (Notification listener) | خواندن نام ویدئوی درحال‌پخش برای نام‌گذاری فایل‌ها | اختیاری |
| بیدار نگه‌داشتن (`WAKE_LOCK`) | قطع نشدن جلسه وقتی صفحه خاموش می‌شود | بله |

### زبان رابط
فارسی پیش‌فرض است. با کلید **EN / فا** در هدر عوض می‌شود؛ **همهٔ** متن‌ها و
**جهت چیدمان** (RTL ↔ LTR) با هم عوض می‌شوند — از جمله متن اعلان‌ها.

### نام‌گذاری خروجی‌ها
نام از `MediaSession` خودِ پلیر خوانده می‌شود، پاک‌سازی می‌شود (حذف «(۳) » ابتدای
عنوان، حذف دنبالهٔ برند مثل «- YouTube» یا «- آپارات»، حذف کاراکترهای غیرمجاز) و
همان نام هم برای پوشه و هم برای همهٔ فایل‌ها به کار می‌رود. نام **در پایان جلسه
دوباره خوانده می‌شود**؛ چون معمولاً اول اپ را باز می‌کنی و بعد ویدئو را پخش می‌کنی.

### محدودیت‌های واقعی اندروید
- **اندروید ۱۰ (API 29) و بالاتر**؛ پایین‌تر از آن API ضبط صدای پخش‌شده وجود ندارد.
- فقط صداهایی با usage از نوع `MEDIA` / `GAME` / `UNKNOWN` قابل ضبط‌اند. **تماس صوتی و تصویری** (تلگرام، واتساپ) از نوع `VOICE_COMMUNICATION` است و سیستم اجازهٔ ضبطش را نمی‌دهد.
- اپ‌هایی که `ALLOW_CAPTURE_BY_NONE` می‌گذارند (نتفلیکس و بعضی اپ‌های DRM) از ضبط بیرون می‌مانند؛ تصمیم سیستم است، نه محدودیت این اپ.
- یک اپ اندرویدی نمی‌تواند مستقیم روی گین اپ دیگر دست بزند؛ برای همین قطع صدای اصلی با **ولوم رسانهٔ گوشی** انجام می‌شود و دوبله روی کانال جداگانه پخش می‌شود: روی بلندگو کانال هشدار، و با هندزفری/هدفون/بلوتوث کانال صوتی مکالمه که **فقط** به همان هدفون فرستاده می‌شود. ولوم هر خروجی جدا نگه داشته و در پایان برگردانده می‌شود.
- خروجی صوتی `m4a/AAC` است نه MP3: انکودر سخت‌افزاری اندروید AAC است و لازم نیست انکودر wasm همراه اپ حمل شود.

### ساخت APK با گیت‌هاب (بدون نصب هیچ چیزی روی سیستم)
```bash
git init
git add .
git commit -m "Doble Parsi for Android 1.3.0"
git branch -M main
git remote add origin https://github.com/<user>/<repo>.git
git push -u origin main
```
تب **Actions** خودش شروع می‌کند (`.github/workflows/android.yml`) و بعد از حدود ۵ دقیقه:
- APK یونیورسال در **Actions → آخرین ران → Artifacts**
- و ریلیز **Doble Parsi V1.3.0** با همان APK (امضاشده با کلید خودکار؛ بخش بعد) و فایل `SHA256SUMS.txt` در **Releases**
- در خلاصهٔ همان ران، **حجم APK** و **تعداد کتابخانه‌های بومی داخل آن** چاپ می‌شود (صفر)،
  که همان دلیل برابر بودن حجم سه فایل قبلی است.

### امضای Release — کاملاً خودکار، بدون هیچ تنظیمی

**لازم نیست هیچ کلیدی بسازی یا در گیت‌هاب وارد کنی.** کافی است پروژه را پوش کنی:

1. **اولین اجرای ورک‌فلو** خودش یک کلید امضای Release می‌سازد (PKCS12، RSA ۴۰۹۶ بیتی، اعتبار ۱۰۰ ساله، رمز تصادفی) و آن را در یک **ریلیز پیش‌نویس خصوصی** به نام `signing-key` نگه می‌دارد.
2. **همهٔ اجراهای بعدی** همان کلید را برمی‌دارند، پس هر نسخهٔ تازه بدون حذف برنامه روی نسخهٔ قبلی نصب می‌شود.
3. APK امضاشده در **Releases** با نام **Doble Parsi V1.3.0** منتشر می‌شود.

**چرا ریلیز پیش‌نویس؟** گیت‌هاب اجازه نمی‌دهد ورک‌فلو خودش «سکرت» بسازد؛ ریلیزهای پیش‌نویس و فایل‌هایشان فقط برای کسانی که دسترسی نوشتن به مخزن دارند دیده می‌شوند و ورک‌فلو می‌تواند خودش در آن‌ها بنویسد. کلید هرگز وارد کد یا تاریخچهٔ گیت نمی‌شود و در لاگ‌ها پوشانده می‌شود.

**فقط سه نکته را رعایت کن:**
- در صفحهٔ **Releases**، پیش‌نویس **«Signing key (private, do not publish)»** را **هرگز منتشر (Publish) و هرگز حذف نکن**. اگر منتشر شود، ورک‌فلو متوقف می‌شود و می‌گوید چه کنی.
- یک بار دو فایل آن (`signing.keystore` و `signing.env`) را دانلود و جای امنی نگه دار. اگر پیش‌نویس از دست برود، همین دو فایل را دوباره در یک پیش‌نویس به نام `signing-key` بارگذاری کن.
- اگر مخزن را عوض کنی، همین دو فایل را به پیش‌نویس `signing-key` مخزن تازه ببر؛ وگرنه کلید تازه ساخته می‌شود و کاربران یک بار باید برنامه را دوباره نصب کنند.

**قاعدهٔ اندروید:** آپدیت فقط وقتی بدون حذف برنامه نصب می‌شود که نام بسته یکی باشد (`com.qwaicode.dobleparsi`)، `versionCode` پایین‌تر نباشد (۱.۲.۰ = `10200`، ۱.۳.۰ = `10300`) و هر دو APK **با همان کلید** امضا شده باشند. ورک‌فلو پیش از انتشار، APK تازه را با APK ریلیز قبلی مقایسه می‌کند (`scripts/verify-upgrade.sh`) و اگر نصب روی آن ممکن نباشد، ریلیز را منتشر نمی‌کند.

**دربارهٔ ۱.۲.۰:** نسخهٔ ۱.۲.۰ با کلید موقتی امضا شده بود که ورک‌فلوی همان نسخه در هر اجرا می‌ساخت و بعد دور می‌ریخت؛ آن کلید دیگر وجود ندارد و هیچ ابزاری نمی‌تواند آپدیت درجا برایش بسازد. ورک‌فلو این حالت را خودش تشخیص می‌دهد و با یک هشدار منتشر می‌کند: کاربران ۱.۲.۰ **فقط همین یک بار** برنامه را حذف و نصب می‌کنند و از ۱.۳.۰ به بعد همهٔ آپدیت‌ها درجا نصب می‌شوند.

<details>
<summary>پیشرفته (اختیاری): کیستور خودت، بیلد محلی، چرخش کلید</summary>

- **کیستور خودت:** با `bash scripts/create-keystore.sh` (ویندوز: `scripts\create-keystore.ps1`) بساز و سکرت‌های `KEYSTORE_BASE64`، `KEYSTORE_PASSWORD`، `KEY_ALIAS` و `KEY_PASSWORD` را در *Settings → Secrets and variables → Actions* بگذار؛ در این صورت سکرت‌ها به‌جای کلید خودکار استفاده می‌شوند. (اگر قبلاً با کلید خودکار منتشر کرده‌ای، این کار کلید را عوض می‌کند.)
- **بیلد محلی امضاشده:** فایل `keystore.properties` کنار `settings.gradle.kts` با `storeFile`، `storePassword`، `keyAlias` و `keyPassword`، سپس `gradle assembleRelease`. بیلد محلی بدون کیستور عمداً متوقف می‌شود؛ `-PdpVerifyOnly=true` فقط بررسی بدون امضا است.
- **چرخش کلید (v3):** اگر کلید قدیمی‌ای داری که هنوز موجود است، آن را به‌صورت سکرت‌های `OLD_KEYSTORE_BASE64`، `OLD_KEYSTORE_PASSWORD`، `OLD_KEY_ALIAS`، `OLD_KEY_PASSWORD` اضافه کن تا APK با اثبات چرخش کلید امضا شود و روی نسخهٔ قدیمی هم نصب شود.
- **قفل گواهی:** متغیر مخزن `EXPECTED_CERT_SHA256` (اثر انگشتی که در خلاصهٔ اجرا چاپ می‌شود) امضا را به همان گواهی قفل می‌کند.
- **بررسی دستی:** `bash scripts/verify-upgrade.sh OLD.apk NEW.apk`

</details>

### ممیزی امنیتی نسخهٔ اندروید
| موضوع | وضعیت |
|---|---|
| مقصد ترافیک | فقط `wss://generativelanguage.googleapis.com` (Gemini Live). هیچ سرور واسط، تلمتری، آنالیتیکس، کرش‌ریپورت یا تبلیغی وجود ندارد. |
| رمزنگاری مسیر | فقط TLS. `usesCleartextTraffic="false"` + `network_security_config` با `cleartextTrafficPermitted=false` و اعتماد فقط به CAهای سیستم. |
| کلید API | در `SharedPreferences` خصوصی اپ (`MODE_PRIVATE`) در سندباکس اپ. در UI ماسک می‌شود، در لاگ نوشته نمی‌شود و فقط در هدر اتصال به گوگل می‌رود. |
| بکاپ و انتقال دستگاه | `allowBackup=false` + `data_extraction_rules` که همهٔ دامنه‌ها را از cloud-backup و device-transfer حذف می‌کند؛ پس کلید در بکاپ گوگل کپی نمی‌شود. |
| صدای ضبط‌شده | فقط در حافظهٔ موقت پردازش می‌شود؛ روی دیسک نوشته نمی‌شود مگر همان `m4a` که خودت با کلید «ذخیرهٔ فایل صوتی» خواستی. |
| میکروفون | جریان ضبط از `AudioPlaybackCaptureConfiguration` می‌آید (صدای پخش‌شدهٔ دستگاه)، نه از میکروفون؛ اجازهٔ `RECORD_AUDIO` صرفاً شرط سیستم برای این API است. |
| دسترسی اعلان‌ها | سرویس `MediaTitleService` هیچ اعلانی را نمی‌خواند و پردازش نمی‌کند؛ فقط وجودش لازم است تا `getActiveSessions` مجاز شود و **تنها** عنوان مدیا خوانده شود. |
| ضبط صفحه | `MediaProjection` فقط برای مسیر صداست؛ هیچ فریم تصویری خوانده، ذخیره یا ارسال نمی‌شود. |
| دسترسی به فایل‌ها | نوشتن با `MediaStore` در `Download/Doble Parsi/`؛ هیچ اجازهٔ خواندن حافظه (`READ_EXTERNAL_STORAGE`/`MANAGE_EXTERNAL_STORAGE`) گرفته نمی‌شود و فایل‌های دیگرت خوانده نمی‌شوند. |
| کد بومی و SDK ثالث | هیچ کتابخانهٔ بومی (`.so`) و هیچ SDK ثالثی به‌جز `okhttp` (شبکه) و `androidx`/Compose (رابط) وجود ندارد. انکودر AAC خودِ اندروید است. |
| کد پویا | `WebView`، `eval`، بارگذاری کد از شبکه و `DexClassLoader` استفاده نمی‌شود. |
| سرویس‌های صادرشده | `DubService` با `exported=false`. `MediaTitleService` طبق الزام سیستم `exported=true` است اما با `BIND_NOTIFICATION_LISTENER_SERVICE` قفل شده، پس فقط خود سیستم می‌تواند به آن bind کند. |
| قطع کار پس‌زمینه | همهٔ کارها به یک `foregroundService` با اعلان دائمی وصل است؛ بعد از پایان جلسه، وِیک‌لاک آزاد و اعلان حذف می‌شود. |
| امضا | v1+v2+v3 با کیستور خودت (بخش بالا)؛ چک‌سام SHA-256 فایل APK در ریلیز منتشر می‌شود. |
| مسیر صدای دوبله | با هندزفری، هدفون، USB-C یا بلوتوث، دوبله با `setPreferredDevice` فقط به همان دستگاه فرستاده می‌شود و از بلندگوی گوشی پخش نمی‌شود؛ پخش دوبله با `ALLOW_CAPTURE_BY_NONE` از ضبط دوباره مستثناست. |
| فهرست مدل‌ها (۱.۳.۰) | فقط `GET https://generativelanguage.googleapis.com/v1beta/models` با کلید در هدر `x-goog-api-key`؛ توکن مصرف نمی‌کند؛ به‌جای کلید فقط ۱۶ رقم هگز از SHA-256 آن کنار نتیجه ذخیره می‌شود. شناسهٔ مدل دلخواه پیش از استفاده با الگوی `[a-z0-9._-]` اعتبارسنجی می‌شود. |
| کلیدهای ولوم (۱.۳.۰) | فقط پخش همگانی سیستمی `VOLUME_CHANGED_ACTION` با گیرندهٔ `RECEIVER_NOT_EXPORTED` و فقط در طول جلسه شنیده می‌شود؛ هیچ اجازهٔ تازه‌ای لازم نیست. |
| بازگرداندن ولوم | ولوم رسانه، هشدار و مکالمهٔ هر خروجی جدا ذخیره می‌شود؛ هر مقداری که هنگام پایان جلسه برنگشته باشد (مثلاً هدفونی که وسط کار جدا شد یا کرش)، با وصل شدن دوبارهٔ همان خروجی یا باز شدن اپ برگردانده می‌شود. اپ هیچ اجازهٔ تازه‌ای نگرفته است. |

### ساختار پروژه
```
app/src/main/java/com/qwaicode/dobleparsi/
├── MainActivity.kt            رابط + اجازه‌های پشت‌سرهم + سوییچ زبان + کلیدهای ولوم
├── ui/                        Theme.kt (توکن‌های دیزاین), DubScreen.kt, Localization.kt,
│                              ModelPanel.kt (انتخاب مدل Live), BubblePanel.kt, TokenPanel.kt, AboutPanel.kt
├── core/                      Settings, Languages, Output (نام‌گذاری), Loc (زبان),
│                              LiveModels + ModelStore (فهرست خودکار مدل‌ها),
│                              TokenUsage (مانیتور توکن), Credits (کپی‌رایت)
├── net/                       GeminiLiveClient (وب‌سوکت Gemini Live), LiveProtocol (backoff و
│                              دستور مترجم همزمان), ModelDiscovery (models.list), ApiCheck
├── audio/                     Pcm, SincResampler, DubPlayer, PlaybackCapture, VolumeKeyBridge,
│                              OriginalVolume (ولوم هر خروجی), AudioRoute (تشخیص هندزفری)
├── captions/CaptionTrack.kt   ساخت SRT/VTT
├── record/AacRecorder.kt      انکودر AAC + مکسر m4a
├── media/MediaTitleService.kt خواندن نام ویدئو از MediaSession
├── overlay/OverlayBubble.kt   پنجرهٔ دکمهٔ شناور (کشیدن، چسبیدن به لبه، کم‌رنگی، جمع‌شدن)
├── overlay/BubbleView.kt      نقاشی دکمهٔ شناور: حلقهٔ گرادیان، میله‌های صحبت، تایمر
└── service/DubService.kt      سرویس پیش‌زمینهٔ جلسه + حالت انتظار برای ماندن دکمه
app/src/test/java/…            تست‌های واحد JVM (gradle testReleaseUnitTest)
```

### نقشهٔ پورت از افزونهٔ کروم
| افزونه (نسخهٔ کروم ۱.۰.۰) | اندروید |
|---|---|
| `chrome.tabCapture` + offscreen | `MediaProjection` + `AudioPlaybackCaptureConfiguration` |
| `src/live-client.js` | `net/GeminiLiveClient.kt` (OkHttp WebSocket، همان payload) |
| `src/resampler.js` | `audio/SincResampler.kt` (همان Kaiser sinc، ۳۲ تپ، ۵۱۲ زیرفاز) |
| `src/pcm.js` | `audio/Pcm.kt` |
| `audio/dub-player-worklet.js` | `audio/DubPlayer.kt` (رینگ‌بافر AudioTrack) |
| `src/captions.js` | `captions/CaptionTrack.kt` (همان قواعد کیو) |
| `src/filenames.js` | `core/Output.kt` (پاک‌سازی عنوان + مسیر MediaStore) |
| `src/i18n.js` | `values*/strings.xml` + `core/Loc.kt` |
| MP3 با wasm LAME | AAC با `MediaCodec` |
| `originalMonitorGain` (قطع صدای اصلی) | ولوم رسانه + دوبله روی کانال جدا، مسیردهی صریح به هدفون (`audio/AudioRoute.kt`) |

### تغییرات نسخهٔ ۱.۳.۰

- **امضای Release کاملاً خودکار:** اولین اجرای گیت‌هاب اکشنز خودش یک کلید امضا می‌سازد و در ریلیز پیش‌نویس خصوصی `signing-key` نگه می‌دارد و همهٔ اجراهای بعدی همان را برمی‌دارند؛ نه کلید دیباگ، نه کلید موقت، و هیچ تنظیمی لازم نیست. پیش از هر ریلیز هم **بررسی خودکار نصب روی نسخهٔ قبلی** انجام می‌شود (`scripts/verify-upgrade.sh`).
- **مدل Gemini 4 Live (`gemini-4-live`) اضافه شد.** این مدل یک مدل گفت‌وگوی زنده است، نه مدل ترجمه؛ پس اپ آن را با یک دستور سیستمی به «مترجم همزمان» تبدیل می‌کند: فقط ترجمهٔ گفتار ویدئو را به زبان انتخاب‌شده می‌گوید و جواب، سلام یا توضیح اضافه نمی‌دهد. قطع شدن صحبت مدل با صدای تازه (barge-in) خاموش است (`NO_INTERRUPTION`) تا گفتار پیوستهٔ ویدئو دوبله را نبُرد، و فشرده‌سازی پنجرهٔ کانتکست روشن است تا ویدئوهای طولانی از سقف جلسه رد نشوند. مدل‌های ترجمهٔ زنده (`*-live-translate-*`) مثل قبل با `translationConfig` و تقلید صدای گوینده کار می‌کنند.
- **وارد کردن مدل دلخواه.** در فهرست مدل‌ها گزینهٔ «وارد کردن مدل دلخواه…» هست؛ شناسه اعتبارسنجی می‌شود، در فهرست می‌ماند و با یک لمس حذف می‌شود.
- **افزودن خودکار و هوشمند مدل‌های Live جدید.** اپ با وارد کردن کلید و بعد هر ۶ ساعت فهرست مدل‌های گوگل (`models.list`) را می‌گیرد، مدل‌هایی را که `bidiGenerateContent` دارند جدا می‌کند و هر مدل تازه را خودش با برچسب «جدید» به فهرست اضافه می‌کند؛ مرتب‌سازی از جدیدترین نسل است. دکمهٔ «به‌روزرسانی فهرست» برای بررسی دستی هست و با سوئیچ «افزودن خودکار مدل‌های Live جدید» خاموش می‌شود. این بررسی توکن مصرف نمی‌کند و به‌جای کلید فقط اثر انگشت کوتاه SHA-256 آن ذخیره می‌شود.
- **دکمه‌های ولوم گوشی صدای دوبله را کم و زیاد می‌کنند**؛ با سوئیچ «دکمه‌های ولوم گوشی، صدای دوبله را کم و زیاد کنند» قابل خاموش شدن است.
- **تست خودکار:** ۲۷ تست واحد JVM (زمان‌بندی زیرنویس، PCM، رینگ‌بافر، فهرست مدل‌ها، سیاست اتصال مجدد، تشخیص دکمهٔ ولوم، قالب SRT/VTT) که در گیت‌هاب اکشنز پیش از ساخت APK اجرا می‌شوند؛ تست ناموفق جلوی ریلیز را می‌گیرد.

**باگ‌های رفع‌شده:**

| # | مشکل | راه‌حل |
|---|---|---|
| ۱ | با وجود روشن بودن «قطع صدای اصلی»، صدای اصلی و دوبله با هم پخش می‌شد | تغییر ولوم رسانه بعد از اعمال بررسی و در صورت لزوم یک بار دیگر تکرار می‌شود؛ خطای «مزاحم نشوید»، ولوم ثابت دستگاه یا محدودیت سازنده دیگر بی‌صدا نادیده گرفته نمی‌شود و پیام روشن نمایش داده می‌شود؛ اگر پخش‌کننده یا بلوتوث ولوم رسانه را برگرداند، قطع صدا خودکار دوباره اعمال می‌شود |
| ۲ | تفاوت ولوم زنده با اسلایدر `originalLevel` روشن نبود | اسلایدر پیشرفته حالا «بلندی صدای اصلی در فایل m4a ذخیره‌شده» نام دارد و توضیح می‌دهد که فقط روی میکس فایل اثر دارد؛ زیر اسلایدر ولوم زنده هم توضیح جداگانه آمده است |
| ۳ | دکمه‌های سخت‌افزاری ولوم روی صدای دوبله کار نمی‌کرد | داخل اپ `volumeControlStream` روی کانال دوبله (هشدار با بلندگو، مکالمه با هندزفری) تنظیم می‌شود؛ بیرون از اپ (یوتیوب، تلگرام، مرورگر) فشار دکمه از روی تغییر ولوم رسانه تشخیص داده می‌شود، به کانال دوبله منتقل می‌شود (با پنل ولوم سیستم) و صدای اصلی همان‌جا که تنظیم شده می‌ماند |
| ۴ | ثانیه‌های پایانی دوبله در فایل m4a بریده می‌شد | دوبله‌ای که بعد از توقف ضبط پخش می‌شود مستقیم به انکودر می‌رسد؛ پایان ورودی با `audioStreamEnd` به مدل اعلام می‌شود و اپ تا گفته شدن جملهٔ آخر صبر می‌کند (حداکثر ۸ ثانیه) |
| ۵ | احتمال قفل شدن `AacRecorder` هنگام بستن فایل | همهٔ حلقه‌ها سقف دارند: بافر ورودی `null` دیگر حلقهٔ بی‌نهایت نمی‌سازد، نبود پرچم EOS بعد از ۳ ثانیه رها می‌شود و انکودر خراب جلسه را قفل نمی‌کند |
| ۶ | نشت ردیف MediaStore و ساخته شدن فایل ۰ بایتی | فایل اول بسته و فقط اگر سالم و غیرخالی باشد منتشر می‌شود؛ ضبط خالی یا خراب و ردیف‌های نیمه‌کاره حذف می‌شوند؛ نتیجهٔ تغییر نام بررسی می‌شود و اگر انجام نشد، فایل صوتی و زیرنویس با یک نام کنار هم می‌مانند |
| ۷ | اجرای callbackهای مدل (`onAudio`، `onDubText`) بعد از بستن اتصال | `close()` حالا یک حصار است: تا خالی شدن صف رشتهٔ `gemini-live` صبر می‌کند و بعد از آن هیچ callbackی اجرا نمی‌شود؛ سرویس هم پیش از بستن، پذیرش callback را قطع می‌کند |
| ۸ | `ACTION_START` وسط جلسه همه‌چیز را بی‌آنکه ببندد بازنویسی می‌کرد؛ `ACTION_STOP` در حالت انتظار اعلان دروغ «چیزی ذخیره نشد» می‌داد | شروع دوم نادیده گرفته می‌شود و جلسهٔ فعلی دست‌نخورده می‌ماند؛ توقف در حالت انتظار هیچ مسیر ذخیره‌ای اجرا نمی‌کند |
| ۹ | با خطای 429 هر ۲ ثانیه دوباره وصل می‌شد؛ `goAway` جلوی اتصال سریع را می‌گرفت | سهمیه: صبر ۳۰ ثانیه، ۱، ۲ و ۴ دقیقه با رعایت `retryDelay` و توقف کامل بعد از ۴ بار؛ قطع شبکه: backoff نمایی تا ۳۰ ثانیه؛ `goAway` زمان‌سنج جدا دارد و قطع ناگهانی بعد از آن فوراً وصل می‌شود؛ setup ردشده (مدل نامعتبر) دیگر بی‌نهایت تکرار نمی‌شود |
| ۱۰ | در اولین اجرا چند پنجرهٔ دسترسی با هم باز می‌شد و رفتن به تنظیمات Overlay بقیه را لغو می‌کرد | اجازه‌ها به ترتیب پرسیده می‌شوند: اعلان ← میکروفون ← نمایش روی برنامه‌ها ← ضبط صدا؛ بعد از برگشت از تنظیمات Overlay کار خودکار ادامه پیدا می‌کند |
| ۱۱ | تداخل زمانی زیرنویس‌های ابتدای ویدئو بعد از کسر `offsetMs` | کیوهایی که با جبران تاخیر به صفر می‌رسیدند حالا پشت سر هم و با طول خوانا چیده می‌شوند؛ هیچ دو کیویی هم‌پوشانی ندارند |
| ۱۲ | به‌هم‌ریختن جای حباب با چرخش صفحه | جای حباب به‌صورت نسبی (لبه + درصد ارتفاع) ذخیره و با هر چرخش از روی اندازهٔ واقعی پنجره دوباره چیده می‌شود |
| ۱۳ | کدهای بلااستفاده | `DuckController.kt`، `overlay_bubble.xml`، `bubble_background*.xml` و `ic_app_mark.xml` حذف شدند |
| ۱۴ | بیلد گیتهاب بدون سکرتهای کیستور با خطا متوقف میشد و هیچ APK امضاشدهای در Releases منتشر نمیشد؛ آیکون `OpenInNew` هم هشدار «منسوخ» میداد | کلید امضا حالا کاملاً خودکار است: اولین اجرا آن را میسازد و در ریلیز پیشنویس خصوصی `signing-key` نگه میدارد و همهٔ اجراهای بعدی همان را برمیدارند، پس APK امضاشده بدون هیچ تنظیمی منتشر میشود؛ کلید موقت ۱.۲.۰ خودکار تشخیص داده میشود و جلوی انتشار را نمیگیرد؛ آیکونها به نسخهٔ `AutoMirrored` رفتند |

- شمارهٔ نسخه: **۱.۳.۰** (versionCode `10300`، نسخهٔ قبلی `10200`). امضا با کلید خودکار ثابت انجام می‌شود (بخش «امضای Release»).

## English

### What it does
The Chrome extension could only capture a browser tab and does not run on mobile
browsers. This app runs the same dubbing engine on native Android APIs: it captures
**whatever the phone is playing** (YouTube, Telegram, Instagram, a browser, any
player) with `MediaProjection` playback capture, streams 16 kHz PCM to
`gemini-3.5-live-translate-preview` over the Live API and plays the dub back in real
time. The model replicates the original speaker's voice, so there is no voice picker.

Every session is saved **named after the video**:

```
Download/Doble Parsi/<video name>/
├── <video name>.m4a            dubbed audio (or dub + original mixed)
├── <video name>.srt            dub subtitles
└── <video name>.original.srt   source-language subtitles (optional)
```

### Install
Grab the APK from **[Releases](../../releases/latest)**. There is **one file**:

| File | For |
|---|---|
| `DobleParsi-1.3.0-universal.apk` | every Android 10+ phone, any ABI (arm64-v8a, armeabi-v7a, x86_64) |

> **Why not three files any more?** In the earlier release all three APKs were
> exactly 41.8 MB. That was not a packaging bug, the ABI splits were simply
> pointless: this app ships **no native libraries at all** (Kotlin + Compose +
> OkHttp, and AAC comes from the platform encoder). An ABI split only strips
> `lib/<abi>`, so with nothing to strip each "split" was a byte-for-byte copy of the
> universal APK. Now one universal APK is published, and the real weight is cut with
> **R8 + resource shrinking** instead.

Enable "install unknown apps" for your file manager or browser, then install.
`SHA256SUMS.txt` in the same release lets you verify the download.

### Step by step
1. Open the app.
2. Get a Gemini API key from [Google AI Studio](https://aistudio.google.com/apikey) and paste it into **Gemini API key**. It stays in this app's private storage.
3. Pick the **Dub language** (default: Persian). 31 languages are listed.
4. Set the **Output & playback** switches: play the dub live, duck the original, save audio, save subtitles, source-language subtitles, floating bubble.
5. Hit **Start dubbing**. Android asks once for **microphone**, once for **device audio/screen capture** (tap "Start now") and, if the bubble is on, for **display over other apps**.
6. Go to YouTube/Telegram/your browser and play something. The dub comes out live.
7. To finish: tap the floating bubble, hit **Stop** in the notification, or return to the app and hit **Stop dubbing**. The bubble stays where it is, so the next video's dub starts with one tap on it.
8. A "Dubbing output saved" notification lists the files, which live in `Download/Doble Parsi/<video name>/`.

> **To get files named after the video**, turn on **notification access** for Doble
> Parsi once (the app shows a card that takes you straight to that settings page).
> On Android the name of the playing item is only exposed through `MediaSession`,
> and reading it requires that access. Without it, files are named
> "<player app> <date time>".

### The floating control, rebuilt
The bubble is no longer just a stop button, it is the whole session control:

- **Professional look**: dark glass body, a brand gradient ring that rotates while a
  session runs, and a seconds arc around the rim.
- **A "someone is talking" action**: while dubbing, five bars inside the bubble move
  with the **real loudness of the dub** (the level is metered off the dub player
  itself), plus a halo that pulses with the voice. Connecting shows three pulsing
  dots, saving shows a spinner.
- **Dub time on the bubble**: the running `mm:ss` recording time is drawn inside the
  bubble, in the UI language's digits.
- **It stays after a dub ends**: the bubble appears the first time you press **Start
  dubbing** and then **does not disappear**. For the next video just tap it and a new
  dub starts (Android requires fresh capture consent per session, so the app opens,
  asks and starts with no extra tap).
- **Fade, collapse and auto-move**: idle it dims and collapses into a slim tab at the
  screen edge; after a drag it snaps to the nearest edge and remembers the position.
  A **smart mode** keeps it in sync with the session state.
- **Bubble size** is adjustable, and a **long press** removes it until the next start.

Everything above is switchable in the **Floating control** section of the settings.

### Dub sync and original level (new defaults)
- **The dub starts in sync with the original**: the dub player pre-buffer went from
  180 ms to 60 ms and is on by default, and the "deliberate dub delay" is 0, so the
  dub is heard the instant the model speaks. Up to 1500 ms of manual delay is
  available if you want it.
- **The original stays very quiet**: "hold the original down for the whole session" is
  on by default (audio focus is held for the entire session instead of only mid
  sentence) and the original's share in the saved mix dropped from 72% to **18%**,
  adjustable with the "original level in the saved file" slider.

### Gemini API token monitor
A new card on the main screen tracks what your key is spending:

- **Used today**, input/output tokens, audio tokens in/out, counted turns, sessions
  and the largest session context.
- **Daily budget and remaining**: paste the number from AI Studio and the app shows a
  progress bar, the percentage used and how much is left.
- **Reset**: the daily counter rolls over at **midnight Pacific time** (the same rule
  as the Gemini API's own RPD), and the time left until the reset is shown.
- **Quota errors**: when Google answers `429 / RESOURCE_EXHAUSTED` the message and its
  `retryDelay` are surfaced on the same card.
- **Previous days** history plus a reset-counter button.

Where the numbers come from (per Google's docs): every Live API server message can
carry a [`usageMetadata`](https://ai.google.dev/api/live#UsageMetadata) block with
`promptTokenCount` / `responseTokenCount` / `totalTokenCount` and a per modality
breakdown (AUDIO/TEXT). **Google exposes no API for "remaining quota"**: the
[rate limits](https://ai.google.dev/gemini-api/docs/rate-limits) (RPM/TPM/RPD/TPD) are
per project and are shown in AI Studio. So the app counts locally, compares against
the budget you entered and links straight to the
[official usage dashboard](https://ai.dev/usage?tab=rate-limit). Because the Live API
re-counts the session context on every turn, the figure is an **estimate** and
Google's dashboard stays the authority.

### Developer and copyright
A **Developer & copyright** card sits at the bottom of the screen: the **official
GitHub mark** with a live animation (a gradient ring orbiting the logo, a gentle
breathing pulse and a full spin on every tap), a direct link to
**[github.com/QW-AI-Code](https://github.com/QW-AI-Code)**, "Open GitHub" and "Star on
GitHub" buttons and the formal copyright line. The author signature is picked at
**random** from a small pool on every launch, and the header
`Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code` is stamped on **every
source file**.

### Permissions and why
| Permission | Why | Required |
|---|---|---|
| Microphone (`RECORD_AUDIO`) | Android gates playback capture behind this permission; your microphone audio is never recorded or sent | yes |
| Device audio/screen capture (`MediaProjection`) | taps the audio the phone is playing | yes |
| Notifications | the session control in the notification shade (foreground service) | yes |
| Internet | WebSocket to Gemini Live | yes |
| Display over other apps | floating bubble to end a session from any app | optional |
| Notification listener | reads the playing item's title to name the files | optional |
| `WAKE_LOCK` | keeps the session alive with the screen off | yes |

### Interface language
Persian is the default. Switch with the **EN / فا** control in the header: every
string **and** the layout direction (RTL ↔ LTR) follow, notification text included.

### Output naming
The name comes from the player's own `MediaSession`, is cleaned up (drops a leading
"(3) ", trailing brands like "- YouTube", illegal characters) and is used for both
the folder and every file. It is **re-read when the session ends**, because you
normally open the app first and start the video after.

### Real Android limits
- **Android 10 (API 29)+**; the playback capture API does not exist below that.
- Only `MEDIA` / `GAME` / `UNKNOWN` usage can be captured. **Voice and video calls** are `VOICE_COMMUNICATION` and the OS refuses to capture them.
- Apps that opt out with `ALLOW_CAPTURE_BY_NONE` (Netflix, some DRM apps) cannot be captured. OS decision, not an app limit.
- One Android app cannot touch another app's gain, so muting the original uses the **phone's media volume** and the dub plays on a separate stream: the alarm stream on the speaker, and with earphones / a headset / Bluetooth the voice stream routed **only** to that device. Each output's volume is tracked separately and restored afterwards.
- Audio output is `m4a/AAC`, not MP3: the platform encoder is AAC, so no wasm encoder ships with the app.

### Build with GitHub Actions
Push the repo; `.github/workflows/android.yml` builds the release APK on every push,
uploads it as an artifact and publishes the **Doble Parsi V1.3.0** release with
`SHA256SUMS.txt`, signed with the automatic key (next section). The run summary also prints the APK size and how many native
libraries it contains (zero) - the reason the previous three APKs weighed the same.
Nothing needs to be installed locally.

### Release signing — fully automatic, nothing to set up

**You do not need to create a key or enter anything in GitHub.** Just push the project:

1. **The first workflow run** creates a release signing key (PKCS12, RSA 4096-bit, valid for 100 years, random password) and keeps it in a **private draft release** called `signing-key`.
2. **Every later run** reuses that key, so every new version installs over the previous one without uninstalling.
3. The signed APK is published under **Releases** as **Doble Parsi V1.3.0**.

**Why a draft release?** GitHub does not let a workflow create secrets by itself; draft releases and their files are visible only to people with write access to the repository, and the workflow can write to them on its own. The key never enters the code or the git history and is masked in the logs.

**Just three rules:**
- On the **Releases** page, **never publish and never delete** the draft **"Signing key (private, do not publish)"**. If it gets published, the workflow stops and says what to do.
- Download its two files (`signing.keystore` and `signing.env`) once and keep them somewhere safe. If the draft is ever lost, upload the same two files to a new draft named `signing-key`.
- If you move to another repository, put the same two files into a `signing-key` draft there; otherwise a new key is made and users reinstall once.

**Android's rule:** an update installs without uninstalling only when the package name is the same (`com.qwaicode.dobleparsi`), the `versionCode` is not lower (1.2.0 = `10200`, 1.3.0 = `10300`) and both APKs are signed **with the same key**. Before publishing, the workflow compares the new APK with the previous release's APK (`scripts/verify-upgrade.sh`) and does not publish a release that would not install over it.

**About 1.2.0:** version 1.2.0 was signed with a temporary key that its own workflow generated on every run and threw away; that key no longer exists and no tool can make an in-place update for it. The workflow recognises this case and publishes with a warning: users of 1.2.0 uninstall and reinstall **this one time**, and from 1.3.0 on every update installs in place.

<details>
<summary>Advanced (optional): your own keystore, local builds, key rotation</summary>

- **Your own keystore:** create it with `bash scripts/create-keystore.sh` (Windows: `scripts\create-keystore.ps1`) and add the `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` secrets under *Settings → Secrets and variables → Actions*; they are then used instead of the automatic key. (If you already published with the automatic key, this changes the key.)
- **Local signed build:** `keystore.properties` next to `settings.gradle.kts` with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`, then `gradle assembleRelease`. A local release build without a keystore stops on purpose; `-PdpVerifyOnly=true` checks it unsigned.
- **Key rotation (v3):** if you still have an older key, add it as the `OLD_KEYSTORE_BASE64`, `OLD_KEYSTORE_PASSWORD`, `OLD_KEY_ALIAS`, `OLD_KEY_PASSWORD` secrets and the APK is signed with a rotation proof, so it also installs over the old version.
- **Certificate pin:** the repository variable `EXPECTED_CERT_SHA256` (the fingerprint printed in the run summary) pins the signature to that certificate.
- **Manual check:** `bash scripts/verify-upgrade.sh OLD.apk NEW.apk`

</details>

### Security audit
| Area | Status |
|---|---|
| Network destinations | only `wss://generativelanguage.googleapis.com`. No relay server, no telemetry, analytics, crash reporting or ads. |
| Transport | TLS only: `usesCleartextTraffic="false"` and a network security config with `cleartextTrafficPermitted=false`, system CAs only. |
| API key | app-private `SharedPreferences` inside the app sandbox, masked in the UI, never logged, sent only to Google in the connection URL. |
| Backup / transfer | `allowBackup=false` plus data extraction rules excluding every domain from cloud backup and device transfer. |
| Captured audio | processed in memory; nothing hits the disk except the `m4a` you explicitly asked for. |
| Microphone | the stream comes from `AudioPlaybackCaptureConfiguration` (device playback), not the mic; `RECORD_AUDIO` is only the OS gate for that API. |
| Notification access | `MediaTitleService` never reads or processes notifications; it exists so `getActiveSessions` is allowed and only the media title is read. |
| Screen capture | `MediaProjection` is used for the audio path only; no video frame is ever read, stored or sent. |
| Storage | writes through `MediaStore` into `Download/Doble Parsi/`; no read-storage permission is requested, so your other files are never touched. |
| Native code / third-party SDKs | no `.so` libraries; only `okhttp` (network) and `androidx`/Compose (UI). AAC encoding is the platform encoder. |
| Dynamic code | no `WebView`, no `eval`, no code downloaded at runtime, no `DexClassLoader`. |
| Exported components | `DubService` is `exported=false`; `MediaTitleService` must be exported but is locked behind `BIND_NOTIFICATION_LISTENER_SERVICE`, so only the system can bind. |
| Background work | everything is tied to one foreground service with a visible notification; the wake lock is released and the notification removed as soon as the session ends. |
| Signing | v1+v2+v3 with your own keystore; the APK's SHA-256 checksum is published with the release. |
| Dub audio route | With earphones, a headset, USB-C or Bluetooth connected, the dub is sent with `setPreferredDevice` to that device only and never to the phone speaker; dub playback stays `ALLOW_CAPTURE_BY_NONE` so it is never re-captured. |
| Model list (1.3.0) | only `GET https://generativelanguage.googleapis.com/v1beta/models` with the key in the `x-goog-api-key` header; uses no tokens; only 16 hex characters of the key's SHA-256 are stored next to the result, never the key. A custom model ID is validated against `[a-z0-9._-]` before use. |
| Volume keys (1.3.0) | only the system `VOLUME_CHANGED_ACTION` broadcast is observed, with a `RECEIVER_NOT_EXPORTED` receiver and only while a session runs; no new permission. |
| Volume restore | Media, alarm and voice volumes are saved per output; anything not restored when the session ends (earphones unplugged mid-session, a crash) is restored when that output is active again or the app starts. No new permission was added. |

### What's in 1.3.0

- **Fully automatic release signing:** the first GitHub Actions run creates a signing key and keeps it in the private draft release `signing-key`, and every later run reuses it; no debug key, no throw-away key, nothing to set up. Before every release an **automatic check that it installs over the previous one** runs (`scripts/verify-upgrade.sh`).
- **Gemini 4 Live (`gemini-4-live`) is in the model list.** It is a real-time dialogue model, not a translation model, so the app turns it into a simultaneous interpreter with a system instruction: it only speaks the translation of the video's speech in the chosen language, never answers, greets or comments. Barge-in is switched off (`NO_INTERRUPTION`) so the continuous speech of a video never cuts the dub off, and context window compression is on so long videos stay inside the session limit. Live translate models (`*-live-translate-*`) keep working as before with `translationConfig` and the speaker's own voice.
- **Custom model IDs.** The model list has an "Enter a custom model…" entry; the ID is validated, kept in the list and can be removed with one tap.
- **New Live models are added automatically.** When a key is entered and then every 6 hours the app reads Google's model list (`models.list`), keeps the models that support `bidiGenerateContent` and adds every new one to the list on its own, marked "New", newest generation first. A "Refresh list" button checks by hand, and the "Add new Live models automatically" switch turns it off. The check uses no tokens, and only a short SHA-256 fingerprint of the key is stored next to the result, never the key.
- **The phone's volume keys control the dub**; the "Phone volume keys control the dub" switch turns it off.
- **Automated tests:** 27 JVM unit tests (subtitle timing, PCM, ring buffer, model catalogue, reconnect policy, volume key detection, SRT/VTT format) run in GitHub Actions before the APK is built; a failing test stops the release.

**Bugs fixed:**

| # | Problem | Fix |
|---|---|---|
| 1 | The original and the dub played together although "mute original" was on | Every media volume change is verified after it is applied and retried once; Do Not Disturb, fixed-volume devices and vendor restrictions are no longer swallowed silently but reported with a clear message; when a player or a Bluetooth device resets the media volume, the mute is re-applied automatically |
| 2 | The live volume and the `originalLevel` slider were easy to confuse | The advanced slider is now "Original level in the saved m4a file" and says it only affects the saved mix; the live volume slider has its own explanation |
| 3 | The phone's hardware volume keys did not change the dub | Inside the app `volumeControlStream` points at the dub's stream (alarm on the speaker, voice with earphones); outside the app (YouTube, Telegram, a browser) a key press is detected from the media volume change, moved to the dub's stream (with the system volume panel) and the original stays where you set it |
| 4 | The last seconds of the dub were cut from the `.m4a` | Dub audio played after the capture stopped now goes straight into the encoder; the end of the input is sent to the model with `audioStreamEnd` and the app waits for its last sentence (8 s at most) |
| 5 | `AacRecorder` could hang while closing the file | Every loop is bounded: a `null` input buffer no longer spins forever, a missing EOS flag is given up after 3 s, and a broken encoder can no longer lock the session |
| 6 | MediaStore rows leaked and 0-byte files were published | The file is closed first and published only when it is complete and not empty; empty or broken recordings and half-created rows are deleted; the rename result is checked and, if it fails, audio and subtitles keep one common name |
| 7 | Model callbacks (`onAudio`, `onDubText`) still ran after the connection was closed | `close()` is now a fence: it waits until the `gemini-live` thread has drained its queue and no callback runs after it; the service also stops accepting callbacks before closing |
| 8 | `ACTION_START` during a session overwrote everything without stopping it; `ACTION_STOP` in standby posted a false "nothing saved" | A second start is ignored and the running session is left untouched; a stop in standby runs no save path |
| 9 | HTTP 429 reconnected every 2 seconds; `goAway` blocked a fast reconnect | Quota: 30 s, 1, 2 and 4 minute pauses that honour `retryDelay`, then a full stop after 4 hits; network drops: exponential backoff up to 30 s; `goAway` has its own timer and a drop right after it reconnects at once; a rejected setup (invalid model) is no longer retried forever |
| 10 | On first run several permission dialogs opened at once and the overlay settings screen cancelled the others | Permissions are asked one after another: notifications → microphone → display over other apps → audio capture; the start continues by itself when you come back from the overlay settings |
| 11 | Opening subtitles overlapped after `offsetMs` was subtracted | Cues clamped to 0 by the delay compensation are now laid out one after another with a readable length; no two cues overlap |
| 12 | The bubble jumped to the wrong place after rotating the screen | The bubble position is stored relative to the screen (edge + height fraction) and re-laid out from the real window size on every rotation |
| 13 | Dead code | `DuckController.kt`, `overlay_bubble.xml`, `bubble_background*.xml` and `ic_app_mark.xml` were removed |
| 14 | The GitHub build stopped with an error without the keystore secrets, so no signed APK reached Releases; the `OpenInNew` icon raised deprecation warnings | The signing key is now fully automatic: the first run creates it and keeps it in the private draft release `signing-key`, every later run reuses it, so a signed APK is published with no setup at all; the 1.2.0 throw-away key is recognised and no longer blocks a release; the icons use the `AutoMirrored` version |

- Version: **1.3.0** (versionCode `10300`, previous `10200`). Signed with the fixed automatic key (see "Release signing").
