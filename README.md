<p align="center">
  <img src="playstore/icon_512.png" alt="Логотип Lean Music" width="160">
</p>

<h1 align="center">Lean Music</h1>

<p align="center">
  Минималистичный офлайн-аудиоплеер для Android, созданный для быстрого и
  удобного прослушивания музыки.
</p>

<p align="center">
  <img src="screenshots/onboarding.png" alt="Экран приветствия" width="240">
  &nbsp;&nbsp;
  <img src="screenshots/library.png" alt="Список треков" width="240">
</p>

## Скачать / Установка

<p align="center">
  <a href="https://github.com/Animesash/Lean-Music-arena-ai/releases/latest">
    <img src="screenshots/badge-github.png" alt="Скачать с GitHub" width="240">
  </a>
</p>

Все версии лежат на странице
[Releases](https://github.com/Animesash/Lean-Music-arena-ai/releases):
возьмите файл `Lean-Music-v*.apk` из последнего релиза — он подписан и
устанавливается напрямую. Требуется Android 8.0 и выше (`minSdk 26`).

Приложение в альфе: если что-то работает не так — напишите об этом в Issues,
это поможет его улучшить.

**Из файла.** Скачайте APK на телефон и откройте его. Android попросит
разрешить установку из неизвестных источников — это стандартная процедура
для приложений вне Play Store.

**С компьютера через adb** (если подключён телефон с включённой отладкой):

```bash
adb install -r Lean-Music-v0.1.0-alpha.apk
```

**Из исходников** — см. раздел «Сборка» ниже.

## Сборка

Нужны **JDK 17** и **Android SDK** (подойдёт Android Studio как поставщик
SDK). Из корня репозитория:

```bash
# APK для отладки (подписан debug-ключом, ставится на любое устройство)
./gradlew assembleDebug
# Результат: app/build/outputs/apk/debug/app-debug.apk

# Release с R8. Локально без переменных окружения подписи получается
# НЕПОДПИСАННЫЙ APK; подписанный release собирается в CI, где четыре
# секрета подписи обязательны для каждой сборки.
./gradlew assembleRelease
# Результат: app/build/outputs/apk/release/app-release-unsigned.apk
```

Gradle-дистрибутив и зависимости скачиваются автоматически при первом
запуске wrapper'а.
