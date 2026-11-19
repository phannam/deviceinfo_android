# Architecture

Based on the source in `app/` after completing
`docs/requirements/001-device-diagnostics.md`. The app uses XML layouts;
Compose is not part of the target architecture.

## Current Architecture

**What the app does**

- Device tab: hero card (device name, brand, model), hardware (`Build`,
  device name, bootloader state, Samsung vendor properties from `getprop`
  shown only when set), identifiers (Android ID, GSF ID,
  advertising ID, serial, fingerprint, IMEI, SIM serial, subscriber ID, MAC
  addresses, USB debugging, developer options), telephony
  (`TelephonyManager`), a hardware feature checklist (`PackageManager`), and
  video/audio codecs (`MediaCodecList`). Values guarded by
  `READ_PHONE_STATE` show "Tap to grant"; values Android blocks show
  "Restricted". Identifiers are excluded from the share report.
- System tab: hero card (Android version, codename, release date), build
  details, security (root check, SELinux, partitions, Treble, VNDK, system
  features list), kernel and runtime, status (uptime ticking every second,
  boot count, language, time zone), and Widevine DRM (`MediaDrm`). Build
  properties come from `getprop` (parsed by `SystemPropertiesParser`).
- Storage tab (`StorageFragment`, custom cards, not `InfoListFragment`): one card per volume with used %, a
  segmented bar (Apps & data / System & reserved / Free) and legend. System & reserved = `StorageStatsManager` total
  minus the `/data` `StatFs` size. Removable volumes come from `getExternalFilesDirs`. The UFS/eMMC chip is a
  best-effort `/sys/block` probe. Re-read on resume. Clean / Analyze open system storage settings until their
  screens land. No storage permission is needed.
- Storage scan mode is chosen by `BuildConfig.ALL_FILES_ACCESS` in `di/StorageScanModule`:
  - `true`: `AllFilesScanRepositoryImpl` + `AllFilesDataSource` walk the whole primary storage with `java.io.File`
    (`MANAGE_EXTERNAL_STORAGE` on 11+, READ/WRITE_EXTERNAL_STORAGE on 10 and lower; `Android/data|obb` skipped),
    delete with `File.delete()` and notify MediaScanner. Files are `FileSource.FILE_SYSTEM` with `file://` URIs.
  - `false`: the MediaStore + SAF scanner below. Remove `MANAGE_EXTERNAL_STORAGE` from the manifest with it.
- Storage scan (`StorageScanRepository`, singleton, shared by Analyze/Clean): MediaStore `Files` (needs
  `READ_MEDIA_*` on 33+, `READ_EXTERNAL_STORAGE` on 32 and lower; Android 11+ lists only media) plus a recursive
  walk of folders granted with `ACTION_OPEN_DOCUMENT_TREE` (persisted grants are the list). No
  `MANAGE_EXTERNAL_STORAGE`, no `QUERY_ALL_PACKAGES`: a launcher `<queries>` makes launcher apps visible for APK
  status. Duplicates group by size then SHA-256; APKs are parsed with `getPackageArchiveInfo` (content URIs copied
  to cache first).
  Duplicate groups are cached per scan and shrink on delete. Deletion (`FileDeleteDataSource`): SAF documents via
  `DocumentsContract.deleteDocument`; MediaStore files via `MediaStore.createDeleteRequest` consent on 30+, direct
  delete on 29 and lower (`WRITE_EXTERNAL_STORAGE` maxSdk 29 + `requestLegacyExternalStorage`).
  `StorageAnalysisActivity` (category donut, access card, findings) opens `StorageDetailActivity` per finding;
  finding rules live in the pure `StorageAnalyzer`.
  `StorageCleanActivity` groups Application cache (`AppCacheRepository`, needs Usage Access; read-only, tap opens
  App info), Empty files & folders, and APKs (old/installed pre-checked) via the pure `CleanListBuilder`.
- Network tab: hero (transport, SSID/operator, VPN, dBm), traffic since boot (`TrafficStats`), connection/link
  properties, Wi-Fi details and features, mobile data, and per-SIM cards (`READ_PHONE_STATE`); polled every 2 s by
  `NetworkRepositoryImpl`. SSID/BSSID stay hidden without location permission.
