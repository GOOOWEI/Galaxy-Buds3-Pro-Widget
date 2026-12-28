# Buds Classic Widget · Buds 经典小组件

**简体中文** · [English](README.en.md) · [构建记录](https://github.com/GOOOWEI/BudsClassicWidget/actions/workflows/android.yml) · [问题反馈](https://github.com/GOOOWEI/BudsClassicWidget/issues/new/choose)

[![Android](https://github.com/GOOOWEI/BudsClassicWidget/actions/workflows/android.yml/badge.svg)](https://github.com/GOOOWEI/BudsClassicWidget/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-MIT-3971ec)](LICENSE)
![Android 10+](https://img.shields.io/badge/Android-10%2B-28805c)
![LSPosed](https://img.shields.io/badge/LSPosed-Xposed%20API%2093%2B-5144be)

给 **Galaxy Buds3 Pro** 用的紧凑型 Android 桌面小组件。保留新版三星耳机管理插件，在桌面就能查看左右耳和充电盒电量，或在关闭、环境音、自适应和降噪之间切换。

![3×1 浅色与 2×1 深色小组件示意图，使用示例数据](docs/widgets.svg)

> **安装前请核对插件版本。** 当前仅适配 `com.samsung.accessory.paranmgr` **8.5.26112751**，需要 LSPosed。仅安装小组件无法读取耳机状态。项目由社区独立维护，与三星官方无隶属关系。

## 适合哪些设备

| 项目 | 要求 |
| --- | --- |
| 耳机 | Galaxy Buds3 Pro，其他型号未验证 |
| 系统 | Android 10 及以上，桌面需支持 Android AppWidget |
| 依赖 | Galaxy Wearable（智能穿戴）、对应版本的三星耳机插件、支持 Xposed API 93 及以上的 LSPosed 环境 |
| 语言 | 应用界面为简体中文，文档提供中英文两版 |

## 安装与启用

1. 用智能穿戴完成配对，先在官方应用确认电量和降噪控制正常。
2. [本地构建](#从源码构建)，或登录 GitHub，进入 [Android 构建记录](https://github.com/GOOOWEI/BudsClassicWidget/actions/workflows/android.yml)，打开 `main` 分支成功的运行记录，从 **Artifacts** 下载 `BudsClassicWidget-debug`，解压后安装 APK。
3. 在 LSPosed 启用「Buds 经典小组件」。**作用域只选 Galaxy Buds3 Pro 管理器**（`com.samsung.accessory.paranmgr`）。
4. 重启耳机管理插件进程，再打开智能穿戴。打开「Buds 经典小组件」确认显示「已连接」。
5. 在「小组件」页选择 **3×1** 或 **2×1**，点击添加到桌面。若桌面不支持一键添加，可长按桌面空白处手动添加。

**签名提示**　自动构建产物只供测试，每次运行都会生成临时签名。不同签名的 APK 无法直接覆盖安装。长期使用建议自行构建并保留本地签名文件。卸载会清除本应用的设置和桌面组件。

## 日常使用

- **耳机**　查看独立电量、充电状态与最近同步时间。控制命令发出后保留已确认的模式，等耳机回报后再更新。快速连点时优先处理最后选择。
- **桌面**　点击标题打开智能穿戴。两耳电量相差不超过 15 个百分点且充电状态相同时，默认合并并显示较低值，可改为始终分开。明确断开时显示「未连接」，隐藏旧电量。
- **小组件**　可调整材质、颜色、透明度与圆角。预览不会控制耳机，样式设置会应用到全部桌面实例。小米原生模糊实验仅影响应用内预览。
- **控制中心**　在「设置」添加「Buds 降噪」开关。默认在降噪与关闭之间切换，也可以选择降噪与环境音。
- **低电量提醒**　默认关闭。开启后，左右耳和充电盒分别在未充电且电量 ≤ 20% 时提醒，充至 30% 后可再次提醒。

## 常见问题

| 现象 | 处理方式 |
| --- | --- |
| 正在同步 / 点此重连 | 打开智能穿戴并确认耳机已连接，核对 LSPosed 作用域，重启三星插件后重新同步。 |
| 插件版本未适配 | 检查的是耳机管理插件版本，和 Galaxy Wearable 主应用版本不同。请在 Issue 提供插件版本，不要上传 APK。 |
| 模式没有变化 | 确认耳机佩戴状态并在智能穿戴中测试。插件可能限制连续操作，模块会等待约 9.5 秒确认。 |
| 刚更新模块后仍是旧行为 | 已运行的插件进程可能仍加载旧模块。重新启动插件进程。 |
| 充电盒电量缺失 | 只显示耳机上报的数据。打开盒盖，等待新数据后再检查。 |

## 从源码构建

需要 Python 3.9+、JDK 17+、Android SDK Platform 36 或 36.1、Build Tools 36.x。将 `JAVA_HOME` 指向 JDK，`ANDROID_HOME` 指向 SDK 根目录。使用标准 Python 库和 Android SDK 工具，无需 Gradle。

```sh
git clone https://github.com/GOOOWEI/BudsClassicWidget.git
cd BudsClassicWidget
python build.py test
python build.py build
```

如果 Python 3 命令名为 `python3`，请相应替换。测试仅需 Python 和 JDK。构建结果位于 `build/BudsClassicWidget-1.8.0-debug.apk`，本地调试密钥保存在 `build/debug.keystore`。可用 `python build.py instrumentation` 额外编译真机测试包，该命令不会安装应用或操控耳机。

## 工作原理与隐私

[桥接模块](src/com/goowei/budsclassicwidget/XposedEntry.java)在三星耳机管理器进程内读取连接、电量和设备回报。小组件通过受签名权限保护的广播请求同步和切换，蓝牙通信由三星插件处理。三星内部接口可能随版本变化，未知版本停止读取。

小组件 APK 不声明网络权限。本地偏好保存设备名称、最近电量、同步时间和设置。三星应用自身的行为由其控制。公开版使用独立绘制的矢量图，仓库不包含厂商安装包、提取图片、个人日志或签名密钥。

[贡献指南](CONTRIBUTING.md) · [安全反馈](SECURITY.md) · [MIT 许可证](LICENSE)
