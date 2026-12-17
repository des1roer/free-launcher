# Free Launcher — журнал работ

## 2026-11-27 — 2026-11-28: что сделано

### Лаунчер (этот репозиторий)

- **Каталог** (`Catalog.kt`): VCMI, NFSU1, NFSU2, NFS Most Wanted (2005), OpenMW, DevilutionX.
  Fallout 2 CE убран (2026-11-27, просьба пользователя; данных игры на ПК нет, репо не склонирован).
- **Выбор APK** (`AssetSelector.kt`): `CortexA720FastAssetSelector` (три NFS) берёт `*embedded*.apk`
  (игра внутри) на любом устройстве, иначе light; a720-fast — только Xiaomi 15T.
  `PreferredNameAssetSelector` (VCMI/OpenMW/DevilutionX) — по подстрокам, у всех трёх выбирается сборка с данными.
  Проверено прогоном селекторов на реальных именах ассетов: полная версия ставится у всех, кроме NFS MW.
- **Скачанный APK удаляется** после записи в сессию PackageInstaller (`ApkInstaller.kt`) — embedded до ~2 ГБ.
- **Автообновление самого лаунчера** (по образцу `nfsu2-recompiled/.../ReleaseUpdates.java`):
  `update/` (`ReleaseVersion`, `ReleaseNotes`, `SelfUpdateRepo`, `SelfUpdater`), `ui/SelfUpdateViewModel.kt`,
  `ui/SelfUpdateDialogs.kt`. Проверка при запуске (кеш 6 ч) и кнопка «Обновления»; диалог о новом теге — один раз;
  APK принимается только из релиза `des1roer/free-launcher` того же тега; «Что нового» после обновления.
  В отличие от NFSU2 ставит APK сам, а не открывает браузер.
- **README**: описание, как работает, UML (Mermaid) — коммит пользователя `60e06b2 uml`.
- **GitHub Pages**: `index.html` + `.nojekyll` в корне `main`, https://des1roer.github.io/free-launcher/ —
  кнопка ведёт на `releases/latest/download/free-launcher.apk` (с 2026-12-11 в каждом релизе есть копия APK под
  этим именем, версию страница берёт из API).
- **Описание репо**: Website = ссылка на Pages, она же в description.
- **Релизы**: v0.2.0, v0.3.0 (embedded-сборки, удаление Fallout 2), **v0.4.0 — текущий latest**
  (автообновление). Все подписаны одним ключом (SHA-256 `5100506536945d57…2866e6e`, см. автопамять
  `release-signing-keystore`). Тесты: 22/22.
- `pik.txt` — черновик анонса для Пикабу, **не закоммичен** намеренно.

### Репозитории игр (по явному подтверждению пользователя 2026-11-27 публиковать сборки с файлами игр)

| Репо | Последний релиз | Что в нём |
|---|---|---|
| nfsu2-recompiled | 1.0.45 | + `...-arm64-v8a--embedded.apk` (1,9 ГБ, собран `-PnfsGameData=C:/games/nfsu2`), light, light-a720-fast-pgo |
| nfsmwpc-recompiled | 1.1.0 (новый) | embedded только `.apk.7z` (APK 3,3 ГБ > лимита GitHub 2 ГБ), `--light.apk` (дособран 2026-11-28), `--light-a720-fast.apk` |
| nfsu1-recompiled | v1.1.0 | `NFSU1-embedded.apk` (1,35 ГБ), light, light-a720-fast — не трогали |
| DevilutionX | 1.0.0 | `DevilutionX-ru-arm64.apk` (704 МБ) уже с MPQ — не трогали |
| vcmi | 1.1.0 | `vcmi-bundled-h3data-arm64-v8a.apk` — не трогали |
| OpenMW-Android | v1.0.0 | embedded Morrowind + light — не трогали |

В `nfsmwpc-recompiled/memory.md` дописаны записи (не закоммичены — в том репо правило «не коммитить без просьбы»).
В `nfsu2-recompiled` записан и запушен `memory.md` (коммит `d29fbde`); там же остались чужие незакоммиченные правки — не трогали.

### POCO Pad (serial `adb-19279312-zphBYE._adb-tls-connect._tcp`, PIN-блокировка)

- Free Launcher: стоит **тестовая сборка 0.2.9** (versionCode 3, новый код автообновления, release-ключ) —
  для проверки, что она сама предложит v0.4.0.
- NFSU1: light 0.2.12 поставлен через adb; файлы игры залиты в `/storage/emulated/0/nfsu1` (1,2 ГБ из
  `C:/games/Need for Speed Underground`, без AutoRun/uniws/dimap/patches); выдан `MANAGE_EXTERNAL_STORAGE`.
- NFS MW: light 0.1.17 (поставлен через лаунчер, без данных игры).

## 2026-11-28 (после v0.4.0)

- **v0.5.0 (latest)**: удаление игр («Удалить» → PackageInstaller.uninstall, `REQUEST_DELETE_PACKAGES`) и, по галочке,
  их папок в общей памяти (`sharedDataDirs` в `Catalog.kt`: nfsu1, nfsu2, nfsmw, omw) — нужен `MANAGE_EXTERNAL_STORAGE`,
  запрашивается в момент удаления; «Удалить файлы», если игры нет, а папка осталась. Исправлено падение на Android 8–11
  (`Build.SOC_*` есть только с API 31).
- **NFS MW с игрой (в `main`, не в релизе)**: селектор берёт `.apk.7z`, `ArchivedApk` (commons-compress 1.28.0 + xz 1.10)
  стримит APK прямо в сессию PackageInstaller, проверка места, `Unpacking` с прогрессом. Установка перенесена с главного
  потока (был риск ANR на 1–2 ГБ APK), сессия отменяется при ошибке записи. Реальный архив MW распакован на ПК — SHA-256
  совпал с исходным APK (`d882abe3…`, 3 323 488 457 байт, 134 с).