- CPU tab: hero, SoC (best-effort `SocCatalog` lookup), processor, core names
  (`CpuPartNames`), clusters, ABIs, governor, thermal status and headroom from
  `Build`, `PowerManager`, `getprop`, `/proc/cpuinfo`, and
  `/sys/devices/system/cpu`; a GPU section from an offscreen EGL context,
  the Vulkan feature version, and kgsl/gpusysfs; per-core current frequency
  polled every second while the tab is visible.
- Battery tab: hero (level, status, current, power), a live Power/Current chart over the last 2 minutes
  (60 samples, one per 2 s tick, kept in `BatteryViewModel` across tab switches), then Status, Electrical
  and Capacity cards. Data: sticky `ACTION_BATTERY_CHANGED` extras (live receiver), `BatteryManager`
  properties and `PowerManager.isPowerSaveMode` polled every 2 s while the tab is visible, plus design
  capacity from the hidden `PowerProfile` (reflection) and a sysfs `cycle_count` fallback before API 34.
  `BatteryParser` scales mA readings to µA and fixes the current sign from the status.
- Display tab: hero (display name, resolution, ppi, size, refresh rate, HDR,
  resolution class), then Screen (resolution, class, aspect ratio, estimated
  size, ppi, cutout), Refresh & color (rates, HDR types, HDR peak luminance
  from the deprecated `HdrCapabilities`, wide color gamut), Brightness &
  timeout (`Settings.System` brightness mode and screen-off timeout, no
  permission needed), Density (dpi bucket, xdpi/ydpi with dp, logical and
  scaled density, font scale, smallest width) and Window (app window size from
  a `WindowSnapshot` measured by the UI).
- Camera tab: horizontal camera cards (megapixels, facing, max resolution,
  focal length and aperture; back cameras first) with a note that OEMs may hide
  or merge lenses, then for the selected camera: Overview, Lens & focus
  (focal lengths, derived 35 mm equivalent and diagonal field of view,
  apertures, OIS, focus distances converted from diopters), Sensor (size,
  approximate optical format, pixel array and pixel size, ISO, exposure time),
  Exposure, focus & white balance, Image processing, Output (photo, video and
  thumbnail sizes open in a list sheet; streams, zoom, cropping) and a
  Capabilities checklist. Data: `CameraManager.getCameraCharacteristics`, read
  once per subscription; no CAMERA permission, so keys gated behind it read as
  unavailable. The selected camera index lives in `SavedStateHandle`.
- Temperature tab: hero (hottest zone with its rounded value as the badge,
  coolest and average, thermal status, zone count), then Overview (thermal
  status and headroom from `PowerManager`, battery temperature from the sticky
  battery broadcast, zone count, hottest, coolest, average) and one card per
  zone group (CPU, GPU, Battery & charging, PMIC, Board & skin, Chipset &
  other; grouped by kernel name in `TemperatureRowMapper.category`). Data:
  `/sys/class/thermal/thermal_zoneN/{type,temp}` polled every 2 s while the
  tab is visible; `ThermalZoneParser` scales milli/tenth/whole degrees and
  drops 0 and implausible readings. Many Android 10+ devices hide these files
  from apps, so the hero falls back to the battery temperature. Values follow
  the configured temperature unit.
- Memory tab: `ActivityManager.MemoryInfo` polled every 2 s while visible;
  internal storage from `StorageStatsManager` (default volume) on each
  resume.
- Screen Test tab: starts `ScreenTestActivity` (immersive, full brightness,
  cutout area covered) that draws 9 patterns with `ScreenTestPatternView`;
  the answers are kept in memory by `ScreenTestResultRepository`.
- Shares a plain-text report (Device + System + CPU + Network + Storage + Battery + Display + Camera + Temperature + Screen Test sections) through
  the system share sheet.

**Pattern: strict MVVM with Hilt**

