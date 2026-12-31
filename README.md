# Galaxy Buds3 Pro Widget · 三星耳机电量与一键降噪

**简体中文** · [English](README.en.md)　 [![Android build](https://github.com/GOOOWEI/Galaxy-Buds3-Pro-Widget/actions/workflows/android.yml/badge.svg)](https://github.com/GOOOWEI/Galaxy-Buds3-Pro-Widget/actions/workflows/android.yml) [![MIT](https://img.shields.io/badge/license-MIT-3971ec)](LICENSE)

**三份电量，四种模式，只占一行。**

这款三星 Galaxy Buds3 Pro 安卓桌面小组件，把左右耳和充电盒的电量放在同一行。地铁到站，点一下就能从主动降噪（ANC）切到环境音，听清报站。

[查看适配版本与安装方法](docs/INSTALL.md) · [从源码构建](docs/INSTALL.md#从源码构建) · [反馈问题](https://github.com/GOOOWEI/Galaxy-Buds3-Pro-Widget/issues/new/choose)

![三星 Galaxy Buds3 Pro 电量小组件，3×1 经典版和 2×1 紧凑版示意图，使用示例电量](docs/widgets.svg)

## 在 Android 桌面上看电量、切降噪

| 使用场景 | 怎么用 |
| --- | --- |
| 哪只耳机快没电了？ | **3×1 经典版**可以分开显示左右耳和充电盒电量。打开「始终分开显示左右耳电量」就能随时对比。 |
| 桌面只剩两格 | **2×1 紧凑版**保留噪声控制。两耳电量接近时可以合并显示，取较低值。 |
| 通勤途中想听清报站 | 在**关闭、环境音、自适应、降噪**之间一键切换。打开「始终显示自适应模式」即可显示第四档。 |
| 看视频时想切换降噪 | 下拉控制中心（Quick Settings），点 **Buds 降噪**。可以选择在降噪和关闭之间切换，或在降噪和环境音之间切换。 |

## 日常用得到的细节

- **耳机确认后再高亮模式**。合盖断开后显示「未连接」，桌面不会继续显示旧电量。
- **低电量分别提醒**。左耳、右耳、充电盒任一电量降至 20% 都可以提醒，充电时不打扰。
- **浅色、深色、透明背景**。透明度和圆角都可以调，预览时不会误切换耳机模式。

在小米 HyperOS 上验证过连接与电量同步。[安装前请核对耳机管理器版本](docs/INSTALL.md)。这是独立开发的社区项目，与三星官方无隶属关系。

[贡献指南](CONTRIBUTING.md) · [常见问题](docs/INSTALL.md#常见问题) · [安全反馈](SECURITY.md) · [MIT 许可证](LICENSE)
