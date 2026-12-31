# Contributing · 参与贡献

Use Chinese or English. Start with the [issue templates](https://github.com/GOOOWEI/Galaxy-Buds3-Pro-Widget/issues/new/choose) for reproducible bugs or feature ideas.

- Keep patches focused. Run `python build.py test` and `python build.py build` before submitting. Mention the Android, launcher, earbud and plugin versions you actually tested.
- For changes to connection or mode handling, check case close/open, rapid taps, a missing reply and changes made in Galaxy Wearable. Include relevant tests in `tests/ModeQueueTest.java`.
- Do not commit vendor packages, extracted artwork, signing keys, local paths or raw log dumps. Use original assets and synthetic examples.
- The optional instrumentation APK changes real device settings. Only run it with a connected pair in Off mode and playback paused. It attempts ANC, then Off. Verify the final mode yourself if the test is interrupted.

## 中文

欢迎使用中文或英文参与。反馈问题和建议可从[模板](https://github.com/GOOOWEI/Galaxy-Buds3-Pro-Widget/issues/new/choose)开始。

- 一次提交集中解决一个问题。提交前运行 `python build.py test` 和 `python build.py build`，并注明实际测试的系统、桌面、耳机和插件版本。
- 涉及连接和降噪的改动，请检查合盖、开盖、连续点击、无回报和在智能穿戴中切换的情况。在 `tests/ModeQueueTest.java` 补充相关测试。
- 请使用原创素材和示例数据，勿提交厂商安装包、提取素材、签名密钥、本机路径或完整日志。
- 可选的真机测试会实际切换耳机模式。请先暂停播放，确认耳机已连接且模式为关闭。测试会尝试开启降噪再关闭。若测试中断，请手动确认最终模式。
