<div align="center">

# دوبله پارسی — Doble Parsi V1.3.0

**دوبلهٔ زندهٔ صدای گوشی با هوش مصنوعی، با خروجی صوتی و زیرنویس هم‌نام ویدئو**

_AI live dubbing for anything playing on your phone, with audio and subtitles named after the video_

Android 10+ (API 29) · فارسی / English · ساخته‌شده توسط [QW-AI-Code](https://github.com/QW-AI-Code)

</div>

---

<div dir="rtl" align="right">

## فارسی

### کدام فایل را دانلود کنم؟

| فایل | برای چه |
|---|---|
| `DobleParsi-1.3.0-universal.apk` | همهٔ گوشی‌های اندروید ۱۰ و بالاتر، با هر معماری (arm64-v8a، armeabi-v7a، x86_64) |

فقط یک APK منتشر می‌شود، چون این اپ هیچ کتابخانهٔ بومی (`.so`) ندارد و تفکیک بر اساس معماری چیزی برای جدا کردن نداشت. چک‌سام‌ها در `SHA256SUMS.txt` همین ریلیز هستند.

### تازه‌های نسخهٔ ۱.۳.۰

- **امضای Release کاملاً خودکار:** اولین اجرای گیت‌هاب اکشنز خودش یک کلید امضا می‌سازد و در ریلیز پیش‌نویس خصوصی `signing-key` نگه می‌دارد و همهٔ اجراهای بعدی همان را برمی‌دارند؛ نه کلید دیباگ، نه کلید موقت، و هیچ تنظیمی لازم نیست. پیش از هر ریلیز هم **بررسی خودکار نصب روی نسخهٔ قبلی** انجام می‌شود (`scripts/verify-upgrade.sh`).
- **مدل Gemini 4 Live (`gemini-4-live`) اضافه شد.** این مدل یک مدل گفت‌وگوی زنده است، نه مدل ترجمه؛ پس اپ آن را با یک دستور سیستمی به «مترجم همزمان» تبدیل می‌کند: فقط ترجمهٔ گفتار ویدئو را به زبان انتخاب‌شده می‌گوید و جواب، سلام یا توضیح اضافه نمی‌دهد. قطع شدن صحبت مدل با صدای تازه (barge-in) خاموش است (`NO_INTERRUPTION`) تا گفتار پیوستهٔ ویدئو دوبله را نبُرد، و فشرده‌سازی پنجرهٔ کانتکست روشن است تا ویدئوهای طولانی از سقف جلسه رد نشوند. مدل‌های ترجمهٔ زنده (`*-live-translate-*`) مثل قبل با `translationConfig` و تقلید صدای گوینده کار می‌کنند.
- **وارد کردن مدل دلخواه.** در فهرست مدل‌ها گزینهٔ «وارد کردن مدل دلخواه…» هست؛ شناسه اعتبارسنجی می‌شود، در فهرست می‌ماند و با یک لمس حذف می‌شود.
- **افزودن خودکار و هوشمند مدل‌های Live جدید.** اپ با وارد کردن کلید و بعد هر ۶ ساعت فهرست مدل‌های گوگل (`models.list`) را می‌گیرد، مدل‌هایی را که `bidiGenerateContent` دارند جدا می‌کند و هر مدل تازه را خودش با برچسب «جدید» به فهرست اضافه می‌کند؛ مرتب‌سازی از جدیدترین نسل است. دکمهٔ «به‌روزرسانی فهرست» برای بررسی دستی هست و با سوئیچ «افزودن خودکار مدل‌های Live جدید» خاموش می‌شود. این بررسی توکن مصرف نمی‌کند و به‌جای کلید فقط اثر انگشت کوتاه SHA-256 آن ذخیره می‌شود.
- **دکمه‌های ولوم گوشی صدای دوبله را کم و زیاد می‌کنند**؛ با سوئیچ «دکمه‌های ولوم گوشی، صدای دوبله را کم و زیاد کنند» قابل خاموش شدن است.
- **تست خودکار:** ۲۷ تست واحد JVM (زمان‌بندی زیرنویس، PCM، رینگ‌بافر، فهرست مدل‌ها، سیاست اتصال مجدد، تشخیص دکمهٔ ولوم، قالب SRT/VTT) که در گیت‌هاب اکشنز پیش از ساخت APK اجرا می‌شوند؛ تست ناموفق جلوی ریلیز را می‌گیرد.

### باگ‌های رفع‌شده در نسخهٔ ۱.۳.۰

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

### نکات به‌روزرسانی به ۱.۳.۰

- **نصب روی ۱.۲.۰:** نسخهٔ ۱.۲.۰ با کلید موقتی امضا شده بود که ورک‌فلوی همان نسخه در هر اجرا می‌ساخت و دور می‌ریخت؛ آن کلید دیگر وجود ندارد، پس کاربران ۱.۲.۰ **فقط همین یک بار** برنامه را حذف و ۱.۳.۰ را نصب می‌کنند. از ۱.۳.۰ به بعد همهٔ آپدیت‌ها با کلید ثابت و بدون حذف برنامه نصب می‌شوند.
- هیچ اجازهٔ تازه‌ای اضافه نشده است.
- versionCode: `10300` (۱.۲.۰: `10200`)؛ نام بسته تغییر نکرده است. تنظیمات، کلید API و مدل انتخاب‌شده سر جایشان می‌مانند.
- مدل پیش‌فرض همچنان `gemini-3.5-live-translate-preview` است (ترجمهٔ زنده با صدای خودِ گوینده). برای امتحان Gemini 4 Live آن را از «موتور دوبله ← مدل هوش مصنوعی زنده (Live)» انتخاب کن.
- گرفتن فهرست مدل‌ها همان مقصد قبلی (`generativelanguage.googleapis.com`) را صدا می‌زند و توکن مصرف نمی‌کند.

### آموزش سریع

1. APK را نصب کن (نصب از منابع نامشخص را روشن کن).
2. اپ را باز کن، کلید API جِمینای را از [Google AI Studio](https://aistudio.google.com/apikey) بگیر و وارد کن، سپس با «تست کلید و اتصال» سالم بودنش را بررسی کن. کلید فقط روی همین گوشی و در حافظهٔ خصوصی اپ می‌ماند.
3. زبان دوبله را انتخاب کن (پیش‌فرض فارسی، ۳۱ زبان) و در صورت تمایل مدل Live را از فهرست عوض کن (پیش‌فرض ترجمهٔ زندهٔ 3.5، یا Gemini 4 Live، یا مدل دلخواه).
4. **شروع دوبله** را بزن و اجازه‌ها را بده: **میکروفون** و **ضبط صدای دستگاه** («Start now»). برای دکمهٔ شناور هم **نمایش روی برنامه‌های دیگر** لازم است.
5. در یوتیوب، تلگرام یا مرورگر ویدئو را پخش کن؛ دوبله همان لحظه پخش می‌شود. برای شنیدن دوبله بدون صدای اصلی، دکمهٔ «قطع صدای اصلی ویدئو» را بزن.
6. برای پایان، دکمهٔ شناور، **پایان** در اعلان یا **پایان دوبله** در خود اپ را بزن.
7. خروجی‌ها در `Download/Doble Parsi/<نام ویدئو>/` ذخیره می‌شوند.

> برای این‌که فایل‌ها **هم‌نام ویدئو** ذخیره شوند، یک بار دسترسی **«اعلان‌ها»** را برای دوبله پارسی روشن کن؛ نام ویدئوی درحال‌پخش در اندروید فقط از این راه خوانده می‌شود.

### دسترسی‌ها

| دسترسی | برای چه |
|---|---|
| میکروفون | شرط سیستم برای ضبط صدای پخش‌شده؛ صدای میکروفون تو ضبط و ارسال نمی‌شود |
| ضبط صدا/تصویر دستگاه | گرفتن صدای درحال‌پخش گوشی (MediaProjection) |
| اعلان | کنترل جلسه در نوار اعلان |
| نمایش روی برنامه‌های دیگر (اختیاری) | دکمهٔ شناور |
| دسترسی اعلان‌ها (اختیاری) | خواندن نام ویدئو برای نام‌گذاری فایل‌ها |

### محدودیت‌ها

اندروید ۱۰ و بالاتر. تماس صوتی/تصویری (`VOICE_COMMUNICATION`) و اپ‌های DRM مثل نتفلیکس طبق تصمیم سیستم قابل ضبط نیستند. خروجی صوتی `m4a/AAC` است. قطع صدای اصلی از ولوم رسانهٔ گوشی استفاده می‌کند؛ هنگام دوبله دکمه‌های ولوم گوشی صدای دوبله را تغییر می‌دهند و ولوم صدای اصلی از داخل اپ تنظیم می‌شود. وصل و جدا کردن هندزفری وسط دوبله مشکلی ندارد.

### امنیت

ترافیک فقط با TLS و فقط به `generativelanguage.googleapis.com` است. تلمتری، آنالیتیکس و تبلیغ وجود ندارد. کلید API در حافظهٔ خصوصی اپ می‌ماند و در بکاپ نیست. کد بومی و SDK ثالث (به‌جز okhttp و Compose) وجود ندارد. ممیزی کامل در ردمی.

</div>

---

## English

### Which APK?

| File | For |
|---|---|
| `DobleParsi-1.3.0-universal.apk` | every Android 10+ phone, any ABI (arm64-v8a, armeabi-v7a, x86_64) |

Only one APK is published, because the app ships no native libraries (`.so`) and ABI splits had nothing to strip. Checksums are in `SHA256SUMS.txt` of this release.

### New in 1.3.0

- **Fully automatic release signing:** the first GitHub Actions run creates a signing key and keeps it in the private draft release `signing-key`, and every later run reuses it; no debug key, no throw-away key, nothing to set up. Before every release an **automatic check that it installs over the previous one** runs (`scripts/verify-upgrade.sh`).
- **Gemini 4 Live (`gemini-4-live`) is in the model list.** It is a real-time dialogue model, not a translation model, so the app turns it into a simultaneous interpreter with a system instruction: it only speaks the translation of the video's speech in the chosen language, never answers, greets or comments. Barge-in is switched off (`NO_INTERRUPTION`) so the continuous speech of a video never cuts the dub off, and context window compression is on so long videos stay inside the session limit. Live translate models (`*-live-translate-*`) keep working as before with `translationConfig` and the speaker's own voice.
- **Custom model IDs.** The model list has an "Enter a custom model…" entry; the ID is validated, kept in the list and can be removed with one tap.
- **New Live models are added automatically.** When a key is entered and then every 6 hours the app reads Google's model list (`models.list`), keeps the models that support `bidiGenerateContent` and adds every new one to the list on its own, marked "New", newest generation first. A "Refresh list" button checks by hand, and the "Add new Live models automatically" switch turns it off. The check uses no tokens, and only a short SHA-256 fingerprint of the key is stored next to the result, never the key.
- **The phone's volume keys control the dub**; the "Phone volume keys control the dub" switch turns it off.
- **Automated tests:** 27 JVM unit tests (subtitle timing, PCM, ring buffer, model catalogue, reconnect policy, volume key detection, SRT/VTT format) run in GitHub Actions before the APK is built; a failing test stops the release.

### Bugs fixed in 1.3.0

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

### Upgrading to 1.3.0

- **Installing over 1.2.0:** version 1.2.0 was signed with a temporary key that its own workflow generated on every run and threw away; that key no longer exists, so users of 1.2.0 uninstall and install 1.3.0 **this one time**. From 1.3.0 on every update installs in place with the fixed key.
- No new permission.
- versionCode: `10300` (1.2.0: `10200`); the package name is unchanged. Settings, API key and selected model are kept.
- The default model is still `gemini-3.5-live-translate-preview` (live translation in the speaker's own voice). To try Gemini 4 Live, pick it under "Dubbing engine → Live AI model".
- Fetching the model list calls the same host as before (`generativelanguage.googleapis.com`) and uses no tokens.

### Quick start

1. Install the APK (allow installs from unknown sources).
2. Open the app, paste a Gemini API key from [Google AI Studio](https://aistudio.google.com/apikey) and check it with "Test the key and connection". The key never leaves the device.
3. Pick the dub language (Persian by default, 31 available) and, if you like, another Live model from the list (live translate 3.5 by default, Gemini 4 Live, or a custom model).
4. Hit **Start dubbing** and grant **microphone** + **device audio capture** ("Start now"); also **display over other apps** if you want the floating bubble.
5. Play something in YouTube/Telegram/a browser. The dub plays in real time. To hear the dub without the original, tap "Mute original video sound".
6. Stop from the bubble, the notification, or **Stop dubbing** in the app.
7. Output lands in `Download/Doble Parsi/<video name>/`.

> For files **named after the video**, turn on **notification access** once: on Android that is the only way to read the title of what is playing.

### Permissions

| Permission | Why |
|---|---|
| Microphone | the OS gate for playback capture; your mic audio is never recorded or sent |
| Device audio/screen capture | taps the phone playback (MediaProjection) |
| Notifications | session control in the shade |
| Display over other apps (optional) | floating bubble |
| Notification listener (optional) | reads the media title to name files |

### Limits

Android 10+. Voice/video calls (`VOICE_COMMUNICATION`) and DRM apps such as Netflix cannot be captured — an OS decision. Audio output is `m4a/AAC`. Muting the original uses the phone's media volume; while dubbing the volume keys change the dub and the original is set from inside the app. Plugging earphones in or out mid-session is fine.

### Security

TLS only, to `generativelanguage.googleapis.com` only. No telemetry, analytics or ads. The API key lives in app-private storage and is excluded from backups. No native code, no third-party SDKs beyond okhttp and Compose. Full audit in the README.

---

© 2026 [QW-AI-Code](https://github.com/QW-AI-Code)
.