# بہارِ کلام — Bahar Kalam (Android)

Native Android (Kotlin / Jetpack Compose) version of the Bahar-e-Kalam web app.
Cream, simple, professional — emerald/gold, reading page white/black.
Six sections: حمد، نعت، منقبت، نظم، کلام، رباعی. Search + Urdu voice search,
favourites, font size 12–40, text alignment, copy/share.

- Package: `com.mohsinsalfi.baharkalam`
- Version: 1.5 (versionCode 6) — ہر اپڈیٹ پر ورژن +0.1 بڑھے گا (1.9 کے بعد 2.0)؛ APK کا ورژن اور ایپ کے اندر Settings/About کا ورژن ہمیشہ ایک ہی ہوگا۔

## نیا کلام کیسے شامل کریں — How to add new kalam (GitHub سے)

ایپ کھلتے ہی انٹرنیٹ سے اس فائل سے کلام لے آتی ہے (براؤزر نہیں کھلتا،
ایپ خود ڈیٹا fetch کرتی ہے، جیسے Firebase والی ایپس کرتی ہیں):

```
https://raw.githubusercontent.com/mohsinsaleem412/Bahar-Kalam/main/data/kalam.json
```

- نیا کلام ڈالنے کے لیے صرف اسی repository میں **`data/kalam.json`** فائل
  بدلنی ہے۔ ایپ دوبارہ بنانے (APK) کی ضرورت نہیں۔
- جس کے موبائل میں انٹرنیٹ چلے گا، اگلی بار ایپ کھولتے ہی نیا کلام آ جائے گا
  اور موبائل میں محفوظ (cache) ہو جائے گا۔
- ایپ بند ہو تب بھی دن رات میں 4 مرتبہ (ہر 6 گھنٹے) خود GitHub سے نیا کلام لے آتی ہے، بشرطیکہ انٹرنیٹ چل رہا ہو اور بیٹری 30% سے کم نہ ہو۔
- انٹرنیٹ نہ ہو تو محفوظ شدہ کلام چلے گا۔ پہلی بار (ابھی تک کوئی fetch نہ
  ہوا ہو) تو ایپ کے اندر رکھی ہوئی ایک نعت نظر آئے گی۔

### طریقہ (موبائل/کمپیوٹر سے GitHub پر)

1. GitHub پر repository `mohsinsaleem412/Bahar-Kalam` کھولیں۔
2. `data` فولڈر → `kalam.json` فائل کھولیں → پنسل (Edit) کا نشان دبائیں۔
3. نیچے والے نمونے جیسا ایک نیا block شامل کریں۔ پچھلے block کے آخر میں
   **comma `,`** لگانا نہ بھولیں۔
4. **Commit changes** دبا دیں۔ بس — ایپ خود نیا کلام اٹھا لے گی۔
   (صرف `data/kalam.json` بدلنے سے APK دوبارہ نہیں بنے گی، یہ جان بوجھ کر
   ایسا رکھا ہے۔)

### فائل کا نمونہ — File format

```json
{
  "kalam": [
    {
      "id": "naat-1",
      "category": "naat",
      "title": "دلوں سے غم مٹاتا ہے، محمد نام ایسا ہے",
      "poet": "زاہد فخری",
      "arabic": "",
      "text": "پہلا مصرع\nدوسرا مصرع\n\nنیا بند یہاں سے"
    },
    {
      "id": "hamd-1",
      "category": "hamd",
      "title": "یہاں عنوان لکھیں",
      "poet": "شاعر کا نام",
      "arabic": "",
      "text": "پہلا مصرع\nدوسرا مصرع"
    }
  ]
}
```

### ہر خانے کا مطلب — Fields

| خانہ | مطلب |
|---|---|
| `id` | انگریزی میں الگ نمبر/نام، ہر کلام کا مختلف ہو۔ مثال: `naat-2`, `hamd-1` |
| `category` | حصہ — صرف ان میں سے ایک: `hamd` حمد، `naat` نعت، `manqabat` منقبت، `nazm` نظم، `kalam` کلام، `rubai` رباعی |
| `title` | عنوان (عام طور پر پہلا مصرع) |
| `poet` | شاعر کا نام، نہ ہو تو خالی `""` چھوڑ دیں |
| `arabic` | عربی متن ہو تو یہاں، نہ ہو تو خالی `""` |
| `text` | پورا کلام۔ نئی لائن کے لیے `\n` لکھیں، نیا بند (خالی لائن) کے لیے `\n\n` |

احتیاط: ہر block `{ ... }` کے اندر ہو، دو blocks کے درمیان comma `,` ہو،
اور آخری block کے بعد comma نہ ہو۔ اگر فائل میں غلطی ہو جائے تو ایپ پرانا
محفوظ کلام ہی دکھاتی رہے گی، خراب نہیں ہوگی — فائل ٹھیک کر کے دوبارہ
Commit کر دیں۔

## Build (GitHub Actions)
This project goes into the Bahar-Kalam repository, replacing the app code.
The 4 secrets already in that repo stay as they are — same key:
`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS` (= upload), `KEY_PASSWORD`.
Then run **Actions → Build Google Play AAB → Run workflow**.
Artifacts: `bahar-kalam-release-aab`, `bahar-kalam-release-apk`
(signed `app-release.apk` only — the workflow fails if it is unsigned).