```text
CpuFragment
  -> CpuViewModel   flow { getCpuInfo(); emitAll(observeFrequencies().map(rows)) }
  -> CpuRepository  getCpuInfo() (suspend) + observeFrequencies() (1 s ticker,
                    flowOn IO; emits [] and completes when unreadable)
  -> CpuInfoDataSource (Build, PowerManager) + GpuDataSource (EGL, Vulkan)
     + PlatformDataSource (getprop) + SysFsReader (/proc, /sys)
  -> CpuSysFsParser, SocCatalog, CpuPartNames, CpuRowMapper (all pure)

BatteryFragment
  -> BatteryViewModel   combine(observe(), 2 s tick) -> BatteryHistory,
                        + temperature unit + chart mode -> hero, chart, sections
  -> BatteryRepository  readExtras() once, then combine(batteryChanges() callbackFlow
                        receiver, 2 s properties ticker) -> BatteryParser (pure)
                        -> distinctUntilChanged, flowOn IO
  -> BatteryDataSource  (ContextCompat.registerReceiver NOT_EXPORTED,
                        BatteryManager, PowerManager)
  -> BatteryRowMapper, BatteryChartMapper (pure)

ScreenTestFragment -> ScreenTestResultViewModel  result.map(rows)
ScreenTestActivity -> ScreenTestViewModel  pattern index, 2 s hint timer,
                      dialog answers; Save -> ScreenTestResultRepository.save()
ScreenTestResultRepository  @Singleton in-memory StateFlow<ScreenTestResult?>

StorageFragment (RAM card first, then volumes; there is no Memory tab)
  -> StorageViewModel  combine(observeRam(), resumes.map { getVolumes() })
  -> MemoryRepository  observeRam() (2 s ticker, distinctUntilChanged, flowOn IO)
  -> MemoryDataSource  (ActivityManager)
  -> StorageMapper.ram / RamRowMapper (pure; RamRowMapper feeds the share report)

DisplayFragment  doOnLayout -> WindowSnapshotReader (androidx.window, root insets)
  -> DisplayViewModel.onWindowMeasured(snapshot)
       SharedFlow(replay 1).map { DisplayRowMapper.sections/hero(getDisplayInfo(), it) }
  -> DisplayRepository -> DisplayDataSource (DisplayManager, displayMetrics)

TemperatureFragment (RESUMED)
  -> TemperatureViewModel  combine(observe(), temperatureUnit) { TemperatureRowMapper.sections/hero }
  -> ThermalRepository   observe() (2 s ticker, distinctUntilChanged, flowOn IO)
  -> ThermalDataSource (sysfs thermal zones, sticky battery broadcast) + CpuInfoDataSource (thermal status, headroom)

CameraFragment  selector card click -> CameraViewModel.selectCamera(index)
  -> CameraViewModel   combine(flow { getCameras() }, savedStateHandle.getStateFlow)
       { CameraRowMapper.sections/selector(cameras[index], cameras) }
  -> CameraRepository (sorts by facing) -> CameraDataSource (CameraManager, CameraNames)

DeviceFragment  onResume -> DeviceViewModel.onResumed(); permission granted -> refresh()
  -> DeviceViewModel   reloads.mapLatest { DeviceRowMapper.sections(getDeviceInfo()) }
                       (reloads on resume only if READ_PHONE_STATE changed)
  -> DeviceInfoRepository  (suspend, IO) -> BuildInfo, DeviceIdentifier,
                           Telephony, Feature, Media data sources

SystemFragment
  -> SystemViewModel   combine(flow { getSystemInfo() }, observeUptime())
                       -> SystemRowMapper.hero(...) + sections(...)
  -> SystemInfoRepository  getSystemInfo() (suspend, IO) + observeUptime()
                           (1 s ticker) -> BuildInfo, Platform, Feature,
                           Runtime, Media data sources

Every list tab -> List<InfoSection> -> InfoListItem.from(state) -> InfoListAdapter

MainActivity share menu
  -> MainViewModel.onShareClicked()
     -> repositories + row mappers -> MainUiEffect.Share(List<ReportSection>)
  -> MainActivity resolves UiText, ShareReportRenderer.render(...)
  -> Intent.createChooser(ACTION_SEND text/plain)
```

**Layers**

- Presentation: `MainActivity` (toolbar, `TabLayout` + `ViewPager2` via
  `TabLayoutMediator`, share chooser), `InfoListFragment` base with
  one fragment per tab, `InfoListAdapter` (`ListAdapter`, hero / chart / header / row /
  feature-chip view types; the chart uses `LineChartView`), `ListEntriesBottomSheet` for long lists.
- ViewModels: `MainViewModel` (visible tabs from `AppConfigRepository.tabs`,
  selected tab in `SavedStateHandle`, share effect through a `Channel`), `DeviceViewModel`, `DisplayViewModel`. No
  `Context`; user-visible text is `UiText`.
