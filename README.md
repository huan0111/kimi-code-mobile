# Kimi Code Mobile

Kimi Code Mobile 是一款**非官方** Android 客户端，用于在手机中打开 Kimi Code Desktop 的官方远程控制页面，查看已有对话进度、继续原对话、处理审批、切换会话与重连。

本项目基于 [KimiRC 0.1.11](https://github.com/Yann-Up/coding-for-rc) 修改，保留其 MIT 许可与署名。Kimi Code Mobile 与 Moonshot AI 没有隶属、授权或背书关系；“Kimi”“Kimi Code”等名称归相应权利人所有。

当前源码版本：`0.1.11-ka01.10 (10)`，包名：`com.ka01.remote`。

## 功能

- 官方远控 WebView、原对话续聊、审批、进度、停止与重连。
- 全屏项目/会话两级导航、项目展开状态与滚动位置恢复。
- 多账号登录状态隔离、设备书签、扫码或粘贴配对链接。
- 应用锁、登录状态查看、通知、截屏保护、主题与缓存清理。
- 本地 APK 升级，以及配置自有 CNB / GitHub 的在线更新。

不包含模型服务、语音服务、广告、统计遥测或第三方账号系统。应用本身不替代 Kimi 账号与官方远控服务。

## Android 要求与安装

- Android 9（API 28）或更高版本。
- 从可信来源取得 APK 和对应 SHA-256，核对后再安装。
- 首次从文件安装时，系统可能要求允许该应用“安装未知应用”。
- 覆盖升级必须保持 `com.ka01.remote` 包名、更高的 `versionCode` 和相同签名证书。签名不同的版本不能直接覆盖，请先备份并谨慎决定如何处理，不要为升级而泄露或清除账号数据。
- 在 Kimi Code Desktop 的官方远控页面生成配对链接，通过应用扫码或粘贴添加设备。

**当前 APK 尚未公开，首版测试期没有可下载的更新。** 首次 `.10` 试装使用本人取得的本地 APK 手动安装；已有 `.9` 的用户通过本地 APK 覆盖升级到 `.10`，不能依赖在线更新取得首版。

可使用 Android SDK Build Tools 核对 APK：

```bash
apksigner verify --print-certs Kimi-Code-Mobile-0.1.11-ka01.10.apk
sha256sum Kimi-Code-Mobile-0.1.11-ka01.10.apk
```

macOS 可使用 `shasum -a 256` 替代 `sha256sum`。

## 升级与当前更新源状态

“设置 → 选择本地升级包”始终可用。应用会先复制到私有缓存，再校验包名、版本、签名，最后交给 Android 系统显示安装确认。

`.10` 试装版在构建时明确配置以下两个自有地址：

- CNB 清单：`https://cnb.cool/huan0111/kimi-code-mobile/-/git/raw/main/latest.json`
- GitHub API：`https://api.github.com/repos/huan0111/kimi-code-mobile/releases/latest`

首版测试期尚未发布可下载的更新，上述位置可能暂时没有 Release 或清单。此时手动检查可能提示暂时无法获取更新信息，后台检查失败则保持静默；不会把失败伪报为“已是最新版”，也不针对 404 做特殊测试处理。

更新流程为：首页解锁约 10 秒后后台检查，每 24 小时最多一次；发现新版本后显示红点，由用户主动查看更新内容并同意下载。CNB 优先，失败后回退 GitHub；下载可取消或重试，交系统安装前再次校验文件完整性、包名、版本与签名。

## 隐私与数据流

- 登录、Cookie、配对和对话由 WebView 与 `https://code-rc.kimi.com/` 等官方 Kimi 域名交互。使用官方服务时，相应数据仍受官方服务规则约束。
- 配对链接使用 Android Keystore 的 AES-GCM 密钥加密后保存在本机。各账号使用独立进程和 WebView 数据目录隔离登录状态。
- “登录状态”面板只有在本人通过系统锁屏验证后才读取并显示 Cookie，默认掩码，面板强制截屏保护。
- 系统通知使用固定状态文案，不携带网页标题或对话正文；通知与截屏保护默认值偏向隐藏内容。
- 更新检查只访问上述自有 CNB / GitHub 地址。请求不包含账号、Cookie、配对链接、项目名或对话内容；下载地址和重定向受域名及仓库路径限制。
- 不加入分析 SDK、广告、遥测、远程日志或作者服务器。
- `allowBackup=false`，WebView 禁用明文流量、文件访问、第三方 Cookie 和远程调试，SSL 错误不会被绕过。

### 权限用途

| 权限 | 用途 |
| --- | --- |
| 网络 | 官方远控网页及自有更新源 |
| 安装未知应用 | 用户主动选择或确认 APK 后交给系统升级 |
| 生物识别 | 应用锁与查看登录状态前本人验证 |
| 相机 | 扫描配对二维码，不需要时无需授权 |
| 通知、振动 | 远控状态提醒 |

不申请麦克风、通讯录、位置或短信权限。

## 自行构建

无需 Gradle、AndroidX、GMS 或原生库。构建脚本直接使用 `aapt2 → javac → d8 → zipalign → apksigner`。

准备：

- JDK 21 或更高版本。
- Android SDK Platform 34、Build Tools 35.0.0 或更高版本。
- Python 3（或 `zip`）、`curl`、`sha256sum`。
- 仓库已附带固定哈希的 ZXing Core 3.5.3，正常构建不需要下载依赖。

基础环境：

```bash
export ANDROID_HOME=/path/to/android-sdk
export PATH=/path/to/jdk-21/bin:$PATH
```

输出位于 `dist/`。未提供签名环境变量时使用本机调试签名，只适合测试。

正式发布应使用自己保管的签名密钥，并通过文件提供口令，避免把口令写进命令历史或源码：

```bash
export RELEASE_STORE_FILE=/path/to/private.keystore
export RELEASE_STORE_PASS_FILE=/path/to/private-store-pass.txt
export RELEASE_KEY_ALIAS=your_alias
export RELEASE_KEY_PASS_FILE=/path/to/private-key-pass.txt
```

相同私钥与库口令时，可省略 `RELEASE_KEY_PASS_FILE`。签名材料不得放入公开目录。覆盖已安装版本必须继续使用相同签名。

### 配置双源并构建

构建脚本接受两个可选环境变量；不配置时不启用在线更新。本 `.10` 试装版的正式构建显式使用：

```bash
export KA01_UPDATE_CNB_MANIFEST_URL="https://cnb.cool/huan0111/kimi-code-mobile/-/git/raw/main/latest.json"
export KA01_UPDATE_GITHUB_API_URL="https://api.github.com/repos/huan0111/kimi-code-mobile/releases/latest"
bash build.sh
```

不要配置上游作者的仓库。CNB 清单与 GitHub Release 必须提供更高的 `versionCode`、预期 APK 文件名、准确大小和 SHA-256；GitHub Release 正文还需包含“版本代码”行。发布前应在隔离环境验证清单和下载回退。

## 依赖、图标与许可

- KimiRC 0.1.11：MIT，原署名保留在 `LICENSE`。
- Kimi Code Mobile 修改：MIT，见 `NOTICE`。
- ZXing Core 3.5.3：Apache-2.0，仅用于二维码解码。Jar 固定 SHA-256 为 `8d8064c1636fdaef7189dd9055c7d59950a8940a12f2293956446ec3c109fd82`，完整许可位于 `licenses/Apache-2.0.txt`。
- 图标、启动图和通知美术来自上游 `assets/logo.png`，源图及重生成脚本一并保留。重新生成图标需要 Pillow；正常构建不需要 Pillow。

详细归属见 `NOTICE`。构建脚本会将 MIT、NOTICE 和 Apache-2.0 文本放入 APK 的 `assets/licenses/`。本目录不包含 CI 发布工作流、私有签名、真实截图、测试数据或构建产物。

## 联系作者

有使用反馈、技术问题或合作想法，欢迎发邮件给我：[tanhuan900111@gmail.com](mailto:tanhuan900111@gmail.com)。
