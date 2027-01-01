# Free Launcher

Android-лаунчер для каталога игровых портов с открытым исходным кодом. Показывает
список игр, проверяет последний релиз на GitHub, скачивает и устанавливает/обновляет
APK, запускает установленную игру — без Google Play и без ручного поиска релизов.

## Каталог

Список игр лежит в [`catalog/catalog.json`](catalog/catalog.json). Лаунчер при запуске скачивает его
из `main` (raw.githubusercontent.com), запоминает и показывает; без сети — последнюю скачанную копию
или ту, что встроена в APK при сборке. Чтобы добавить игру, достаточно закоммитить запись в
`catalog.json` — новая версия лаунчера для этого не нужна.

- VCMI (Герои Меча и Магии III)
- Need for Speed Underground
- Need for Speed Underground 2
- Need for Speed Most Wanted (2005)
- OpenMW (Morrowind)
- DevilutionX (Diablo)
- Baldur's Gate: Enhanced Edition
- Baldur's Gate II: Enhanced Edition
- Icewind Dale: Enhanced Edition
- Planescape: Torment: Enhanced Edition
- XCOM 2 Collection
- Sid Meier's Civilization VI

Формат записи:

```json
{
  "id": "devilutionx",
  "name": "DevilutionX (Diablo)",
  "repo": "https://github.com/des1roer/DevilutionX",
  "package": "org.diasurgical.devilutionx",
  "sharedDataDirs": [],
  "assets": { "selector": "auto", "mustContain": ["arm64"], "prefer": [] }
}
```

- `id`, `name`, `repo` (ссылка на GitHub или `owner/repo`), `package` — обязательны.
- `sharedDataDirs` — папки игры в корне общей памяти, которые «Удалить» стирает вместе с игрой;
  только простые имена (`[A-Za-z0-9_-]+`).
- `assets` можно не указывать. `selector`:
  - `auto` (по умолчанию) — ставит то, что есть в последнем релизе: `.apk`, APK или набор
    split-APK `.apks` в `.7z` или 7z, разбитый на тома `.7z.001`, `.7z.002`, …; архив предпочитается обычному APK, arm64 — прочим
    сборкам, `armeabi-v7a`/`x86` не берутся никогда;
  - `preferred` — только `.apk`, с фильтром `mustContain` и приоритетом `prefer`;
  - `cortex-a720` — правило NFS-портов (embedded/`.apk.7z`, light, a720-fast для Xiaomi 15T).

  `mustContain` — подстроки, которые обязаны быть в имени файла, `prefer` — подстроки по приоритету.
- `obbPatch` — для игр, к которым репозиторий выпускает набор читов для OBB (как `xcom2-gold`):
  `.zip` с `payload/regions.txt`, `payload/known.txt` и `payload/mod/`. `files` — имена OBB-файлов в
  `Android/obb/<package>` в том порядке, в каком их нумерует `regions.txt`. Лаунчер смотрит все
  релизы: саму игру берёт из самого нового, где `assets` её находит, а набор — из самого нового
  с `.zip`. Порядок: «Установить» (игра) → «Играть» один раз, чтобы игра распаковала OBB →
  «Установить читы»: лаунчер проверяет каждый блок и пишет его на место, не меняя размер файлов
  (`ObbPatchKit`). Писать в чужой `Android/obb` можно, пока у лаунчера есть разрешение на
  установку приложений.
- Запись с ошибкой (нет поля, неизвестный `selector`, повтор `id`, плохое имя папки) пропускается,
  остальные игры работают.

## Как это работает

1. `GitHubReleaseApi` запрашивает последний релиз репозитория игры на GitHub.
2. `AssetSelector` выбирает подходящий APK-ассет из релиза: сборка со встроенными
   файлами игры — `*embedded*.apk` или, если APK больше лимита GitHub в 2 ГБ (NFS Most
   Wanted, 3,3 ГБ), `.apk.7z`, а если и архив не влезает в 2 ГБ, — 7z,
   разбитый на тома `.7z.001`, `.7z.002`, … (`SplitArchive` находит все тома); иначе — сборка без данных с учётом ABI/CPU-профиля
   устройства (см. `DeviceProfile`).
3. `ApkDownloader` скачивает APK, `ApkInstaller` ставит его через `PackageInstaller`.
   APK из `.apk.7z` (`ArchivedApk`, Apache Commons Compress) распаковывается потоком
   прямо в сессию установки, без промежуточного файла: на пике нужно место под архив и
   под сам APK. Тома скачиваются по очереди и читаются как один архив
   (`MultiReadOnlySeekableByteChannel`), без склейки на диске. Если в архиве лежит `.apks`
   (zip из `base.apk` и split-APK), каждый APK из него пишется в ту же сессию отдельным
   сплитом, тоже потоком. Перед распаковкой проверяется свободное место.
