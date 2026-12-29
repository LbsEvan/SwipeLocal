# 轻划 SwipeLocal 隐私说明

适用于 LbsEvan 独立维护的 Android 版（`io.github.lbsevan.photoswipe`）。

## 照片和记录

应用不申请 `INTERNET` 权限，不要求注册，也不集成广告或使用情况统计服务。点击外部链接时由系统浏览器等应用打开。

- 已整理的媒体 ID 保存在本机 SQLite 数据库中，可在设置中清空。
- 偏好设置和文件夹列表保存在本机 Android DataStore 中。待移入回收站的列表仅保存在内存中。
- 收藏和归类创建的文件位于共享媒体目录 `Pictures/PhotoSwipe/` 或 `DCIM/PhotoSwipe/`。其他有权限的相册应用可以读取，也可能根据其自身设置同步这些文件。
- [应用清单](app/src/main/AndroidManifest.xml) 关闭应用备份；[数据提取规则](app/src/main/res/xml/data_extraction_rules.xml) 排除应用数据的云备份和设备迁移。这些设置不控制系统相册的备份。

## 权限

Android 13 及以上首次整理时请求图片访问权限，开启视频整理时再请求视频权限。Android 14 及以上支持只授权选定的媒体。旧版 Android 使用相应的共享存储读取权限，Android 9 及以下还声明了写入权限。

Android 11 及以上需要系统确认，才会把待处理的原图移入回收站。Android 8–10 停用了删除和移动功能。
