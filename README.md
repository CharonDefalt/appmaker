# AppMaker — قالب ساخت اپ اندروید (بیلد با GitHub Actions)

هر اپی که بخواهی = یک وب‌اپ (HTML/JS) داخل `app/src/main/assets/www/` + دسترسی‌هایی که در `AndroidManifest.xml` روشن می‌کنی.
گیت‌هاب خودش APK را می‌سازد؛ تو فقط با ترموکس push می‌کنی.

نمونه‌ی آماده: **ویرایشگر عکس** (دوربین، گالری/فایل‌منیجر، روشنایی، کنتراست، فیلتر، چرخش، آینه، برش، متن، ذخیره در گالری).

---

## ۱) یک بار: آماده کردن ترموکس

```bash
pkg update -y && pkg install -y git unzip
termux-setup-storage
git config --global user.name  "YOUR_NAME"
git config --global user.email "you@example.com"
```

## ۲) یک بار: ساختن ریپو در گیت‌هاب
1. در github.com یک ریپوی **خالی** بساز (مثلاً `appmaker`). README اضافه نکن.
2. یک توکن بساز: Settings → Developer settings → Personal access tokens → Tokens (classic) → تیک `repo` و `workflow`.
   این توکن را موقع push به‌جای رمز وارد می‌کنی.

## ۳) فرستادن کد

```bash
cd ~
cp ~/storage/downloads/appmaker.zip .
unzip appmaker.zip
cd appmaker
git init
git add .
git commit -m "first build"
git branch -M main
git remote add origin https://github.com/YOUR_USER/appmaker.git
git push -u origin main
```
یوزرنیم = نام کاربری گیت‌هاب، پسورد = همان توکن.

## ۴) گرفتن APK
در ریپو برو به **Actions** و صبر کن تیک سبز بخورد (چند دقیقه).
بعد برو به **Releases** و فایل `app-N.apk` را دانلود و نصب کن.

---

## ساختن یک اپ جدید (مثلاً فردا یک پیام‌رسان)

| چه چیزی | کجا |
|---|---|
| اسم اپ | `app/src/main/res/values/strings.xml` → `app_name` |
| شناسه اپ (برای اینکه کنار اپ قبلی نصب شود باید فرق کند) | `app/build.gradle.kts` → `applicationId` مثلاً `com.myname.chat` |
| محتوای اپ | فایل‌های داخل `app/src/main/assets/www/` (حتماً `index.html` داشته باش) |
| یا اگر می‌خواهی یک سایت را اپ کنی | `MainActivity.kt` → `startUrl = "https://..."` |
| دسترسی‌ها | `AndroidManifest.xml`: خط آن دسترسی را از کامنت درآور |
| درخواست دسترسی از کاربر | `MainActivity.kt` → تابع `askRuntimePermissions` → مثلاً `need(Manifest.permission.READ_CONTACTS)` |
| آیکون | `app/src/main/res/drawable/ic_launcher.xml` |

بعد از تغییر:
```bash
git add . && git commit -m "new app" && git push
```
و دوباره از Releases دانلود کن.

### دسترسی‌های آماده (در Manifest کامنت شده‌اند)
مخاطبین، خواندن/فرستادن/دریافت پیامک، تماس، وضعیت تلفن، میکروفون، موقعیت مکانی.

> نکته: برای استفاده‌ی واقعی از پیامک/مخاطبین/تماس داخل صفحه‌ی وب، باید یک تابع در کلاس `Bridge` در `MainActivity.kt` اضافه کنی (مثل `saveImage`) تا جاوااسکریپت بتواند صدایش بزند.
> نکته: VPN واقعی با این قالب وبی ساخته نمی‌شود؛ کد بومی `VpnService` لازم دارد.