4. `InstalledTagStore` запоминает (в `SharedPreferences`) тег установленного релиза для
   каждой игры, чтобы при следующем запуске можно было понять, вышло ли обновление —
   `versionName` самой игры для этого не годится, т.к. не все порты синхронизируют его
   с тегом релиза.
5. `LaunchHelper` запускает установленную игру по `packageId`.
6. Сам лаунчер при запуске (не чаще раза в 6 часов) и по кнопке «Обновления» проверяет
   релизы `des1roer/free-launcher`, предлагает новую версию, скачивает и ставит её, а после
   обновления показывает, что нового.
7. Кнопка «Удалить» в карточке удаляет игру через системный `PackageInstaller` (Android
   просит подтверждение) и, если отмечено, папки игры в общей памяти
   (`/storage/emulated/0/nfsu1`, `nfsu2`, `nfsmw`, `omw`), которые Android при удалении
   приложения не трогает. Для этого лаунчер просит «Доступ ко всем файлам». Если игры уже
   нет, а папка осталась, в карточке есть «Удалить файлы».

### Компоненты

```mermaid
classDiagram
    direction LR
    class MainActivity {
        запрос разрешения на установку
    }
    class MainScreen {
        карточки игр
        диалоги обновления лаунчера
    }
    class CatalogViewModel {
        +refreshOne(entry)
        +onPrimaryAction(entry)
        +resumeAfterInstallPermission(entry, file, tag)
    }
    class SelfUpdateViewModel {
        +check(manual)
        +startUpdate(tag, apk)
        +closeWhatsNew()
    }
    class CatalogSource {
        +local() List~CatalogEntry~
        +fetchRemote() List~CatalogEntry~
    }
    class CatalogEntry {
        +id
        +githubRepo
        +packageId
        +assetSelector
    }
    class AssetSelector {
        <<interface>>
        +select(assets, device) ReleaseAsset
    }
    class PreferredNameAssetSelector
    class CortexA720FastAssetSelector
    class DeviceProfile {
        +current KnownDevice
    }
    class GitHubReleaseApi {
        +fetchLatestRelease(owner, repo)
        +fetchReleaseByTag(owner, repo, tag)
    }
    class SelfUpdater {
        +latest(force) SelfRelease
        +pendingWhatsNew() String
        +notes(tag) String
    }
    class PackageInspector {
        +installedVersion(packageId)
    }
    class InstalledTagStore {
        +get(entryId)
        +set(entryId, tag)
    }
    class ApkDownloader {
        +download(asset, onProgress) File
    }
    class ApkInstaller {
        +install(file, entryId, tag)
    }
    class InstallResultReceiver
    class CatalogEventBus {
        +events SharedFlow~InstallOutcome~
    }
    class LaunchHelper {
        +launch(context, packageId)
    }
    class PackageRemover {
        +uninstall(packageId, entryId)
    }
    class GameDataStore {
        +existing(entry) List~GameDataDir~
        +delete(entry) List~String~
    }

    MainActivity --> MainScreen
    MainScreen --> CatalogViewModel
    MainScreen --> SelfUpdateViewModel
    CatalogViewModel --> CatalogSource
    CatalogSource ..> CatalogEntry : catalog.json
    CatalogEntry --> AssetSelector
    AssetSelector <|.. PreferredNameAssetSelector
    AssetSelector <|.. CortexA720FastAssetSelector
    CatalogViewModel --> DeviceProfile
    CatalogViewModel --> GitHubReleaseApi
    CatalogViewModel --> PackageInspector
    CatalogViewModel --> InstalledTagStore
    CatalogViewModel --> ApkDownloader
    CatalogViewModel --> ApkInstaller
    CatalogViewModel --> LaunchHelper
    CatalogViewModel --> PackageRemover
    CatalogViewModel --> GameDataStore
    PackageRemover ..> InstallResultReceiver : результат удаления
    SelfUpdateViewModel --> SelfUpdater
    SelfUpdateViewModel --> ApkDownloader
    SelfUpdateViewModel --> ApkInstaller
    SelfUpdater --> GitHubReleaseApi
    ApkInstaller ..> InstallResultReceiver : результат PackageInstaller
    InstallResultReceiver --> CatalogEventBus
    CatalogEventBus ..> CatalogViewModel : InstallOutcome
    CatalogEventBus ..> SelfUpdateViewModel : InstallOutcome
```

### Установка игры

