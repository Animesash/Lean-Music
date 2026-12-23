<p align="center">
  <img src="playstore/icon_512.png" alt="Логотип Lean Music" width="160">
</p>

<h1 align="center">Lean Music</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.0.21">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4" alt="Jetpack Compose + Material 3">
  <img src="https://img.shields.io/badge/Media3-1.4.1-28A8E9" alt="Media3 1.4.1">
  <img src="https://img.shields.io/badge/version-0.1.0--alpha-orange" alt="Version 0.1.0-alpha">
  <img src="https://img.shields.io/github/actions/workflow/status/Animesash/Lean-Music-arena-ai/android.yml?label=build&logo=github" alt="Build status">
</p>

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

## Roadmap

Что планируем добавить. Свой голос за приоритет — в
[Issues](https://github.com/Animesash/Lean-Music-arena-ai/issues).

**Библиотека и организация**

- [ ] Поиск по названию, исполнителю и альбому.
- [ ] Сортировка: по названию, исполнителю, длительности, дате добавления.
- [ ] Вкладки «Треки / Альбомы / Исполнители» — обзор библиотеки, а не один список.
- [ ] Плейлисты: создание, добавление треков, переименование.
- [ ] Избранное — сердечко и отдельный раздел с понравившимся.
- [ ] Режим «папки»: обход по директориям, как в файловом менеджере.
- [ ] Исключение папок из сканирования (подкасты, аудиокниги, звонки).

**Воспроизведение**

- [ ] Перемешивание (shuffle) и режимы повтора: один трек, весь список, выкл.
- [ ] Очередь воспроизведения: посмотреть и поменять местами прямо в плеере.
- [ ] Плавные переходы между треками (crossfade).
- [ ] Таймер сна — музыка остановится через N минут.
- [ ] Скорость воспроизведения от 0.5× до 2×.
- [ ] Эквалайзер, бас-бустер и виртуализация.
- [ ] История прослушивания — только на устройстве, ничего в сеть.

**Удобство и система**

- [ ] Виджет на главный экран с кнопками управления.
- [ ] Быстрая кнопка в шторке уведомлений (tile быстрых настроек).
- [ ] Поддержка Android Auto в автомобиле.
- [ ] Настройки: тема (светлая/тёмная/системная), поведение кнопок, язык.
- [ ] Скрывать отдельные треки из списка, не удаляя файлы.
- [ ] Редактирование тегов: название, исполнитель, обложка — без ПК.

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
