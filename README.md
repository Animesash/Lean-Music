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
| `applicationId` | `com.lean.music.app` |
| `minSdk` / `targetSdk` / `compileSdk` | 26 / 35 / 35 |
| Текущая версия | `versionName 0.1.0-alpha`, `versionCode 10001` (в `gradle.properties`) |
| Язык / UI | Kotlin 2.0.21, Jetpack Compose + Material 3 |
| Сборка | Gradle 8.9 (wrapper), AGP 8.7.2, JDK 17 |
| Библиотеки | Compose BOM 2024.09.00, Media3 1.4.1 |
| Release | R8 minify + resource shrinking, подпись release-keystore (см. ниже) |

## Разрешения и зачем они нужны

| Разрешение | Зачем |
|---|---|
| `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (до Android 12) | Чтение списка аудиофайлов из MediaStore. Запрашивается только после обоснования на первом запуске. |
| `POST_NOTIFICATIONS` (Android 13+) | Показ системного медиа-уведомления с кнопками управления. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Фоновое воспроизведение в mediaPlayback-сервисе Media3. |
| `INTERNET` | **Не запрашивается** — приложение намеренно офлайн. |

## Иконка приложения

Источник — архив [`lean-music-icon-pack.zip`](lean-music-icon-pack.zip) в
репозитории (не изменяется). Архив содержал **мокапы** (икона на размытом
фоне), поэтому из него извлечён чистый знак «двойная нота» и сгенерированы
итоговые ресурсы:

- **adaptive icon**: `mipmap-anydpi-v26/` (Android 8–12) и
  `mipmap-anydpi-v33/` (Android 13+ — добавлен слой `<monochrome>` для
  тематических иконок; на API 26–32 этот тег намеренно не используется);
- **плотности mdpi–xxxhdpi**: `ic_launcher.png` (48–192),
  `ic_launcher_round.png`, `ic_launcher_foreground.png` (108–432 px,
  прозрачный фон, нота внутри safe zone 66 dp — без обрезки и лишних
  отступов);
- **цвет фона** `#3C475B` — `values/colors.xml → ic_launcher_background`;
  фон однородный, поэтому иконка одинаково читается на светлой и тёмной
  оболочках лаунчера;
- `playstore/icon_512.png` — исправленный full-bleed значок 512×512 для
  Play Console (в архиве лежит мокап 1024×1024 с фотофоном — для Play он
  не подходит).

## Локальная сборка

Требования: **JDK 17** и **Android SDK** (Android Studio подходит как
поставщик SDK). Из корня репозитория:

```bash
# APK для отладки (debug-подпись, ставится на любое устройство)
./gradlew assembleDebug
# Результат: app/build/outputs/apk/debug/app-debug.apk

# Release-вариант с R8/minify. Локально БЕЗ переменных окружения подписи
# получается НЕПОДПИСАННЫЙ APK (проверка конфигурации/размера); подписанный
# release собирается только в CI при наличии секретов подписи.
./gradlew assembleRelease
# Результат: app/build/outputs/apk/release/app-release-unsigned.apk

# Установка на подключённое устройство
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Примечание: Gradle-дистрибутив и все зависимости скачиваются автоматически
при первом запуске wrapper'а.

## Сборка в GitHub Actions

Workflow [`.github/workflows/android.yml`](.github/workflows/android.yml):

1. Ставит JDK 17 (Temurin) на GitHub-раннере.
2. **Push/PR в ветку** — собирает `assembleDebug` и `assembleRelease`
   (release без секретов — **неподписанный**, это проверка R8/размера;
   артефакт `lean-music-apks`). Debug-сборка всегда работает, секреты не
   нужны.
3. **Тег `v*`** — дополнительно проверяет наличие всех четырёх секретов
   подписи: если их нет, запуск **завершается явной ошибкой** с перечнем
   недостающих секретов (debug-подпись вместо release **не подставляется**).
   При наличии секретов собирает подписанные `assembleRelease` +
   `bundleRelease` (AAB).
4. Размеры всех артефактов публикуются в annotations запуска
   (Actions → сборка → Artifacts/Annotations).
5. После успешной сборки тега job `release` публикует GitHub Release
   с APK и AAB.

Запуск вручную: вкладка **Actions → Build and Release → Run workflow**.

## Версия и выпуск обновлений

- `versionName` и `versionCode` хранятся в **`gradle.properties`**
  (`appVersionName`, `appVersionCode`) — это единственный источник истины
  для локальных и веточных сборок; при выпуске тега `versionName`
  берётся из имени тега (`v0.1.0-alpha` → `0.1.0-alpha`), а `versionCode` —
  всегда из `gradle.properties` закоммиченного в тег коммита.
- **Перед каждым релизом увеличивайте `appVersionCode`** (целое число,
  строго больше предыдущего). Опубликованный релиз `v1.0.0` имел
  `versionCode 10000`, текущая заготовка — `10001`; перед публикацией
  сверьте это с уже опубликованными сборками (GitHub Releases → APK).
- Android принимает обновление поверх установленной версии только при
  одновременном совпадении: тот же `applicationId`, тот же ключ подписи и
  **больший** `versionCode`. Поэтому: не меняйте package name, всегда
  подписывайте всеми релизами один и тот же keystore и не пропускайте
  номера `versionCode`.

## Подпись release-сборок

Все релизы подписываются **одним и тем же** release-keystore и одним alias —
это идентичность приложения для обновлений. Ключи и пароли в репозитории
запрещены (`.gitignore` покрывает `*.jks`, `*.keystore`, `*.p12`, `*.pem`,
`keystore.properties`); в Git хранится только base64-секрет keystore в
GitHub Secrets.

### Требуемые GitHub Secrets

Добавляются один раз: **Settings → Secrets and variables → Actions** вашего
репозитория.

| Секрет | Содержимое |
|---|---|
| `LEAN_MUSIC_KEYSTORE_B64` | base64-кодировка файла keystore (одна строка) |
| `LEAN_MUSIC_STORE_PASSWORD` | пароль keystore |
| `LEAN_MUSIC_KEY_ALIAS` | alias ключа (один alias на все релизы) |
| `LEAN_MUSIC_KEY_PASSWORD` | пароль ключа |

### Однократное создание keystore (делает владелец репозитория)

```bash
keytool -genkeypair -v -keystore lean-music.jks -keyalg RSA \
  -keysize 2048 -validity 10000 -alias lean-music