```mermaid
sequenceDiagram
    actor User as Пользователь
    participant VM as CatalogViewModel
    participant GH as GitHubReleaseApi
    participant Sel as AssetSelector
    participant Store as InstalledTagStore
    participant DL as ApkDownloader
    participant Inst as ApkInstaller
    participant PI as PackageInstaller (Android)
    participant RX as InstallResultReceiver
    participant Bus as CatalogEventBus

    VM->>GH: fetchLatestRelease(owner, repo)
    GH-->>VM: tag и список ассетов
    VM->>Sel: select(assets, DeviceProfile.current)
    Sel-->>VM: APK или null
    VM->>Store: get(entryId)
    Note over VM: NotInstalled, UpdateAvailable, UpToDate или Error
    User->>VM: «Установить» / «Обновить»
    VM->>DL: download(asset)
    DL-->>VM: файл в cacheDir, прогресс по ходу
    alt нет разрешения на установку
        VM-->>User: «Открыть настройки»
        User->>VM: разрешение выдано
    end
    VM->>Inst: install(file, entryId, tag)
    Inst->>PI: сессия, запись APK, commit
    Note over Inst: скачанный файл удаляется
    PI->>RX: STATUS_PENDING_USER_ACTION
    RX->>User: системное окно «Установить?»
    User->>PI: подтверждение
    PI->>RX: STATUS_SUCCESS или ошибка
    RX->>Bus: InstallOutcome
    Bus->>VM: Success(entryId, tag)
    VM->>Store: set(entryId, tag)
    VM->>VM: refreshOne → UpToDate, кнопка «Играть»
```

### Состояния карточки игры

```mermaid
stateDiagram-v2
    [*] --> Checking
    Checking --> NotInstalled: пакета нет
    Checking --> UpToDate: сохранённый тег = последний
    Checking --> UpdateAvailable: тег отличается
    Checking --> Error: нет подходящего APK или сети
    NotInstalled --> Downloading: «Установить»
    UpdateAvailable --> Downloading: «Обновить»
    Downloading --> AwaitingInstallPermission: нет разрешения
    Downloading --> Installing
    Downloading --> Unpacking: скачан .apk.7z
    Unpacking --> Installing: APK записан в сессию
    Unpacking --> Error: нет места или архив повреждён
    AwaitingInstallPermission --> Unpacking: разрешение выдано, это архив
    Downloading --> Error: загрузка упала
    AwaitingInstallPermission --> Installing: разрешение выдано
    Installing --> Checking: успех
    Installing --> Error: отказ или ошибка установки
    Error --> Checking: «Повторить»
    UpToDate --> UpToDate: «Играть» запускает игру
    UpToDate --> Deleting: «Удалить»
    UpdateAvailable --> Deleting: «Удалить»
    NotInstalled --> Deleting: «Удалить файлы»
    Deleting --> Checking: приложение и файлы удалены или удаление отменено
    Deleting --> Error: не удалось удалить
```

### Выбор APK для портов NFS

```mermaid
flowchart TD
    A[APK из последнего релиза с нужным ABI] --> B{Есть *embedded*.apk?}
    B -- да --> E[embedded: игра внутри, любое устройство]
    B -- нет --> Z{Есть .apk.7z?}
    Z -- да --> Y[архив: распаковка при установке, любое устройство]
    Z -- нет --> C{Устройство — Xiaomi 15T?}
    C -- да --> F{Есть a720-fast?}
    F -- да --> G[light-a720-fast]
    F -- нет --> H[light]
    C -- нет --> H
```

### Обновление самого лаунчера

```mermaid
sequenceDiagram
    actor User as Пользователь
    participant VM as SelfUpdateViewModel
    participant SU as SelfUpdater
    participant GH as GitHub des1roer/free-launcher
    participant Inst as ApkDownloader + ApkInstaller

    Note over VM: запуск лаунчера
    VM->>SU: pendingWhatsNew()
    opt versionCode вырос с прошлого запуска
        SU->>GH: релиз по тегу vX.Y.Z
        VM-->>User: «Обновлено до vX.Y.Z» и текст релиза
    end
    VM->>SU: latest(force = false)
    alt проверяли меньше 6 часов назад
        SU-->>VM: ответ из кеша
    else
        SU->>GH: releases/latest
        GH-->>SU: tag, текст, ассеты
        SU-->>VM: tag, текст, APK только из этого релиза
    end
    opt тег новее установленной версии и о нём ещё не сообщали
        VM-->>User: «Доступна версия vX.Y.Z»
        User->>VM: «Обновить»
        VM->>Inst: скачать APK и установить
        Inst-->>User: системное окно установки
        Note over User,Inst: лаунчер перезапускается уже новой версией
    end
    User->>VM: кнопка «Обновления»
    VM->>SU: latest(force = true)
    VM-->>User: новая версия, «Обновлений нет» или ошибка
```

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
