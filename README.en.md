# Buds Classic Widget

[简体中文](README.md) · **English** · [Builds](https://github.com/GOOOWEI/BudsClassicWidget/actions/workflows/android.yml) · [Report an issue](https://github.com/GOOOWEI/BudsClassicWidget/issues/new/choose)

[![Android](https://github.com/GOOOWEI/BudsClassicWidget/actions/workflows/android.yml/badge.svg)](https://github.com/GOOOWEI/BudsClassicWidget/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-MIT-3971ec)](LICENSE)
![Android 10+](https://img.shields.io/badge/Android-10%2B-28805c)
![LSPosed](https://img.shields.io/badge/LSPosed-Xposed%20API%2093%2B-5144be)

Check both earbuds and the charging case, then switch between Off, Ambient sound, Adaptive and Active noise cancellation from your Android home screen. Designed for **Galaxy Buds3 Pro** users who prefer a compact widget and want to keep the newer Samsung manager.

![Illustration of the 3×1 light widget and 2×1 dark widget with sample data](docs/widgets.svg)

> **Check your plugin version before installing.** The bridge supports only Samsung's `com.samsung.accessory.paranmgr` **8.5.26112751**. LSPosed is required to read device state. This is an independent community project with no affiliation with Samsung.

## Requirements

| Component | Supported configuration |
| --- | --- |
| Earbuds | Galaxy Buds3 Pro. Other models are untested. |
| Phone | Android 10 or later and a launcher that supports Android AppWidgets |
| Dependencies | Galaxy Wearable, the specified Samsung manager plugin and LSPosed with Xposed API 93 or later |
| Language | The app interface is in Simplified Chinese. Documentation is available in English and Chinese. |

## Install and enable

1. Pair your buds with Galaxy Wearable. Check that you can see battery levels and change noise modes there.
2. [Build locally](#build-from-source) or sign in to GitHub and open a successful [Android build](https://github.com/GOOOWEI/BudsClassicWidget/actions/workflows/android.yml) on `main`. Download **BudsClassicWidget-debug** under **Artifacts**, unzip it and install the APK.
3. Enable **Buds 经典小组件** in LSPosed. Select **only Galaxy Buds3 Pro Manager** (`com.samsung.accessory.paranmgr`) in the module scope.
4. Restart the manager process and reopen Galaxy Wearable. Open the widget app and check for **已连接** (connected).
5. Open **小组件** (Widgets), choose **3×1** or **2×1** and tap the blue add button. You can also use your launcher's widget picker.

**Signing and updates** · CI packages are for testing. Each run uses a temporary signing key. Android cannot install an update signed with a different key over the existing app. For ongoing use, build locally and keep your own key. Uninstalling removes this app's preferences and widgets.

## Using the app

- **耳机 · Earbuds** shows battery, charging state and the last sync time. A requested mode stays pending until a device report confirms it. Rapid taps are coalesced so the last choice takes priority.
- **Home screen** · Tap the header to open Galaxy Wearable. By default, when both earbuds share the same charging state and differ by at most 15 percentage points, the widget displays the lower battery level. Separate readouts are available. A confirmed disconnect shows **未连接** and hides the old readings.
- **小组件 · Widgets** lets you adjust material, theme, opacity and corners across all widget instances. The preview cannot send commands. Experimental Xiaomi blur only affects the in-app preview.
- **设置 · Settings** lets you add the **Buds 降噪** Quick Settings tile. It switches between ANC and Off, or between ANC and Ambient sound.
- **Low battery alerts** are optional. Each earbud and the case can alert separately at or below 20% while off charge. The alert resets after that component reaches 30%.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| 正在同步 (syncing) or 点此重连 (tap to reconnect) | Open Galaxy Wearable, verify the connection and LSPosed scope, restart the plugin and sync again. |
| 插件版本未适配 (unsupported plugin) | Check the Buds manager plugin version separately from the Galaxy Wearable app version. Report the version in an issue without attaching vendor APKs. |
| Mode unchanged | Check fit and controls in Galaxy Wearable. Samsung may throttle rapid commands. The bridge waits about 9.5 seconds for confirmation. |
| Old behavior after a module update | Restart the manager process to load the updated module. |
| Missing case level | The widget only displays reported readings. Open the lid and wait for the next report. |

## Build from source

Install Python 3.9+, JDK 17+, Android SDK Platform 36 or 36.1 and Build Tools 36.x. Set `JAVA_HOME` to the JDK and `ANDROID_HOME` to the SDK root. The build uses the Python standard library and Android SDK tools without Gradle.

```sh
git clone https://github.com/GOOOWEI/BudsClassicWidget.git
cd BudsClassicWidget
python build.py test
python build.py build
```

Use `python3` if that's the name of your Python 3 executable. Unit tests require only Python and a JDK. The APK is written to `build/BudsClassicWidget-1.8.0-debug.apk`. Keep `build/debug.keystore` private. The optional `python build.py instrumentation` command also compiles an on-device test APK without installing or running it.

## How it works and privacy

The [LSPosed bridge](src/com/goowei/budsclassicwidget/XposedEntry.java) runs inside the Samsung plugin process. It reads connection state, battery data and device reports. Signature-protected broadcasts carry widget requests and state updates. Samsung's plugin handles Bluetooth communication. Internal interfaces can change, so the bridge stops reading on unknown versions.

The widget APK requests no internet permission. It stores device name, recent battery readings, sync time and settings in app preferences. Samsung applications operate independently. The public build uses original vector artwork. Vendor APKs, extracted images, private logs and signing keys are excluded.

[Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [MIT license](LICENSE)
