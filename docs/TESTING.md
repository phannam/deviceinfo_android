# Testing

## Current Test Coverage

- What is tested today (JVM, `app/src/test/java/vn/npstudio/deviceinfo/`)
  - `ui/format/ValueFormatterTest`: duration split, ISO date localization and
    fallback, MHz/GHz frequency, hours/minutes, refresh rate Hz, decimal byte units, unavailable values.
  - `data/source/CpuSysFsParserTest`: CPU lists (`0-7`, `0-3,4-7`, bad
    input), kHz files (text, blank, missing), `/proc/cpuinfo` with and without
    `Hardware`, processor name, per-core implementer/part, key/value entries,
    Vulkan version decoding.
  - `data/source/SocCatalogTest`, `data/source/CpuPartNamesTest`: SoC lookup
    (aliases, `universal`/MediaTek prefixes, first match wins), core names.
  - `data/repository/CpuRepositoryImplTest`: cluster grouping with min and core
    names, SoC from `ro.board.platform`, GPU from GL/Vulkan/kgsl/gpusysfs
    (`FakeGpuDataSource`, `FakePlatformDataSource`), core and SoC
    fallbacks, offline cores, 1 s polling (virtual time), unreadable sysfs
    emits an empty list and completes. Uses `FakeSysFsReader`.
  - `data/source/BatteryParserTest`: level percent, µA unsupported values
    (`Int.MIN_VALUE`, `0`), mA scaling and sign fix by status, design capacity
    and sysfs cycle-count fallback, status/plug/health constants, missing extras.
  - `data/repository/BatteryRepositoryImplTest`: broadcast + 2 s property
    poll combined (virtual time), unchanged polls are not re-emitted.
  - `feature/battery/BatteryRowMapperTest`: units (°C, °F, V, mA, mAh), enum
    strings, estimated capacity rules, power (V × A), capacity vs design
    plausibility band, hero, time to full only while charging, unavailable values.
  - `feature/battery/BatteryChartMapperTest`: nice axis bounds, signed axis,
    gaps kept, empty history.
  - `feature/battery/BatteryViewModelTest`: live updates, re-mapping when
    the temperature unit changes, one chart sample per 2 s tick and mode
    switch, and upstream stop 5 s after the last subscriber.
  - `feature/config/ConfigViewModelTest`: state from stored config; dark mode,
    temperature unit, and primary/accent color selections update state and
    persist.
  - `feature/tabmanager/TabManagerViewModelTest`: draft starts from saved
    tabs; move (and out-of-range ignored), toggle, last visible tab locked,
    Reset changes the draft only, Save persists and emits Dismiss.
  - `ui/theme/ThemeOverlaysTest`: every `AppColor` has distinct overlays per
    role, distinct swatches and names; BRAND maps to brand primary/accent.
  - `data/repository/MemoryRepositoryImplTest`: 2 s RAM polling (virtual
    time), unchanged values are not re-emitted, storage read.
  - `data/source/AppConfigParserTest`: enum fallback, tab list parsing
    (unknown, duplicate, missing tabs), all-hidden reset, round trip.
  - `data/repository/AppConfigRepositoryImplTest`: defaults, loading stored
    values, setters persist, `saveTabs` normalizes (fake data source).
  - `ui/list/RowPositionTest`: single/top/middle/bottom mapping.
  - `feature/storage/RamRowMapperTest`: decimal byte units, used-percent
    bars, unavailable values without bars.
  - `feature/storage/StorageMapperTest`: also the RAM card.
  - `feature/storage/CleanListBuilderTest`: default selection, partial group
    checks, totals, usage-access prompt.
  - `feature/screentest/ScreenTestViewModelTest`: pattern order, result
    prompt after the last pattern, 2 s hint timer restarted per pattern,
    Save stores checked defects, Discard stores nothing.
  - `feature/screentest/ScreenTestRowMapperTest`, `ScreenTestResultViewModelTest`:
    Not tested vs Yes/No rows; tab follows the saved result.
  - `feature/cpu/CpuRowMapperTest`, `feature/cpu/CpuViewModelTest`: hero,
    Processor rows (cluster lines, core architecture, hidden rows), GPU rows and
    lists, per-core progress and Offline, notice row, live updates.
  - `feature/device/DeviceRowMapperTest`: section order, guarded values
    (permission action, Restricted), feature chips, codec list entries,
    identifiers excluded from the report.
  - `feature/system/SystemRowMapperTest`: hero, release codename and date,
    security and runtime rows, language and time zone formatting, DRM
    section only when Widevine is present.
  - `feature/system/SystemViewModelTest`: sections update when uptime ticks.
  - `data/source/SystemPropertiesParserTest`: `getprop` output parsing,
    SELinux modes, partition flags.
  - `ui/list/InfoListItemTest`: flattening sections into hero / chart / header /
    row / feature items, selector after the hero only with options, empty
    sections skipped, `reportRows()`.
  - `feature/display/DisplayRowMapperTest`: resolution and window rows,
    density bucket, estimated diagonal, ppi, resolution class, aspect ratio,
    screen timeout (minutes, seconds, never), HDR luminance hidden without HDR,
    hero and its fallbacks, refresh rates, HDR ordering and None, unavailable
    values (including no window snapshot).
  - `feature/display/DisplayViewModelTest`: waits for the window snapshot, then
    sections and hero; an equal snapshot still reloads display values.
  - `feature/camera/CameraRowMapperTest`: spec-sheet megapixels and JPEG ->
    pixel array fallback, sensor diagonal, 35 mm equivalent, field of view,
    pixel size, optical format, diopter conversions (fixed focus), exposure
    time and compensation EV, selector cards (id added for a shared facing),
    size list sheets, capabilities checklist, no-camera state, report rows.
  - `feature/camera/CameraViewModelTest`: first camera, then selection; a
    restored out-of-range index is clamped.
  - `data/repository/CameraRepositoryImplTest`: back, front, external, unknown
    order with stable ties. `data/source/CameraNamesTest`: mode names,
    unknown codes, facing and hardware level codes.
  - `feature/temperature/TemperatureRowMapperTest`: zone categories from
    kernel names, hero (hottest, coolest, average, °F badge), battery fallback
    when zones are hidden, section order, overview rows, numbered duplicate
    names, report rows. `TemperatureViewModelTest`: zones and the unit setting.
  - `data/source/ThermalZoneParserTest`: milli/tenth/whole degree scaling,
    disconnected and implausible readings, zone directory names.
    `data/repository/ThermalRepositoryImplTest`: 2 s polling, unchanged
    readings skipped.
  - `feature/device/DeviceViewModelTest`: `INITIAL` then loaded sections
    (Turbine); reload on resume only when the phone permission changed.
  - `feature/main/ShareReportRendererTest`: header and section layout with a
    fake resolver.
  - `feature/main/MainViewModelTest`: selected tab restored from
    `SavedStateHandle`; `visibleTabs` follows the tab settings; the selected
    tab is kept if visible, otherwise the first visible tab; the report
    ignores the tab settings; share effect contains Device, System, CPU, Network, Storage, Battery, Display, Camera, Temperature, and Screen Test (Not tested) sections; the Battery section uses the selected temperature unit.
  - Shared helpers in `testing/`: `MainDispatcherRule`
    (`StandardTestDispatcher`), sample models, fake repositories and data sources, and
    `byLabel()` for row lookups (`rows[UiText.res(R.string.label_x)]`).
  - `app/src/androidTest/.../ApplicationTest.kt` asserts the package name.

