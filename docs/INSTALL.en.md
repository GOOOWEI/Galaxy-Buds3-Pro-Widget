# Galaxy Buds3 Pro Widget · Setup

[Project overview](../README.en.md) · [中文安装说明](INSTALL.md)

Before downloading, check the **Galaxy Buds3 Pro Manager** version. Only **8.5.26112751** (`com.samsung.accessory.paranmgr`) is supported. Use Android 10 or later, an AppWidget launcher and LSPosed with Xposed API 93 or later. The interface is in Simplified Chinese.

## Install and enable

1. Pair your buds with Galaxy Wearable. Check that you can see battery levels and change noise modes there.
2. [Build locally](#build-from-source) or sign in to GitHub and open a successful [Android build](https://github.com/GOOOWEI/Galaxy-Buds3-Pro-Widget/actions/workflows/android.yml) on `main`. Download **BudsClassicWidget-debug** under **Artifacts**, unzip it and install the APK.
3. Enable **Buds 经典小组件** in LSPosed. Select **only Galaxy Buds3 Pro Manager** (`com.samsung.accessory.paranmgr`) in the module scope.
4. Restart the manager process and reopen Galaxy Wearable. Open the widget app and check for **已连接** (connected).
5. Open **小组件** (Widgets), choose **3×1** or **2×1** and tap the blue add button. You can also use your launcher's widget picker.

**Signing and updates** · CI packages are for testing. Each run uses a temporary signing key. Android cannot install an update signed with a different key over the existing app. For ongoing use, build locally and keep your own key. Uninstalling removes this app's preferences and widgets.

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
git clone https://github.com/GOOOWEI/Galaxy-Buds3-Pro-Widget.git
cd Galaxy-Buds3-Pro-Widget
python build.py test
python build.py build
```

Use `python3` if that's the name of your Python 3 executable. Unit tests require only Python and a JDK. The APK is written to `build/BudsClassicWidget-1.8.0-debug.apk`. Keep `build/debug.keystore` private. The optional `python build.py instrumentation` command also compiles an on-device test APK without installing or running it.

## How it works and privacy

The [LSPosed bridge](../src/com/goowei/budsclassicwidget/XposedEntry.java) runs inside the Samsung plugin process. It reads connection state, battery data and device reports. Signature-protected broadcasts carry widget requests and state updates. Samsung's plugin handles Bluetooth communication. Internal interfaces can change, so the bridge stops reading on unknown versions.

The widget APK requests no internet permission. It stores device name, recent battery readings, sync time and settings in app preferences. Samsung applications operate independently. The public build uses original vector artwork. Vendor APKs, extracted images, private logs and signing keys are excluded.

[Contributing](../CONTRIBUTING.md) · [Security](../SECURITY.md) · [MIT license](../LICENSE)
