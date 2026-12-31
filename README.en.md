# Galaxy Buds3 Pro Widget · Battery & ANC

[简体中文](README.md) · **English**　 [![Android build](https://github.com/GOOOWEI/Galaxy-Buds3-Pro-Widget/actions/workflows/android.yml/badge.svg)](https://github.com/GOOOWEI/Galaxy-Buds3-Pro-Widget/actions/workflows/android.yml) [![MIT](https://img.shields.io/badge/license-MIT-3971ec)](LICENSE)

**Three batteries. Four modes. One row.**

This Android battery widget shows both Samsung Galaxy Buds3 Pro earbuds and the charging case on your home screen. Tap once to switch from active noise cancellation (ANC) to Ambient sound when someone starts talking.

[Check compatibility & install](docs/INSTALL.en.md) · [Build from source](docs/INSTALL.en.md#build-from-source) · [Report an issue](https://github.com/GOOOWEI/Galaxy-Buds3-Pro-Widget/issues/new/choose)

![Galaxy Buds3 Pro battery widget for Android, with 3×1 and 2×1 layouts and sample readings](docs/widgets.svg)

## What fits in one row?

| When you want to… | Use… |
| --- | --- |
| Check which earbud will run out first | **3×1 Classic** shows left, right and case battery levels. Enable separate readings to keep both earbuds visible. |
| Save home screen space | **2×1 Compact** keeps the noise controls and can combine similar earbud levels, showing the lower one. |
| Hear a train announcement | Choose **Off, Ambient sound, Adaptive or ANC** from the widget. Enable the fourth slot for Adaptive. |
| Switch modes without leaving an app | Add the **Buds 降噪** Quick Settings tile and choose ANC ↔ Off or ANC ↔ Ambient sound. |

## Small details

- **Confirmed mode changes.** The selection updates when the earbuds report their state. A disconnect hides old readings and shows *未连接*.
- **Low battery alerts.** Opt in to separate alerts at 20% for each earbud and the case. Charging pauses alerts.
- **Light, dark or transparent.** Adjust opacity and corner shape in a preview that never sends commands to the earbuds.

Connection and battery sync have been tested on Xiaomi HyperOS. The app interface is in Simplified Chinese. [Check the supported manager version before downloading](docs/INSTALL.en.md). This independent project is unaffiliated with Samsung.

[Contribute](CONTRIBUTING.md) · [Troubleshooting](docs/INSTALL.en.md#troubleshooting) · [Security](SECURITY.md) · [MIT license](LICENSE)
