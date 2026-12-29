# 版本记录

## v1.3.3 · 轻划 SwipeLocal

- 应用中文名改为「轻划」，英文名改为 SwipeLocal，设置页指向新仓库。
- 沿用 v1.3.2 的包名、签名和存储目录，支持覆盖升级。未增加权限。
- 通过 GitHub Releases 发布安装包，保留最近 10 个稳定版本的 APK。

## v1.3.2 · PhotoSwipe 中文版

基于 [Leonxlnx/image-sorter-app 的 main 分支](https://github.com/Leonxlnx/image-sorter-app/tree/3430f0a708d55e096ee5f98494e864ab1b9a4007)（应用源码对应 v1.3.1），由 LbsEvan 独立维护。

- 新增中文界面，按需请求视频权限，关闭应用备份。
- 引入系统回收站和复制大小校验，修正撤销和滑动时的卡片状态。
- 用 SQLite 保存整理记录，限制低内存设备的预览和缓存开销。
- 使用独立包名和仓库外的签名密钥。

此版本的应用源码与[原维护仓库的 v1.3.2](https://github.com/LbsEvan/image-sorter-app/tree/v1.3.2) 相同。
