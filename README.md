# PhotoSwipe · 离线相册整理

在 Android 手机上用四个方向的滑动整理照片和视频。支持中文界面，整理记录保存在本机，无需登录。应用不申请联网权限。

## 项目来源与致谢

本项目从 [Leonxlnx/image-sorter-app](https://github.com/Leonxlnx/image-sorter-app) 的 **`main` 分支** Fork 而来。起点是提交 [`3430f0a`](https://github.com/Leonxlnx/image-sorter-app/tree/3430f0a708d55e096ee5f98494e864ab1b9a4007)，对应上游 **[v1.3.1](https://github.com/Leonxlnx/image-sorter-app/releases/tag/v1.3.1)**。该提交与上游 v1.3.1 标签 [`af1f792`](https://github.com/Leonxlnx/image-sorter-app/commit/af1f79297921fccb44b441af776387c8f87ed73a) 之间只有 README 安装说明的差异，应用源码相同。

感谢 **[Leon（Leonxlnx）](https://github.com/Leonxlnx)** 开发 PhotoSwipe，并以 [MIT 许可证](LICENSE) 开放源码。原作的四向滑动、批量确认和文件夹管理，让我们能直接在一套好用的交互基础上继续开发。

从 **v1.3.2** 起，LbsEvan 在本仓库的 `main` 分支独立维护和发布，按日常使用需求迭代。后续版本号和开发计划由本仓库管理，暂无定期同步上游的计划。下文的改动和使用说明仅适用于本仓库版本。

## v1.3.2 做了哪些改动

| 方面 | 相对上游 v1.3.1 的改动 |
| --- | --- |
| 中文界面 | 增加中文导航、手势提示、设置和错误提示。 |
| 照片安全 | 将直接删除改为请求移入系统回收站。移动前核对源文件大小、写入字节数和副本大小；检查失败时保留原图。 |
| 滑动与撤销 | 拖动时直接更新坐标，松手后再执行动画。操作前核对当前照片，修复撤销后卡片重复的问题。 |
| 整理记录 | 用 SQLite 按照片 ID 增删记录，避免每滑一张就重新解析并写入全部历史。 |
| 低内存设备 | 限制预览分辨率、图片内存缓存和预加载卡片数量，减少阴影和切换动画。 |
| 权限与备份 | Android 13 及以上开启视频整理时才请求视频权限。关闭应用云备份和设备迁移。 |
| 安装与签名 | 使用独立包名 `io.github.lbsevan.photoswipe`，发布密钥由构建者在仓库外保管。可与原版同时安装。 |

[查看首版改动](https://github.com/LbsEvan/image-sorter-app/commit/d1c50dd29c358c93c26dd9bab6450f262853e850) · [版本记录](CHANGELOG.md) · [隐私说明](PRIVACY.md)

## 四个手势

| 手势 | 效果 |
| --- | --- |
| ← 左滑 | 加入待删除列表。系统确认后才移入回收站。 |
| → 右滑 | 原图留在原处，标记为已整理。 |
| ↑ 上滑 | 复制一份到收藏文件夹，原图留在原处。 |
| ↓ 下滑 | 复制到指定文件夹，原图加入待移入回收站的列表。 |

长按可预览。**收藏会多占一份存储空间。** 归类后若撤销操作或取消系统确认，原图和已经写入的副本都会保留。待确认列表只保存在内存里，进程退出后不会继续执行。

## 兼容性与构建

- 建议使用 Android 11 或以上版本。Android 8–10 缺少同样的系统回收站接口，本版停用了左滑删除和下滑移动。
- 目前提供 Android APK 构建方式。未验证纯血鸿蒙兼容性，也未完成低端机长时间压测。
- 使用 JDK 17、Android SDK 34 和仓库自带的 Gradle Wrapper。在项目根目录运行 `./gradlew testDebugUnitTest lintDebug assembleDebug`。
- 调试包输出到 `app/build/outputs/apk/debug/app-debug.apk`。正式签名和真机验证见 [构建说明](LOCAL.md)。上游发布页的 APK 是原作者版本。

## 许可

沿用 [MIT 许可证](LICENSE)，保留原作者版权声明：Copyright (c) 2024 Leon。
