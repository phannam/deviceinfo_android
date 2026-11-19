# Data Models

## Current Models

No network models exist. The only persisted data is the app configuration
(SharedPreferences file `app_config`, see below).

| Model | Location | Notes |
|---|---|---|
| `DeviceInfo` | `domain/model/DeviceInfo.kt` | `deviceName: String?`, `hardware: DeviceHardware` (Build strings), `vendor: VendorDetails` (bootloader state and Samsung `getprop` values, parsed by `SystemPropertiesParser.vendor`), `identifiers: DeviceIdentifiers`, `telephony: TelephonyInfo`, `features: Map<HardwareFeature, Boolean>`, `codecs: List<CodecInfo>` |
| `GuardedValue<T>` | `domain/model/DeviceInfo.kt` | `Available(value)`, `NeedsPermission(permission)`, `Restricted` (blocked on this OS version), `Unavailable` |
| `CodecInfo` | `domain/model/DeviceInfo.kt` | `name`, `kind: CodecKind` (`VIDEO`, `AUDIO`), `mimeTypes`, `encoder`, `hardwareAccelerated: Boolean?` (null below API 29) |
| `SystemInfo` | `domain/model/SystemInfo.kt` | `build: AndroidBuild`, `security: SystemSecurity` (root, `SelinuxMode?`, partition flags, Treble, VNDK), `systemFeatures`, `runtime: RuntimeInfo` (kernel, Java VM, heap, Play services), `region: RegionInfo` (BCP 47 language tag, IANA zone id, boot count), `drm: DrmInfo?` (Widevine) |
| `DisplayInfo` | `domain/model/DisplayInfo.kt` | `name: String?`, `widthPx`/`heightPx: Int?` from the default display mode (physical), `densityDpi: Int`, `density`, `xdpi`, `ydpi`, `fontScale: Float`, `smallestWidthDp: Int?`, `refreshRateHz: Float?`, `supportedRefreshRatesHz` (native resolution, ascending), `hdrTypes: List<HdrType>?` (empty = none, null = unknown), `wideColorGamut: Boolean?`, `hdrMaxLuminanceNits: Float?` (0–10,000 only), `adaptiveBrightness: Boolean?`, `screenTimeoutMillis: Long?` |
| `HdrType` | `domain/model/DisplayInfo.kt` | `DOLBY_VISION`, `HDR10`, `HLG`, `HDR10_PLUS` |
| `CameraInfo` | `domain/model/CameraInfo.kt` | `id`, `facing: LensFacing?` (`BACK`, `FRONT`, `EXTERNAL`), `hardwareLevel: CameraHardwareLevel?` (`LEGACY` < `EXTERNAL` < `LIMITED` < `FULL` < `LEVEL_3`), `flashAvailable: Boolean?`, `capabilities: Set<CameraCapability>` (Camera2 codes 0–20 with labels), `physicalCameraIds` (API 28+), `optics`, `controls`, `output`; one logical camera may cover several lenses |
| `CameraOptics` | `domain/model/CameraInfo.kt` | Focal lengths (mm), apertures, filter densities, OIS modes, focus calibration, min/hyperfocal focus distance in diopters (0 = fixed focus), sensor width/height (mm), `pixelArraySize`, color filter, ISO and exposure-time (ns) ranges, timestamp source, orientation |
| `CameraControls` | `domain/model/CameraInfo.kt` | AE/AF/AWB/antibanding modes, target FPS ranges, compensation range and step (`CameraRational`), max AE/AF/AWB regions, effects, scene, video stabilization, aberration, edge, hot pixel, noise reduction, face detection and test pattern modes (display names from `CameraNames`, unknown codes as `Unknown (N)`), max face count |
| `CameraOutput` | `domain/model/CameraInfo.kt` | JPEG, `MediaRecorder` and thumbnail sizes (`CameraSize`, largest first), max processed/stalling/RAW output streams, partial result count, max digital zoom, zoom ratio range (API 30+), cropping type |
| `ThermalInfo` | `domain/model/ThermalInfo.kt` | `zones: List<ThermalZone>` (`index`, kernel `type`, `celsius: Double`; sorted by index, empty when hidden), `status: ThermalStatus?` (API 29+), `headroom: Float?` (API 30+), `batteryCelsius: Double?` |
| `WindowSnapshot` | `domain/model/DisplayInfo.kt` | Activity window `widthPx`/`heightPx`, `hasCutout: Boolean?`; measured by the UI, never by data sources |
| `CpuInfo` | `domain/model/CpuInfo.kt` | `socManufacturer`/`socModel: String?`, `soc: SocSpec?`, `processorName`, `kernelArchitecture`, `is64Bit`, `cpuHardware` (cpuinfo `Hardware`), `supportedAbis`, `cores: List<CpuCore>`, `clusters: List<CpuCluster>` (by max freq, ascending), `governors`, `thermalStatus: ThermalStatus?`, `thermalHeadroom: Float?`, `procCpuInfo: String?`, `gpu: GpuInfo` |
| `SocSpec` | `domain/model/CpuInfo.kt` | Catalog entry: `name`, `cpuName?`, `processNm: Int?` |
| `CpuCore` | `domain/model/CpuInfo.kt` | `id`, `minFreqKhz`/`maxFreqKhz: Long?`, `coreName?` (for example `Cortex-A55`) |
| `CpuCluster` | `domain/model/CpuInfo.kt` | `coreCount`, `maxFreqKhz`, `minFreqKhz?`, `coreName?` (distinct names joined with ` / `) |
| `GpuInfo` | `domain/model/CpuInfo.kt` | `renderer`, `vendor`, `glVersion`, `glEsVersion`, `glExtensions`, `vulkanVersion` (`1.1.0`), `chip`, `maxFreqKhz`; all optional |
| `CpuCoreFrequency` | `domain/model/CpuInfo.kt` | `coreId`, `currentKhz: Long?` (null = offline or unreadable) |
| `ThermalStatus` | `domain/model/ThermalStatus.kt` | Enum mirroring `PowerManager.THERMAL_STATUS_*` |
| `BatteryInfo` | `domain/model/BatteryInfo.kt` | `levelPercent`, `status: BatteryStatus`, `powerSource: PowerSource?`, `health: BatteryHealth`, `temperatureTenthsCelsius`, `voltageMillivolts`, `technology`, `present`, `cycleCount` (API 34+, else sysfs), `designCapacityMah` (`PowerProfile`), `currentNowMicroamps`/`currentAverageMicroamps` (µA, positive while charging), `chargeCounterMicroampHours`, `chargeTimeRemainingMillis`, `powerSaveMode`; all nullable except enums |
| `MemoryInfo` | `domain/model/MemoryInfo.kt` | `totalBytes`, `availableBytes`, `lowMemoryThresholdBytes: Long?`, `lowMemory: Boolean?` from `ActivityManager.MemoryInfo` |
| `BatteryBroadcast`, `BatteryProperties`, `BatteryExtras` | `data/source/BatteryDataSource.kt` | Raw intent extras, `BatteryManager` values and read-once design capacity / sysfs cycle count (`-1` / `Int.MIN_VALUE` = missing); normalized by `BatteryParser` |
| `BatterySample`, `BatteryChartMode` | `feature/battery/BatteryHistory.kt` | Chart reading (`powerWatts?`, `currentMilliamps?`); `POWER` / `CURRENT` toggle |
| `PollingIntervals` | `data/PollingIntervals.kt` | `cpuFrequencyMillis` (1000), `batteryPropertiesMillis` (2000), `memoryMillis` (2000), `uptimeMillis` (1000) |
| `InfoRowUiModel` | `ui/list/InfoRowUiModel.kt` | `label: UiText` (secondary constructor takes `@StringRes Int`), `value: UiText`, `progress: Int?` (0-100), `action: RowAction?` (`ShowList(title, entries)` or `RequestPermission(permission)`) |
| `InfoSection` | `ui/list/InfoSection.kt` | `title: UiText?`, `@DrawableRes icon`, `rows`, `features: List<FeatureUiModel>`, `inReport` (false = left out of the share report) |
| `HeroUiModel` | `ui/list/HeroUiModel.kt` | `badge`/`badgeLabel` or `badgeIcon`, `title`, `subtitle?`, `detail?` |
| `InfoListUiState` | `ui/list/InfoListUiState.kt` | `loadingMode: LoadingMode`, `sections: List<InfoSection>`, `hero: HeroUiModel?`, `chart: ChartUiModel?`, `selector: SelectorUiModel?`; `rows` flattens all section rows |
| `ChartUiModel` | `ui/list/ChartUiModel.kt` | `value`, `caption?`, `modes`/`selectedMode`, `points: List<Float?>` (oldest first, null = gap), `capacity`, `axisMin`/`axisMax` + labels, `timeLabels` |
| `SelectorUiModel` | `ui/list/SelectorUiModel.kt` | `options: List<SelectorOptionUiModel>` (`title`, `subtitle?`, `detail?`), `selected` index, `note?`; shown as horizontal cards after the hero only when there are options |
| `InfoListItem` | `ui/list/InfoListItem.kt` | `Hero`, `Selector`, `Chart`, `Header`, `Row`, `Features` adapter items with stable `key` and `RowPosition` |
| `ScreenTestResult` | `domain/model/ScreenTestResult.kt` | `defects: Set<ScreenDefect>` (`DEAD_OR_STUCK_PIXELS`, `LINES_OR_BANDING`, `BURN_IN_OR_DISCOLORATION`); null in the repository means not tested |
| `ScreenTestUiState` | `feature/screentest/ScreenTestUiState.kt` | `pattern`, `hintVisible`, `askingResult`, `defects`; `position`/`total` for the hint |
| `MainTab` | `feature/main/MainTab.kt` | Enum `DEVICE`, `SYSTEM`, `CPU`, `NETWORK`, `STORAGE`, `BATTERY`, `DISPLAY`, `CAMERA`, `TEMPERATURE`, `SCREEN_TEST` with `@StringRes titleRes` and `id: TabId`; `MainTab.of(TabId)` |
| `StorageVolume` | `domain/model/StorageVolume.kt` | `name`, `primary`, `totalBytes`, `freeBytes`, `systemBytes?` (primary only), `type: StorageType?` (`UFS`, `EMMC`, `NVME`) |
| `TabManagerItem` | `feature/tabmanager/TabManagerUiState.kt` | `id: TabId`, `@StringRes title`, `visible`, `toggleEnabled` (false for the last visible tab) |
| `ReportSection` | `feature/main/ReportSection.kt` | `@StringRes title`, `rows` |
| `MainUiEffect.Share` | `feature/main/MainUiEffect.kt` | `sections: List<ReportSection>` |
| `AppConfig` | `domain/model/AppConfig.kt` | `darkMode: DarkMode` (`OFF`, `ON`, `SYSTEM`), `primaryColor`/`accentColor: AppColor` (14 palette entries, `BRAND` default), `temperatureUnit: TemperatureUnit` (`CELSIUS`, `FAHRENHEIT`) |
| `TabPreferences` | `domain/model/TabPreferences.kt` | `order: List<TabId>` (every tab once), `hidden: Set<TabId>` (never all), `visible` |
| `UiText` | `common/text/UiText.kt` | `Dynamic(value)`, `Resource(resId, args)` (args may be nested `UiText`), or `Joined(parts, separator)` |

Persisted keys (`AppConfigKeys`, values are enum names; tab lists are
comma-joined `TabId` names): `dark_mode`, `primary_color`, `accent_color`,
`temperature_unit`, `tab_order`, `tab_hidden`. `AppConfigParser` drops
unknown names and duplicates, appends missing tabs as visible, and shows
all tabs if every tab is hidden.

Mapping:

- Data sources -> domain models (raw values, nulls for unavailable).
- Domain models -> `List<InfoSection>` in each `XRowMapper.sections(...)`
  using `ValueFormatter`. Null values become `common_unavailable`.
  `XRowMapper.map(...)` = `sections(...).reportRows()` (share report rows;
  feature chips become "Supported" / "Not supported" rows).
- `ReportSection` list -> share text in `ShareReportRenderer`.

## Target Model Design

| Layer | Owns | Must not contain |
|---|---|---|
| Domain | Typed raw values; nullable means unavailable | Android types, resource ids, formatted strings |
| UI | Label resource ids and `UiText` values | Platform calls |

All models planned in `docs/requirements/001-device-diagnostics.md`
section 5.1 now exist.

## Gaps & Recommendations

None open.
