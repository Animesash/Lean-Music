# Lean Music

Офлайн-плеер локальной музыки для Android: сканирует стандартные музыкальные
папки через MediaStore (включая SD-карту), показывает список треков и
воспроизводит их через Media3 ExoPlayer — с фоновым воспроизведением и
системной медиа-уведомлением. Приложение полностью работает офлайн: разрешение
`INTERNET` в манифесте отсутствует, никакие данные о библиотеке никуда не
отправляются.

## Возможности

- ⚡ Скан аудиофайлов через **MediaStore**: внутренняя память + SD-карта,
  только музыка (`IS_MUSIC != 0`), сортировка по названию.
- 🔐 **Версионно-зависимое разрешение** на доступ к аудио:
  `READ_MEDIA_AUDIO` (Android 13+) или `READ_EXTERNAL_STORAGE` (Android 6–12),
  обоснование при первом запуске, экран отказа с кнопкой повтора.
- 🎵 Список треков: название + исполнитель, нейтральные подстановки
  (имя файла / «Исполнитель не указан») для файлов без метаданных.
- ▶️ Управление воспроизведением: воспроизведение/пауза, предыдущий/следующий
  трек, подсветка текущего трека, переключение по тапу.
- 🎧 Фоновое воспроизведение и системное медиа-уведомление (Media3
  `MediaSessionService`), пауза при отключении наушников, работа со звуковым
  фокусом.
- 🛡️ Состояния «сканирование / пусто / ошибка» без падений; обработка
  удалённых файлов (сообщение + автопереход к следующему треку); корректное
  освобождение плеера и контроллера.
- 🌍 Интерфейс: английский по умолчанию, русская локализация (`values-ru`).

## Выбранные по умолчанию параметры

| Параметр | Значение |
|---|---|
| `applicationId` | `com.leanmusic.app` |
| `minSdk` / `targetSdk` / `compileSdk` | 26 / 35 / 35 |
| Язык / UI | Kotlin 2.0.21, Jetpack Compose + Material 3 |
| Сборка | Gradle 8.9 (wrapper), AGP 8.7.2, JDK 17 |
| Библиотеки | Compose BOM 2024.09.00, Media3 1.4.1 |
| Версия | `versionName 1.0.0` / `versionCode 1` (CI подставляет из git-тега) |

## Разрешения и зачем они нужны

| Разрешение | Зачем |
|---|---|
| `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (до Android 12) | Чтение списка аудиофайлов из MediaStore. Запрашивается только после обоснования на первом запуске. |
| `POST_NOTIFICATIONS` (Android 13+) | Показ системного медиа-уведомления с кнопками управления. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Фоновое воспроизведение в mediaPlayback-сервисе Media3. |
| `INTERNET` | **Не запрашивается** — приложение намеренно офлайн. |

## Локальная сборка

Требования: **JDK 17** и **Android SDK** (Android Studio подходит как
поставщик SDK). Из корня репозитория:

```bash
# APK для отладки (подписан debug-ключом, ставится на любое устройство)
./gradlew assembleDebug
# Результат: app/build/outputs/apk/debug/app-debug.apk

# Релизный APK (без minify; подпись — release-keystore, если задан, иначе debug)
./gradlew assembleRelease
# Результат: app/build/outputs/apk/release/app-release.apk

# Установка на подключённое устройство
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Примечание: Gradle-дистрибутив и все зависимости скачиваются автоматически
при первом запуске wrapper'а.

## Сборка в GitHub Actions

Workflow [`.github/workflows/android.yml`](.github/workflows/android.yml)
запускается на каждый push/PR и:

1. Ставит JDK 17 (Temurin) на GitHub-раннере.
2. Собирает `assembleRelease` и `assembleDebug` через Gradle wrapper
   (версия берётся из тега `v*`, например `v1.2.0` → `versionName 1.2.0`).
3. Кладёт оба APK в артефакт раннера **`lean-music-apks`**
   (Actions → выбранной сборки → Artifacts).

Запуск вручную: вкладка **Actions → Build and Release → Run workflow**.

## Создание релиза (GitHub Releases)

Релиз создаётся автоматически при пуше тега:

```bash
git tag v1.0.0
git push origin v1.0.0
```

После успешной сборки job `release` публикует релиз `v1.0.0` с APK
`Lean-Music-v1.0.0.apk` (через `gh release create`, заметки генерируются
автоматически). Повторный запуск того же тега обновляет ассет (`--clobber`).

### Подпись релизного APK (опционально)

По умолчанию релизный APK подписывается **debug-ключом** раннера — он
устанавливается на устройство, но не предназначен для Play Store. Ограничение
зафиксировано здесь намеренно: в репозитории нет и не должно быть никаких
ключей и паролей.

Чтобы подписывать своим ключом, добавьте в **Settings → Secrets and
variables → Actions** репозитория четыре секрета:

| Секрет | Содержимое |
|---|---|
| `LEAN_MUSIC_KEYSTORE_B64` | base64-строка вашего `.jks` |
| `LEAN_MUSIC_STORE_PASSWORD` | пароль keystore |
| `LEAN_MUSIC_KEY_ALIAS` | alias ключа |
| `LEAN_MUSIC_KEY_PASSWORD` | пароль ключа |

Создание keystore:

```bash
keytool -genkeypair -v -keystore lean-music.jks -keyalg RSA \
  -keysize 2048 -validity 10000 -alias lean-music
# Linux:  base64 -w0 lean-music.jks
# macOS:  base64 -i lean-music.jks
```

Workflow подхватит секреты автоматически при следующей сборке тега.

## Структура проекта

```
app/src/main/java/com/leanmusic/app/
├── MainActivity.kt            # единственная Activity, edge-to-edge
├── data/
│   ├── Track.kt               # модель трека + маппинг в MediaItem
│   └── MusicRepository.kt     # скан MediaStore по всем внешним томам
├── playback/
│   └── MusicService.kt        # MediaSessionService (ExoPlayer + уведомление)
├── ui/
│   ├── LeanMusicApp.kt        # корень: поток разрешений
│   ├── LeanMusicViewModel.kt  # состояние библиотеки и MediaController
│   ├── LibraryScreen.kt       # список + состояния scanning/empty/error
│   ├── MiniPlayer.kt          # нижняя панель с транспортными кнопками
│   ├── PermissionScreens.kt   # обоснование доступа и экран отказа
│   └── theme/                 # Material 3 (спокойная палитра, скругления)
└── res/                       # строки (en/ru), тема, вектор-иконки
```
