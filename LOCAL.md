# 轻划 SwipeLocal 构建说明

包名 `io.github.lbsevan.photoswipe`。可与上游版本同时安装；各自的整理记录独立，两者访问的是同一份系统相册。

## 本机构建

在项目根目录运行：

```sh
android-gradle testDebugUnitTest lintDebug assembleDebug assembleRelease --max-workers=4
```

`~/.local/bin/android-gradle` 仅对该命令设置 JDK 17 和 `~/Android/Sdk`，沿用仓库 Gradle Wrapper 和 `~/.gradle` 缓存。其他机器可配置 JDK 17、SDK 34 和 Build Tools 34.0.0 后直接使用 `./gradlew`。不要同时在同一目录启动两个构建。

正式包位于 `app/build/outputs/apk/release/app-release.apk`。签名文件 `~/.config/photoswipe/signing/release.p12` 和口令文件 `password` 仅限本机用户读取。请将二者加密离线备份，不要提交或分享。丢失密钥就无法用原签名升级。调试包使用独立的 `.debug` 包名。

## 稳定版发布

在 `main` 上更新 `versionCode`、`versionName` 和 `CHANGELOG.md`，通过测试后在本机签名。核对证书后创建 `v主版本.次版本.补丁号` 格式的标签。在 GitHub Release 草稿中先上传 `SwipeLocal.apk`，写入文件 SHA-256，再发布为稳定版。固定文件名用于 README 中的下载链接。不要把密钥或口令交给 GitHub Actions。

[安装包保留工作流](.github/workflows/retain-apks.yml) 按发布时间保留最近 10 个含 APK 的稳定版。仅删除更早稳定版的 APK 附件，其他附件、发布记录、标签、预发布版和草稿均保留。如果在发布后补传 APK，可从 Actions 手动运行该工作流。

## 数据与兼容性

- 使用本地 SQLite 保存整理记录，关闭应用备份。待确认项目只保存在内存中，进程退出后不再排队。
- Android 11 及以上由系统确认移入回收站。Android 8–10 暂停左滑删除和下滑移动，避免永久删除。
- 收藏会复制文件。移动时先复制并核对字节数，原图随后进入待确认列表。取消或撤销不会清除新副本。字节数校验不能保证元数据逐字节一致。
- Android 13 及以上首次只请求图片相关权限，开启视频时再请求视频权限。
- 兼容性目标为 Android APK 环境。没有原生鸿蒙 HAP 构建。

## 真机验收（待执行）

只用可丢弃的测试相册。分别验证部分授权、撤销、取消系统确认、进程重启、存储不足、回收站恢复、照片与视频混合整理。测试前保留原始副本，检查恢复后文件内容及拍摄时间。

连接授权设备，使用 `adb devices -l` 核对设备。安装本地签名包后，先记录设备型号、系统版本和相册数量。预热后运行：

```sh
adb shell dumpsys gfxinfo io.github.lbsevan.photoswipe reset
adb shell dumpsys meminfo io.github.lbsevan.photoswipe
adb shell dumpsys gfxinfo io.github.lbsevan.photoswipe framestats
```

在 2–3 GB 内存的实机上分别测试冷启动、大相册加载和连续滑动。按 15 分钟间隔记录 PSS、卡顿帧和崩溃；目标为 4 小时、1 万次滑动无崩溃和持续内存增长。独立验证鸿蒙机型上的媒体权限、回收站和恢复行为。
