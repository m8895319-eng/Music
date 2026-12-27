# NEXT MUSIC

Полноценный Android-проект музыкального приложения на **Kotlin + Jetpack Compose + Material 3 + Media3 ExoPlayer + Room + DataStore**. Интерфейс построен в тёмной палитре чёрного, графитового и фиолетового цветов, с градиентными обложками и адаптивной навигацией.

## Возможности

- Пять нижних разделов: **Главная**, **Поиск**, **Моя музыка**, **Радио / Миксы**, **Профиль**.
- Главная с приветствием, персональными подборками, миксом, недавними треками, новыми релизами, популярным, исполнителями, альбомами, жанрами и настроениями.
- Полноэкранный плеер и мини-плеер: play/pause, next/previous, seek, громкость, shuffle, repeat, очередь с удалением и изменением порядка, анимированная обложка, лайки/дизлайки, таймер сна и тексты демо-треков.
- Фоновое воспроизведение через `MediaSessionService`: уведомление и элементы управления на экране блокировки.
- Библиотека: любимые треки, пользовательские плейлисты с CRUD, сохранённые альбомы, любимые исполнители, история, статистика и офлайн-файлы.
- On-device рекомендации на основе лайков, дизлайков, recent plays, favorite artists, жанров и настроений.
- Поиск по трекам, исполнителям, альбомам, плейлистам, жанрам и mood; постоянная история через DataStore.
- Профиль, статистика, темы, качество звука, громкость и опциональная Firebase авторизация/синхронизация.
- Демо-каталог из **24 royalty-free синтезированных WAV-треков**, поэтому приложение не использует пиратский контент и не имитирует playback.

## Структура

```text
app/src/main/java/com/nextmusic/app/
├── MainActivity.kt                 # Compose entry point и notification permission
├── NextMusicApp.kt                 # Application + manual DI container
├── NextMusicRoot.kt                # NavHost, five tabs, mini player
├── core/                           # Theme, typography, cover artwork helpers
├── domain/model/                   # Pure Kotlin domain models
├── data/
│   ├── local/                      # Room entities, DAOs and database
│   ├── remote/                     # Demo catalog + optional Firebase integration
│   ├── store/                      # DataStore settings and search history
│   ├── playback/                   # Media3 service + MediaController wrapper
│   └── MusicRepository.kt          # Catalog, library, ratings, downloads, stats
└── ui/
    ├── components/                 # Reusable cards, lists, player and navigation
    ├── screens/                    # Home, Search, Library, Radio, Profile, details
    └── viewmodel/                  # Screen state and actions
```

`AppContainer` выполняет ручную DI без Hilt. `MusicRepository` является единым источником данных для Room/DataStore и RecommendationEngine. `PlaybackConnection` связывает UI с Media3 через `MediaController`, поэтому уведомление и UI разделяют один ExoPlayer.

## Демо-каталог и legale content

Все аудиофайлы находятся в `app/src/main/assets/audio/` и генерируются собственным скриптом `tools/generate_audio.py`. Это короткие синтезированные мелодии (12 секунд, mono PCM), созданные специально для проекта; сторонние copyrighted recordings не используются.

URI имеет формат:

```text
asset:///audio/t01.wav
```

Media3 `DefaultDataSource` поддерживает `asset:///` напрямую. Офлайн-загрузка копирует демо-audio во внутреннее хранилище приложения и переключает `streamUrl` на `file://` URI; исходный URL сохраняется для восстановления.

Для подключения licensed provider нужно реализоватьCatalogDataSource/Retrofit API и заменить seed `DemoCatalog`. В репозитории уже включены Retrofit, OkHttp и Gson, но сетевой каталог deliberately не подключён — demo mode выбран осознанно.

## Сборка APK

Требования: **JDK 17**, Android SDK 34 и Android Studio с AGP 8.5.2.

```bash
# из корня проекта
./gradlew assembleDebug
```

APK будет здесь:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Для release:

```bash
./gradlew assembleRelease
```

Сборка и unit-тесты можно запустить через GitHub Actions workflow `.github/workflows/build-debug.yml` или локально с JDK 17 и Android SDK 34.

## Spotify и Google Sign-In

`SpotifyCatalogDataSource` загружает метаданные через Spotify Web API. OAuth access token передаётся вызывающей стороне и не сохраняется в APK. Демо-каталог остаётся fallback, поэтому приложение не теряет работоспособность без подключения.

Spotify Web API не предоставляет полные audio-файлы стороннему плееру: в `streamUrl` может быть только 30-секундный preview. Полноценный стриминг требует официального Spotify Android SDK и подходящего Premium-аккаунта. Треки без preview помечаются unavailable плеером.

Кнопка **Войти через Google** в профиле currently является только UI. Для настоящего входа нужен Google OAuth Android client ID и backend для проверки ID token; подключённый Gmail в чате не используется для авторизации приложения.

## Firebase (опционально)

Приложение работает без Firebase в локальном guest/demo mode. Для облачной авторизации:

1. Создайте Firebase project и Android app с package `com.nextmusic.app`.
2. Добавьте `app/google-services.json`.
3. Раскомментируйте `id("com.google.gms.google-services")` в `app/build.gradle.kts`.
4. Синхронизируйте проект через `./gradlew :app:processDebugGoogleServices` или Android Studio.

Без `google-services.json` кнопки облака возвращают понятное сообщение об ошибке, а локальные функции продолжают работать. Firebase Auth supports email/password registration and login; Firestore stores liked track IDs and profile statistics for upload/restore.

## Проверки

```bash
python3 tools/validate_demo.py
python3 tools/generate_audio.py   # regenerates the demo WAV files
```

`app/src/test/.../RecommendationEngineTest.kt` содержит unit-тесты для dislike filtering, favorite artist scoring и similar-to-liked recommendations. Запуск: `./gradlew testDebugUnitTest` в среде с JDK/Android SDK.

## Адаптивность

Compose layouts use weight, horizontal carousels, scrollable player content and a cover sized from available width. Bottom navigation always contains exactly five destinations. Check phone, small-phone and tablet layouts in Android Studio Layout Previews or on devices.
