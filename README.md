# Free Launcher

Android-лаунчер для каталога игровых портов с открытым исходным кодом. Показывает
список игр, проверяет последний релиз на GitHub, скачивает и устанавливает/обновляет
APK, запускает установленную игру — без Google Play и без ручного поиска релизов.

## Каталог

Список игр зашит в коде ([`Catalog.kt`](app/src/main/java/io/github/des1roer/freelauncher/catalog/Catalog.kt)),
для каждой игры указан GitHub-репозиторий, Android `packageId` и правило выбора нужного
APK-ассета из релиза:

- VCMI (Герои Меча и Магии III)
- Need for Speed Underground
- Need for Speed Underground 2
- Need for Speed Most Wanted (2005)
- OpenMW (Morrowind)
- DevilutionX (Diablo)

Добавить новую игру — это одна запись в `Catalog.kt` и, при нестандартном именовании
релизных файлов, один новый `AssetSelector`.

## Как это работает

1. `GitHubReleaseApi` запрашивает последний релиз репозитория игры на GitHub.
2. `AssetSelector` выбирает подходящий APK-ассет из релиза: сборка со встроенными
   файлами игры (`embedded`), если она опубликована как `.apk`, иначе — сборка без
   данных с учётом ABI/CPU-профиля устройства (см. `DeviceProfile`).
3. `ApkDownloader` скачивает APK, `ApkInstaller` ставит его через `PackageInstaller`.
4. `InstalledTagStore` запоминает (в `SharedPreferences`) тег установленного релиза для
   каждой игры, чтобы при следующем запуске можно было понять, вышло ли обновление —
   `versionName` самой игры для этого не годится, т.к. не все порты синхронизируют его
   с тегом релиза.
5. `LaunchHelper` запускает установленную игру по `packageId`.
6. Сам лаунчер при запуске (не чаще раза в 6 часов) и по кнопке «Обновления» проверяет
   релизы `des1roer/free-launcher`, предлагает новую версию, скачивает и ставит её, а после
   обновления показывает, что нового.

## Требования

- Android 8.0+ (`minSdk 26`)
- Разрешённая установка из сторонних источников (приложение запрашивает
  `REQUEST_INSTALL_PACKAGES`)

Целевые устройства для тестирования: POCO Pad и Xiaomi 15T (см. `DeviceProfile.kt`).

## Сборка

```bash
./gradlew assembleDebug
./gradlew assembleRelease   # нужен keystore.properties для подписи
```
