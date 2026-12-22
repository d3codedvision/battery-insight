# Battery Insight

A local-first Android battery monitor. It records charge and discharge sessions on your device, estimates remaining time and battery capacity, and says how reliable each figure is. No account, cloud sync, ads or analytics, and the app does not request the internet permission.

## Features

- **Charge:** level and status, charge target with an alert, time to target and to full, current, temperature, voltage, and the last completed session.
- **Use:** current draw and remaining time (mixed, screen on, screen off), based on your own discharge history.
- **Health:** estimated capacity against the design capacity you enter, a confidence label, and a trend chart.
- **History:** filters by type, period and quality, session details with a level chart, delete with undo, CSV and JSON export.
- **Settings:** Light, Dark, AMOLED or System theme, °C or °F, charge alarm, floating overlay, delete all data.
- First-run onboarding, dismissible tips, and a persistent monitoring notification.

## Install

Download the APK from the [latest release](https://github.com/d3codedvision/battery-insight/releases/latest) and open it on your phone. Android asks you to allow installing from that source.

## Build

Requirements: JDK 17 and the Android SDK (compile SDK 37.2). The app runs on Android 8.0 (API 26) or later.

Point `ANDROID_HOME` at your SDK, or set `sdk.dir` in `local.properties`, then run:

```sh
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The debug build installs as `app.batteryinsight.debug`.

## Permissions

| Permission | Used for |
|---|---|
| Foreground service (special use) | Recording sessions while monitoring runs |
| Notifications | Monitoring notification and charge alarm |
| Display over other apps | The optional floating overlay |

## How the figures work

- Level, current, temperature and voltage come from Android's battery broadcasts and `BatteryManager`. Some devices do not report all of them.
- Some devices report current in milliamps instead of microamps. The app tells them apart by size.
- Capacity is inferred from charge added versus the level change during charging sessions, and Health shows the median. It is an estimate, not a manufacturer diagnostic.
- After a restart, a session continues if its last reading is under 10 minutes old and the charger state is unchanged. Otherwise it is closed and marked incomplete.

## Known limitations

- Android may pause background monitoring unless the app is allowed to run unrestricted.
- An unplug and replug within 10 minutes while the app is not running counts as one session.
- Not yet verified on a device: recovery after a reboot, selecting a point on the Health chart, and the floating overlay.
- The app cannot control or speed up charging.

## Project layout

```
app/src/main/kotlin/app/batteryinsight/
  ui/          Compose screens and theme
  telemetry/   battery readings and the monitoring service
  session/     session boundaries and recovery
  estimate/    runtime and capacity estimates
  data/        Room database
  repository/  data access used by screens and services
  settings/    DataStore preferences
  export/      CSV and JSON export
  overlay/     floating window
app/src/test/  unit tests
```

Built with Kotlin, Jetpack Compose (Material 3), Room and DataStore.

## License

Free to use, modify and fork under the [MIT License](LICENSE).