- Domain: `DeviceInfo`, `DisplayInfo` models and repository interfaces.
- Data: repository implementations switch to the injected
  `CoroutineDispatcher` (IO) and call data sources. Data sources are
  interfaces with `Impl` classes bound in `di/`.
- Theme: `ThemeApplier` (installed in `DeviceInfoApplication`) sets the
  AppCompat night mode from `AppConfigRepository` and applies the primary
  and accent theme overlays to each Activity before it inflates views. It
  tracks the `ThemeColors` applied per Activity and recreates stale ones
  (immediately if started, otherwise on their next start).
  Colors and tabs are stored in SharedPreferences (`app_config`).
- List UI: each `InfoSection` is a titled card (primary-colored icon) with
  left-right rows (label ~42%, medium-weight value) and dividers; the card
  shape comes from `RowPosition`. Feature checklists are chips (filled =
  supported, outlined = not supported). Rows may carry a `RowAction`:
  `ShowList` opens `ListEntriesBottomSheet`, `RequestPermission` asks for a
  runtime permission in `InfoListFragment` (Snackbar to App info when denied
  permanently). Long-press copies a value. Lists and the Screen Test tab use
  `View.applySystemBarPadding()` for insets.
- Formatting: `ValueFormatter` and per-tab row mappers are pure Kotlin and
  unit tested. Labels are `UiText` (usually a string resource).

**State and navigation**

- Each list tab exposes `StateFlow<InfoListUiState(loadingMode, sections, hero, chart)>`.
  Values are re-read when a tab gets a new subscriber after more than 5 s
  without one (for example, returning from background), so uptime refreshes.
- Single Activity. `FragmentStateAdapter` owns tab fragments; tab switches do
  not touch the back stack, so Back exits the app. The toolbar gear opens
  `ConfigActivity` (Settings page); dark mode changes recreate activities
  through AppCompat, and the temperature unit is read by `BatteryViewModel`
  (combined flow) and `MainViewModel.onShareClicked`. The selected tab is saved
  in `MainViewModel` (`SavedStateHandle`) and restored on recreation.
- Tab Manager: `TabManagerBottomSheet` (`BottomSheetDialogFragment`, opened
  from the main overflow menu and the Settings page) edits a draft in
  `TabManagerViewModel`; Save calls `AppConfigRepository.saveTabs` and emits
  `TabManagerUiEffect.Dismiss`. `MainActivity` collects
  `MainViewModel.visibleTabs` and updates `MainTabAdapter` (stable ids =
  `MainTab.ordinal`) and the `TabLayoutMediator` (`autoRefresh`) without
  recreating; the selected tab stays if visible, otherwise the first visible
  tab is selected. Fragments of tabs that stay visible keep their state.
- Edge-to-edge: `enableEdgeToEdge()`; the app bar pads for top/side insets
  and each list pads for bottom/side insets (`clipToPadding=false`).
- The activity is locked to portrait.

## Architecture Rules (what we are moving toward)

- Pattern: strict MVVM, single `:app` module, packages by feature then layer
  (see `docs/MODULE_MAP.md`).
- UI stack: XML + ViewBinding. No Compose.
- Activity/Fragment: UI only. Inflate bindings, collect state with
  `collectWithLifecycle(...)`, render state, forward user actions to the
  ViewModel, and perform effects such as launching the share chooser.
- ViewModel: holds UI state and calls repositories and pure mappers only. No
  `Context`, `Build`, `WindowManager`, `PackageManager`, or Android string
  resolution. Emits `UiText` for user-visible text.
- Repository: one per domain area, returns domain models through `suspend`
  functions (static data) or `Flow` (live data).
- Data sources: platform-only, no product rules, never throw for missing
  values (return null instead).
- Live tabs (CPU, Network, Battery, Memory) collect at `Lifecycle.State.RESUMED` and use
  `stateIn(WhileSubscribed(5000))` so polling and receivers stop when the tab
  is not visible.
- Async: `viewModelScope` plus an injected dispatcher; no work in
  `Application.onCreate()` except Hilt setup.
- DI: Hilt constructor injection; no static singletons.

## Gaps & Recommendations

### 1. Screen Test results are not persisted

- Current: `ScreenTestResultRepository` keeps the last result in memory, so
  it is lost when the process dies (spec 001 decision).
- Target: Persist with SharedPreferences only if the owner asks for it
  (ADR-TARGET-009).
- Priority: Low

