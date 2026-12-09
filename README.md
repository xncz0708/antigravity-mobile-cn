# Antigravity 中文版（Android 融合加固客户端）

面向官方 `https://antigravity.google.com` Remote Control 的轻量级、安全加固 Android 客户端，通过 **GitHub Actions 云端自动编译 APK**（本机无需安装 JDK / Android Studio）。

## 架构来源与取舍（双 MIT 合规融合）

| 模块 | 来源 | 说明 |
|---|---|---|
| 核心骨架、前台保活、语音/相机权限、严格 SSL 校验、用量 HUD | `direraven1143/antigravity-remote-wrapper-android` (MIT) | 零第三方外联、禁明文 HTTP、完整支持官方远程控制 |
| 后台防节流（`onWindowVisibilityChanged`） | `SucyMambavarang/antigravity_app` (MIT) | 融合进 `AntigravityWebView`，切后台或锁屏不轻易冻断流式会话 |
| 多 Google 账号防跳回（`AccountSessionGuard`） | `SucyMambavarang/antigravity_app` (MIT) | 锁定 `/u/0/`、`/u/1/` 索引，菜单一键切换账号；已清除所有本地桥接残留 |
| 上传大图自动压缩（`ImageUploadOptimizer`） | `SucyMambavarang/antigravity_app` (MIT) | 超过 450 KB 的截图/照片后台自动压缩至 ≤2048px JPEG，GIF/SVG/非图片保持原样 |
| 内置无损中文汉化（`assets/zh_cn.js`） | 本项目新增 (MIT) | 严格仅改纯文本节点 + `MutationObserver`（零 `innerHTML` 兼容 Trusted Types），自动跳过代码块与 Diff；菜单支持热切换中/英 |
| 指纹 / 生物识别应用锁（`BiometricLockManager`） | 本项目基于 AndroidX 重写 (MIT) | 支持指纹、面容与锁屏密码兜底，离开应用超过 15 秒自动锁定 |
| **已彻底剔除的糟粕** | — | 无 `pc_bridge`（远离 `#2053` 内部 ConnectRPC 红线）、无 `window.fetch` 本地劫持、无 `REQUEST_INSTALL_PACKAGES` 静默 OTA、无明文 HTTP、无私网跳过 SSL、无 `pauseTimers()` 断连缺陷 |

## 安全加固项
* `AndroidManifest.xml` 已显式关闭 `android:allowBackup="false"` 与 `android:usesCleartextTraffic="false"`。
* 三个 `document-start` 脚本拆分独立注册（规避 Android Binder 1MB 上限并覆盖远程内嵌子帧），各脚本首行严格白名单校验（顶层仅限 `antigravity.google.com` / `antigravity.google`，子帧校验 `isOfficialTopUrl()`，彻底排除 `accounts.google.com` 等登录页）。
* 独立应用包名 `com.antigravity.mobile.cn`，可与浏览器 PWA 共存互不干扰。

## 云端获取 APK
推送到 `main` 分支后，打开仓库 **Actions → Build Android APK**，待绿勾完成后下载底部 Artifacts 中的 `Antigravity-Mobile-CN-APK`（内含 `Antigravity-Mobile-CN-debug.apk`）直接安装到 Android 手机即可。
