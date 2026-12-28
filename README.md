# بہارِ کلام — Bahar Kalam (Android)

Native Android (Kotlin / Jetpack Compose) version of the Bahar-e-Kalam web app.
Cream, simple, professional — emerald/gold, reading page white/black.
Six sections: حمد، نعت، منقبت، نظم، کلام، رباعی. Search + Urdu voice search,
favourites, font size 12–40, text alignment, copy/share, fully offline.

- Package: `com.mohsinsalfi.baharkalam`
- Version: 1.0 (versionCode 1)

## Build (GitHub Actions)
This project goes into the SAME Quran-Kareem repository, replacing the app code.
The 4 secrets already in that repo stay as they are — same key:
`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS` (= upload), `KEY_PASSWORD`.
Then run **Actions → Build Google Play AAB → Run workflow**.
Artifacts: `bahar-kalam-release-aab`, `bahar-kalam-release-apk`.