- Tools currently set up
  - JUnit 4.13.2, `kotlinx-coroutines-test`, Turbine.
  - AndroidX Test ext JUnit and runner (`androidTestImplementation`).
  - Not configured: MockK, Espresso, Robolectric, coverage tooling, CI.

## Target Testing Strategy

- What to test
  - Mappers and formatters: `DeviceInfo`/`DisplayInfo` -> rows, and share text
    output (headings, ordering, number formatting).
  - Repository: combines data sources correctly (use fake data sources).
  - ViewModels: initial loading state, loaded state, tab selection, share
    effect emission.
  - Data sources: keep thin; cover on device only if they contain logic such
    as API-level fallbacks.
- What to skip
  - Activities/Fragments directly, generated bindings, Hilt-generated code,
    and framework behavior.
  - Real `Build` values in JVM tests. Use fakes behind data-source interfaces.

- Folder structure
  - Unit tests: `app/src/test/java/vn/npstudio/deviceinfo/...`, mirroring the
    production package.
  - Instrumented tests: `app/src/androidTest/java/vn/npstudio/deviceinfo/...`
    only for platform behavior (display metrics fallback, tab restoration
    across recreation).
  - Tests are Kotlin. Put shared fakes and rules in `testing/`.

- Naming
  - Unit tests: `ClassNameTest`. Instrumented tests: `ClassNameAndroidTest`.
  - Method names describe behavior, for example
    `load_whenDataSourceReturnsMetrics_emitsRowsInOrder`.

