# frp-for-android

[![Build Android APK](https://github.com/violetfreesia/frp-for-android/actions/workflows/build.yml/badge.svg)](https://github.com/violetfreesia/frp-for-android/actions/workflows/build.yml)

一个基于 **Kotlin + Jetpack Compose + Material 3** 编写的原生 Android `frpc` 客户端，原生内置对 **mTLS 双向证书认证**、可视化规则管理、实时终端日志与系统快捷磁贴的支持。

## 功能特性

* **原生 `frpc` 内核（`arm64-v8a`）**：通过 `jniLibs/arm64-v8a/libfrpc.so` + `useLegacyPackaging = true` 合法满足 Android 10+ W^X 安全执行规范；启停子进程彻底释放端口与内存，升级内核只需替换单个二进制。
* **mTLS 双向证书一等公民**：
  * 支持系统文件选择器分别导入 `ca.crt` / `frpc.crt` / `frpc.key`；
  * 支持**一键导入 `.zip` 证书包**，自动识别并写入应用私有目录（`0600` 权限，无需外部存储权限）；
  * 自动解析并展示 X.509 证书主题（CN）、过期日期与剩余天数。
* **可视化配置 + `frpc verify` 预检**：
  * 服务端连接（`serverAddr` / `serverPort` / `auth.token` / `natHoleStunServer` / `dnsServer`）；
  * **访问者（Visitors）**：支持 `xtcp` / `stcp` / `sudp`（适合手机远程桌面 RDP、SSH 等私密内网访问）；
  * **代理（Proxies）**：支持 `tcp` / `udp` / `stcp` / `xtcp`；
  * 支持实时查看和复制完整 `frpc.toml`，保存前自动调用内置 `frpc verify` 校验配置合法性。
* **移动设备专属体验**：
  * **前台常驻服务**：通知栏实时显示连接状态、加密模式与一键「重启 / 停止」操作；
  * **下拉快捷磁贴（Quick Settings Tile）**：在系统控制中心一键开关隧道；
  * **暗黑 / 浅色双主题**：自动跟随系统外观，支持日志关键词过滤与开机自启。

* **应用内检查更新**：直接对接本仓库 GitHub Releases，同时比对应用版本与内置 `frpc` 内核版本，支持一键下载并调起系统安装器覆盖升级。

## 快速上手

1. 前往 [Releases](https://github.com/violetfreesia/frp-for-android/releases) 或 [Actions Artifacts](https://github.com/violetfreesia/frp-for-android/actions/workflows/build.yml) 下载最新 `arm64` APK 并安装。
2. 打开应用，切到 **「mTLS」** 页面配置服务端地址、端口与 `auth.token`。
3. 如 `frps` 开启了强制双向 TLS（`transport.tls.force = true`），可将以下 3 个 PEM 文件打成一个 `.zip` 压缩包传到手机，点击 **「一键导入 .zip 证书包」**：
   * `ca.crt`（受信任的 CA 证书链）
   * `frpc.crt`（客户端证书，文件名含 `.crt` / `.pem` 且非 `ca.*`）
   * `frpc.key`（客户端私钥，`.key`）
4. 在 **「访问者」** 或 **「代理」** 页面添加规则后，点击 **「保存并重启」** 即可连接。
5. 建议在手机系统设置中将本应用的省电策略设为 **「无限制」**，并将 **「FRPC 隧道」** 磁贴添加到下拉控制中心。

## 本地构建

环境要求：JDK 17、Android SDK（API 35）。

```bash
# 1. 下载官方最新版 frpc ARM64 内核（默认 latest，也可传入指定版本如 0.72.1）
./scripts/download-frpc.sh latest

# 2. 运行单元测试并打包 Release APK（已启用 R8 瘦身）
./gradlew testDebugUnitTest assembleRelease
```

构建产物位于：`app/build/outputs/apk/release/app-release.apk`。

## GitHub Actions 每日追更与自动发版

仓库内置 `.github/workflows/build.yml`：
* **每日自动检测上游 `fatedier/frp`**：每天北京时间 10:00 自动检查最新 `fatedier/frp` Release：
  * 若上游已发新版且本仓库尚未发版，自动拉取最新 `frpc` 内核、递增 `versionCode`、构建并自动发布新 Release（Tag 格式：`v<App版本>-frp<frp版本>`）；
  * 若上游无新版，直接跳过构建（零无效构建、不重复发版）。
* **每次 Push / 手动触发**：默认自动拉取最新 `fatedier/frp` 构建；在 Actions 页面点 **Run workflow** 可手动指定 `frp_version` 并一键发版。
* **App 内直接更新**：打开应用点击顶部更新图标，自动检查本仓库最新 Release，有新版本时顶部亮绿点并支持一键下载安装。

### 配置固定签名（便于后续无损覆盖更新）

1. 本地生成一把永久签名证书（妥善保存 `.jks` 与密码，**切勿提交到仓库**）：
   ```bash
   keytool -genkeypair -v -keystore release.jks -alias frpc-release \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
2. **GitHub Actions 使用**：在仓库 `Settings → Secrets and variables → Actions` 新增 4 个 Secrets（未配置时自动回退 debug 签名）：
   * `ANDROID_KEYSTORE_BASE64`：`base64 -i release.jks | tr -d '\n'` 的输出
   * `ANDROID_KEYSTORE_PASSWORD`：Keystore 密码
   * `ANDROID_KEY_ALIAS`：密钥别名（如 `frpc-release`）
   * `ANDROID_KEY_PASSWORD`：密钥密码
3. **本地构建使用**：在项目根目录创建 `keystore.properties`（已被 `.gitignore` 忽略）：
   ```properties
   storeFile=release.jks
   storePassword=你的密码
   keyAlias=frpc-release
   keyPassword=你的密码
   ```

## License

MIT