- **Не проверено**: примет ли Android APK 3,3 ГБ (POCO Pad не был подключён). До проверки релиз 0.6.0 не выпускать —
  иначе лаунчеры 0.5.0 сами обновятся и MW вместо light получит ошибку, если установка не пройдёт.

## 2026-12-11 — Icewind Dale (ветка `feature/icewind-dale`, PR)

- Каталог: `iwdee` → `des1roer/iwd-gold` (публичный), пакет `com.beamdog.icewinddale`, `SplitArchiveAssetSelector`.
- Релиз `v2.6.6.13-gold`: APK 2 709 469 959 байт (SHA-256 `41d83ebf…`) в 7z из двух томов `.7z.001`/`.7z.002`
  (2,5 ГБ — LZMA2 почти не сжимает, в один ассет < 2 ГБ не влезает).
- `SplitArchive.volumes` собирает тома, `ApkDownloader.downloadAll` качает их с общим прогрессом,
  `ArchivedApk.open(volumes)` читает через `MultiReadOnlySeekableByteChannel`. Реальные тома распакованы на ПК
  commons-compress 1.28 — SHA-256 совпал с исходным APK.
- **Не проверено на устройстве.** На POCO Pad игра стоит с подписью AOSP testkey, APK из релиза подписан `iwd-mod.jks` —
  обновление поверх упадёт с INSTALL_FAILED_UPDATE_INCOMPATIBLE (после скачивания 2,5 ГБ).
- Место на устройстве: тома 2,5 ГБ + APK 2,7 ГБ на пике, после первого запуска игра распаковывает OBB (~3 ГБ).

## 2026-12-11 — каталог в JSON (ветка `feature/remote-catalog`, PR)

- `Catalog.kt` удалён, список игр — `catalog/catalog.json` (встраивается в APK как `assets/catalog.json`
  через `sourceSets.main.assets.srcDir`). `CatalogSource` при запуске качает
  `raw.githubusercontent.com/des1roer/free-launcher/main/catalog/catalog.json`, кеширует в prefs `catalog`;
  без сети — кеш или встроенная копия. Правка `catalog/` не запускает релиз (не в `paths` release.yml).
- Селекторы в JSON: `auto` (по умолчанию: `.apk` / `.7z` / тома `.7z.001`), `preferred`, `cortex-a720`.
  `SplitArchiveAssetSelector` заменён `AutoAssetSelector`. Неверные записи пропускаются; `sharedDataDirs`
  проверяются на `[A-Za-z0-9_-]+` (их стирает «Удалить»).
- **Icewind Dale в JSON не перенесена**: это платная игра Beamdog из репака, публичный лаунчер раздавал бы её
  всем. BG:EE/BG2:EE по той же причине не добавлялись (просьба пользователя, отказ).

## Не сделано / не проверено

- **Автообновление на устройстве не проверено.** Шаг: разблокировать POCO Pad, открыть Free Launcher (0.2.9) →
  должен появиться «Доступна версия v0.4.0» → «Обновить» → после установки «Обновлено до v0.4.0».
- Экран NFSU1 с залитой папкой не видели (планшет заблокировался) — по коду `LauncherActivity.refresh()`
  проверки должны пройти; запуск гонки не проверен.
- Embedded-сборки NFSU1/NFSU2 через лаунчер на устройстве не ставились.
- **NFS MW без данных игры** через лаунчер. Идея: отдельный архив данных частями < 2 ГБ + распаковка в
  `/storage/emulated/0/nfsmw` (нужно «доступ ко всем файлам»). Пользователь ещё не решил.
- UML в README не отрендерен локально (npm ECONNRESET на пакете `mermaid`) — проверить вид на github.com.
- Уже установленная light-версия игры не заменяется на embedded автоматически (лаунчер сравнивает только тег).

## Команды

```bash
# сборка и тесты
./gradlew.bat clean testDebugUnitTest assembleRelease
# подпись/версия
BT=$(ls -d C:/Android/Sdk/build-tools/* | sort -V | tail -1)
"$BT/apksigner.bat" verify --print-certs app/build/outputs/apk/release/app-release.apk | grep SHA-256
# релиз делает .github/workflows/release.yml: каждый push в main, где менялся код (app/, gradle), поднимает
# minor от последнего тега, собирает с подписью из секретов RELEASE_*, сверяет сертификат и публикует vX.Y.Z
# (free-launcher-X.Y.Z.apk + free-launcher.apk). Ручной запуск с patch/major:
gh workflow run release -R des1roer/free-launcher -f bump=patch
# версия в app/build.gradle.kts (0.5.0) — только значение по умолчанию для локальных сборок

# adb (Git Bash: обязательно MSYS_NO_PATHCONV=1, иначе пути /storage/... ломаются)
export MSYS_NO_PATHCONV=1
ADB=C:/Android/Sdk/platform-tools/adb.exe; S=adb-19279312-zphBYE._adb-tls-connect._tcp
"$ADB" -s $S shell dumpsys trust | grep -o "deviceLocked=[0-9]"
"$ADB" -s $S shell screencap -p /sdcard/s.png && "$ADB" -s $S pull /sdcard/s.png   # exec-out портит PNG
"$ADB" -s $S shell uiautomator dump /sdcard/ui.xml && "$ADB" -s $S pull /sdcard/ui.xml
```

Временные файлы сессии: `C:\Users\des\AppData\Local\Temp\fl-test` (APK, заметки к релизам, скрипты) — можно удалить.