- Libraries
  - `kotlinx-coroutines-test` with `MainDispatcherRule`; pass its dispatcher
    to `runTest`.
  - Turbine for `StateFlow`/`SharedFlow` assertions.
  - MockK only if a fake is impractical; prefer fakes. Do not add Mockito.
  - For `UiText`, assert the type and resource id or dynamic value; do not
    resolve Android strings in JVM tests.

- Coverage target
  - Aim for 80% of `domain`, `data` repository, `ui` mapper, and ViewModel
    code. Exclude Activities, Fragments, adapters, generated code, and
    resources. Add coverage tooling (Kover or JaCoCo) before enforcing it.

- Command reference only. The owner restriction in `AGENTS.md` prohibits
  running these without explicit approval for the current task; listing them
  here is not authorization.
  - Debug APK: `./gradlew :app:assembleDebug`
  - Release APK: `./gradlew :app:assembleRelease`
  - Unit tests: `./gradlew :app:testDebugUnitTest`
  - Instrumented tests (device required):
    `./gradlew :app:connectedDebugAndroidTest`
  - Lint: `./gradlew :app:lintDebug`
  - Install on a connected device: `./gradlew :app:installDebug`
  - Clean: `./gradlew clean`

## Manual Checks

Run these on a device after UI, tab, or share changes:

- Tab Manager (overflow menu and Settings row): hide/show tabs, drag to
  reorder (handle and long press), Reset, Save updates the main tabs
  without recreating; dismiss without Save discards; the last visible
  tab's switch is disabled; hiding the selected tab selects the first
  visible tab; Screen Test result and live tabs keep working; settings
  survive an app restart; TalkBack offers Move up/Move down on each card and
  reads the tab name on each switch.
- Color dialog: picking a swatch updates the header; Recommend selects
  cyan without closing; OK recolors the Settings page at once and the main
  screen on return (selected tab kept); Back or tapping outside discards;
  rotation or dark mode change keeps the pick; swatches use light/dark tones.
- Text contrast: in light and dark mode with brand, amber, and purple
  colors, the selected tab label, footer links, Tab Manager Reset, and
  dialog buttons (OK/Cancel/Recommend) are easy to read.
- Settings page: each dark mode option (Off/On/System) applies at once to
  the Settings page and the main screen and survives an app restart; °F
  shows on the Battery tab and in the share report; policy links open a
  browser (or a Snackbar when none is installed); Back and the up arrow
  return to the main screen.
- Light and dark mode (system setting): every tab, the toolbar, and the
  Screen Test card have readable text; the first and last rows of each list
  have rounded corners, including after a list grows or shrinks.
- Every tab shows all rows; long values (for example `Build.DISPLAY` or long
  model names) are not clipped at large font scale.
- Switch tabs several times, then press Back once: the app exits.
- Rotate or enable **Don't keep activities**, leave and return: the selected
  tab and its content are restored without duplicates.
- Share on Android 11+ and on an older device: the chooser opens and the
  shared text contains the header and all six sections.
- Compare values with references: `adb shell dumpsys display` (Display),
  `adb shell dumpsys battery` (Battery), Settings > Storage and About phone
  (Memory), `adb shell 'for z in /sys/class/thermal/thermal_zone*; do cat $z/type $z/temp; done'`
  (Temperature). Total RAM is lower than the marketing size.
- Screen Test: every pattern covers the whole panel including the status
  bar, navigation bar, and cutout areas; the hint hides after 2 s; Back exits
  at any pattern without a result; after Save the tab and the share report
  show the answers; brightness returns to normal after the test.
- If installs from Android Studio fail with a generic "Error" and no logs,
  check `adb shell echo ok`. If it hangs, the device's `adbd` is stuck:
  run `adb kill-server && adb start-server` or reconnect the device.

## Gaps & Recommendations

❌ Current: No CI.
✅ Target: A pull-request workflow running `:app:testDebugUnitTest` and
`:app:lintDebug`.
⚠️ Priority: Low

❌ Current: No coverage tooling.
✅ Target: Kover or JaCoCo before enforcing the 80% target.
⚠️ Priority: Low
