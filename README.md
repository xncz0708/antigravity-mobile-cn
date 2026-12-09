# Antigravity 中文版（Android 融合加固客户端）

[![Build Android APK](https://github.com/xncz0708/antigravity-mobile-cn/actions/workflows/build-apk.yml/badge.svg)](https://github.com/xncz0708/antigravity-mobile-cn/actions/workflows/build-apk.yml)
[![Latest Release](https://img.shields.io/github/v/release/xncz0708/antigravity-mobile-cn)](https://github.com/xncz0708/antigravity-mobile-cn/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](./LICENSE)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84.svg)](./app/build.gradle.kts)

面向官方 **[`antigravity.google.com`](https://antigravity.google.com)** Remote Control 的轻量级、安全加固 Android 客户端。全程通过 **GitHub Actions 云端自动测试、签名编译并发布 Release**，本机无需安装 JDK 或 Android Studio，独立包名 `com.antigravity.mobile.cn` 可与浏览器 PWA 共存。

---

## 核心特性

### 1. 全量无损中文界面
- **内置 5,700+ 词条词典（`assets/zh_cn_dict.json` + `zh_cn.js`）**：同步桌面端常用词条，覆盖 Shadow DOM、同源/跨域远程子帧及 SPA 路由切换。
- **纯文本节点替换**：仅通过 `MutationObserver` 修改文本节点，零 `innerHTML`（完整兼容 Trusted Types），自动跳过代码块与 Diff 内容；菜单支持随时热切换中/英文。

### 2. 移动端远程会话增强
- **前台保活与智能心跳（`ConnectionKeepAliveService` / `HeartbeatPolicy`）**：WebView 屏蔽后台节流（`onWindowVisibilityChanged`），支持按网络与省电模式自适应心跳（Wi-Fi 后台最长 60 分钟、蜂窝网络 15 分钟、系统省电模式自动退避）。
- **后台审批与完成提醒（`SessionAlertNotifier`）**：应用退至后台时，当远程会话需要审批或生成完成，自动发送高优先级本地通知与震动提示（内置 8 秒防抖）。
- **高危按钮警示框（`session_observer.js`）**：对页面中的高危操作审批按钮自动高亮警示框，防止移动端误触（可在菜单随时开关）。
- **自定义快捷短语（`CustomQuickPhrases`）**：内置「先给方案」「中文简报」并支持自由增删与一键填入/直发，适配 Lexical 编辑器输入注入。
- **多 Google 账号防跳回（`AccountSessionGuard`）**：锁定 `/u/0/`、`/u/1/` 等账号索引，防止重连跳回默认账号，支持菜单一键切换与备注标签。
- **大图上传自动压缩（`ImageUploadOptimizer`）**：超过 450 KB 的截图或照片自动在后台压缩至最长边 ≤ 2048px JPEG（86% 质量）；GIF、SVG、小图及非图片文件保持原样不改动。
- **实时用量 HUD & 分享直达**：顶部/面板展示会话用量信息，支持系统「分享文本 → 发送到 Antigravity」以及语音/相机权限接入。

### 3. 安全与隐私加固
- **指纹 / 面容 / 锁屏密码应用锁（`BiometricLockManager`）**：基于 AndroidX `BiometricPrompt` 实现，离开应用超过 15 秒自动锁定，保护远程审批操作。
- **严格主机白名单与零登录页注入**：三个 `document-start` 脚本拆分独立注册（规避 Android Binder 1 MB 上限），首行强制校验顶层域名仅限 `antigravity.google.com` / `antigravity.google`，明确排除 `accounts.google.com` 等认证页。
- **严守合规边界**：
  - 零第三方外联与遥测，不内置 `pc_bridge`（远离内部 ConnectRPC 红线），不劫持 `window.fetch`。
  - `AndroidManifest.xml` 显式关闭 `android:allowBackup="false"` 与 `android:usesCleartextTraffic="false"`，全链路强制 HTTPS 与严格 SSL 校验。
- **SHA-256 校验应用内更新（`AppUpdater`）**：
  - 仅允许从本仓库官方 GitHub Releases（`github.com` / `api.github.com` / `*.githubusercontent.com` HTTPS 域）拉取 `version.json` 与 APK。
  - 下载后严格比对 `SHA-256` 摘要，校验通过后调起 Android 系统安装确认页（`REQUEST_INSTALL_PACKAGES` 仅用于此人工确认更新流程，绝无静默安装）。

---

## 下载与安装

### 方式一：直接下载签名版 APK（推荐）
1. 前往 **[Releases 页面](https://github.com/xncz0708/antigravity-mobile-cn/releases/latest)**。
2. 下载 **`Antigravity-Mobile-CN-release.apk`** 安装到 Android 8.0 及以上设备（可对照同页面 `version.json` 中的 `sha256` 核验完整性）。
3. 后续有新版本时，可直接在应用内检查更新，自动校验 SHA-256 并跳转系统安装。

### 方式二：从 GitHub Actions 获取构建产物
打开仓库 **Actions → Build Android APK**，进入最新绿勾记录，在页面底部 **Artifacts** 下载 `Antigravity-Mobile-CN-APK`（已配置签名 Secrets 时包含 `release.apk`，否则自动回退为 `debug.apk`）。

---

## 自行构建与 Fork 配置

本仓库使用 **JDK 17 + Gradle 8.5 + Android API 34**（`minSdk 26`）。

### 云端自动签名发布（GitHub Actions）
Fork 本仓库后，在 **Settings → Secrets and variables → Actions** 配置以下 4 个 Secret，每次推送 `main` 即会自动跑完单测、编译签名 APK 并更新对应 `v<versionName>` Release：

| Secret 名称 | 说明 |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | PKCS12（`.p12`）签名文件的 Base64 编码内容 |
| `RELEASE_STORE_PASSWORD` | Keystore 密码 |
| `RELEASE_KEY_ALIAS` | 签名密钥别名 |
| `RELEASE_KEY_PASSWORD` | 密钥密码 |

> 未配置上述 Secrets 时，CI 仍会自动跑通单元测试并产出 `Antigravity-Mobile-CN-debug.apk` 供调试下载；签名临时文件在构建结束时通过 `if: always()` 自动销毁。

### 本地构建
复制 `keystore.properties.example` 为 `keystore.properties`（已被 `.gitignore` 忽略）并填入本地签名配置，执行：

```bash
gradle testDebugUnitTest --no-daemon
gradle assembleRelease --no-daemon
```

---

## 开源来源与协议

本项目采用 **[MIT License](./LICENSE)** 开源，基于以下 MIT 项目整合、重构并加固：

| 模块 | 上游来源 | 说明 |
|---|---|---|
| 核心应用骨架、前台保活、语音/相机权限、严格 SSL 校验、用量 HUD | [`direraven1143/antigravity-remote-wrapper-android`](https://github.com/direraven1143/antigravity-remote-wrapper-android)（MIT） | 基础 WebView 容器与安全边界 |
| 后台防节流、多账号索引锁（`AccountSessionGuard`）、大图压缩（`ImageUploadOptimizer`） | [`SucyMambavarang/antigravity_app`](https://github.com/SucyMambavarang/antigravity_app)（MIT） | 剔除所有本地桥接与不安全配置后重构合入 |
| 中文界面词典参考 | `qqxpee (antigravity2-cn)`（MIT） | 结合本项目 Shadow DOM / iframe 遍历与桌面词条同步扩展 |
| 生物识别锁、后台提醒、高危警示框、快捷短语、SHA-256 OTA 更新与 CI | 本项目新增（MIT） | 独立重写与持续维护 |
