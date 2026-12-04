<h1 align="center">QR Scanner</h1>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/darkLogo.webp">
    <img alt="QR Scanner" src="docs/lightLogo.webp" width="256">
  </picture>
</p>

<p align="center">
  A small Android app for scanning and generating QR and barcode images.
  <br>
  <a href="#english">English</a> · <a href="#russian">Русский</a>
</p>

---

## English

A simple QR scanner and generator with no ads, no accounts and no tracking. Built with Kotlin and Jetpack Compose.

### Features

- **Camera scanning** — ML Kit barcode scanning, flash, pinch-to-zoom and a center aim.
- **Scan from photo** — pick an image from the gallery; EXIF rotation and large photos are handled.
- **13 formats** — QR, Data Matrix, Aztec, PDF417, EAN-13, EAN-8, UPC-A, UPC-E, Code 128, Code 39, Code 93, ITF, Codabar.
- **Result actions** — copy, open link in an app, or share the text.
- **Generator** — create a code from text, a link or digits, save it to the gallery or share it.
- **History** — separate lists for scanned and generated codes.
- **Appearance** — light, dark and system theme.
- **Languages** — English and Russian, including system language.
- **Update check** — checks the latest GitHub release.

### Download

Grab the latest APK from [Releases](https://github.com/DanMotive/QR-Scanner/releases/latest).
Two builds are published: `arm64-v8a` for most phones and `armeabi-v7a` for older devices.

Android 10 (API 29) or newer is required.

### Tech stack

| Layer | Used |
|---|---|
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Camera | CameraX |
| Scanning | ML Kit barcode scanning (bundled model) |
| Generation | ZXing |
| Storage | Preferences DataStore |
| Build | AGP 9, Gradle, GitHub Actions |

### Build

```bash
./gradlew assembleDebug
```

A release build is signed through the `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` environment variables:

```bash
./gradlew assembleRelease
```

### Structure

```
app/src/main/java/com/danmotive/qrscanner/
├── data/       history, settings and update repositories
├── ui/         navigation, screens, components and theme
└── MainActivity.kt
```

### License

MIT. See [LICENSE](LICENSE).

---

## Русский

Простой сканер и генератор QR-кодов без рекламы, аккаунтов и слежки. Написан на Kotlin и Jetpack Compose.

### Возможности

- **Сканирование камерой** — ML Kit, вспышка, зум жестом и прицел по центру.
- **Импорт из фото** — выбор картинки из галереи, учитывается поворот EXIF и большие снимки.
- **13 форматов** — QR, Data Matrix, Aztec, PDF417, EAN-13, EAN-8, UPC-A, UPC-E, Code 128, Code 39, Code 93, ITF, Codabar.
- **Действия с результатом** — копировать, открыть ссылку в приложении, поделиться текстом.
- **Генератор** — код из текста, ссылки или цифр, сохранение в галерею и отправка.
- **История** — отдельные списки отсканированных и созданных кодов.
- **Оформление** — светлая, тёмная и системная тема.
- **Языки** — русский и английский, включая системный.
- **Проверка обновлений** — по последнему релизу на GitHub.

### Скачать

Последний APK — в разделе [Releases](https://github.com/DanMotive/QR-Scanner/releases/latest).
Публикуются две сборки: `arm64-v8a` для большинства телефонов и `armeabi-v7a` для старых устройств.

Нужен Android 10 (API 29) или новее.

### Стек

| Слой | Что используется |
|---|---|
| Язык / UI | Kotlin, Jetpack Compose, Material 3 |
| Камера | CameraX |
| Сканирование | ML Kit barcode scanning (встроенная модель) |
| Генерация | ZXing |
| Хранение | Preferences DataStore |
| Сборка | AGP 9, Gradle, GitHub Actions |

### Сборка

```bash
./gradlew assembleDebug
```

Релизная сборка подписывается через переменные окружения `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` и `KEY_PASSWORD`:

```bash
./gradlew assembleRelease
```

### Структура

```
app/src/main/java/com/danmotive/qrscanner/
├── data/       репозитории истории, настроек и обновлений
├── ui/         навигация, экраны, компоненты и тема
└── MainActivity.kt
```

### Лицензия

MIT. Смотри [LICENSE](LICENSE).

---

<p align="center">
  <a href="https://t.me/danmotivestudio">Telegram</a> ·
  <a href="https://github.com/DanMotive/QR-Scanner">GitHub</a>
</p>