# base64 для секрета (одна строка):
#   Linux: base64 -w0 lean-music.jks
#   macOS: base64 -i lean-music.jks
```

**Резервное хранение (обязательно):** сохраните `lean-music.jks` и пароли в
надёжном месте вне Git (менеджер паролей, офлайн-копия). Потеря keystore
означает, что **вы больше не сможете выпускать обновления** для уже
установленных пользователей — новый ключ создавать нельзя, пока вы не
решите сменить идентичность приложения. Один и тот же keystore используется
для всех будущих релизов; workflow только декодирует его во временную папку
раннера и не пишет секреты в логи.

## Создание релиза (GitHub Releases)

1. Убедитесь, что все четыре Secrets из раздела «Подпись» добавлены.
2. Увеличьте `appVersionCode` в `gradle.properties` (и при желании
   обновите `appVersionName`).
3. Запушьте изменения и дождитесь зелёной сборки ветки.
4. Поставьте и запушьте тег:

```bash
git tag v0.1.0-alpha
git push origin v0.1.0-alpha
```

5. Если секреты не настроены — запуск упадёт с понятной ошибкой, перечисляющей
   недостающие секреты (релиз не публикуется). При успехе публикуется релиз
   `v0.1.0-alpha` с ассетами:
   - `Lean-Music-v0.1.0-alpha.apk` — подписан, для прямой установки;
   - `Lean-Music-v0.1.0-alpha.aab` — Android App Bundle для Play Console.

Повторный запуск того же тега обновляет ассеты (`--clobber`).

## Размеры артефактов

Workflow публикует точные размеры каждого APK/AAB в annotations запуска
(Actions → сборка → Annotations). Замеры коммита с R8-оптимизацией
(сборка `038dee7`, CI, 2026-12-19):

| Артефакт | Было (без R8) | Стало (R8 + shrink + иконка) | Δ |
|---|---|---|---|
| Release APK | 9 249 001 Б (`v1.0.0`) | **2 100 785 Б** (неподписанный, та же конфигурация) | **−77,3 %** |
| Debug APK | 12 952 098 Б | **12 238 815 Б** | −5,5 % (удалён `ui-tooling`) |

Подписанный release-APK/AAB тега будут примерно такого же размера
(подпись добавляет ~1 КБ). Оптимизации не влияют на функциональность:
R8-правила для Compose/Media3 поставляются внутри их AAR (consumer rules),
нужных keep-правил проекту пока не требуется.

## Структура проекта

```
app/src/main/java/com/lean/music/app/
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
└── res/                       # строки (en/ru), тема, UI-векторы,
                               # launcher-иконки (adaptive v26/v33 + плотности)
```
