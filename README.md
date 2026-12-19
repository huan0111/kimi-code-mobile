# <img src="res/mipmap-xxxhdpi/ic_launcher.png" width="48" height="48" alt=""> Kimi Code Mobile

**离开电脑，也能用手机接着指挥 Kimi Code。**

Kimi Code Mobile 是一款非官方的 Kimi Code 安卓客户端。用手机连接电脑上的 Kimi Code Desktop，按项目找到原来的会话，就能查看执行进度、处理权限审批、继续发指令。任务仍在电脑上运行。

**[国内下载 APK](https://cnb.cool/huan0111/kimi-code-mobile/-/releases/download/1.1/Kimi-Code-Mobile-1.1.apk)** · [GitHub 下载 APK](https://github.com/huan0111/kimi-code-mobile/releases/download/1.1/Kimi-Code-Mobile-1.1.apk) · [版本说明](https://github.com/huan0111/kimi-code-mobile/releases/tag/1.1)

非官方安卓版 · Android 9+ · **1.1 正式版**

认准双手捧着手机的蓝色助手图标。已有用户可在「设置 → 检查更新」中直接升级，无需卸载。

## 同时跑着几个任务，怎么来回切换？

我们参考了 **Codex 手机版** 的项目导航，把半屏弹窗改成全屏项目页。会话里保留 **Kimi Code** 原有的布局和操作习惯。

![项目列表的浅色和深色示例，当前会话为设计手机界面，运行中的会话为测试新版应用](docs/images/projects.png)

*项目列表示例 · 使用虚构数据展示项目页样式。*

- **按项目找会话。** 展开「移动端开发」，就能在同一个项目下找到设计界面和测试应用的两段对话。
- **看哪个任务还在跑。** 上图中，蓝字「设计手机界面」是当前会话。另一行的转圈表示「测试新版应用」还在执行。
- **返回原来的位置。** 从会话返回项目列表时，尽量保留展开的项目和滚动位置。再返回就是设备页，可以换电脑或进入设置。

## 熟悉的 Kimi Code 界面

项目列表的选中样式参考了 Kimi Code 桌面端的搜索面板。当前会话只用蓝字标识，按下时短暂显示灰底，松手后灰底消失。设备列表和项目页都采用简洁的细灰边框，按下设备时也会显示灰色。设备、项目和会话页的标题统一为常规字重。

在手机上，你发出的灰色消息和 AI 的普通回复现在使用相同的字体、字号和行距。调整字号时，发出的消息、回复、项目名和会话名会一起缩放。文件夹图标和缩进帮助你区分项目和会话。

进入会话，正文、任务进度、模型选择、权限和输入框仍由 Kimi 官方远控页提供。你可以在原来的对话里继续安排工作，不用把上下文复制到手机上。

## 回消息、断网、换电脑时会怎样？

- **切出去回消息。** 短暂离开后再回来，或回到设备列表再点同一台电脑，应用会尽量保留原页面，减少重复加载。
- **路上网络不稳。** 已打开的页面不会因切回前台就被强制刷新。首次打开因断网失败时，恢复联网后会自动重试，也可以点提示手动重试。
- **有几台电脑或多个账号。** 可以保存多台设备，各账号的登录状态独立。应用只保留最近一台设备的远控页，切换设备或账号时关闭旧页面。

任务仍在电脑上执行。请保持电脑在线并开启 Kimi Code 远程控制。手机端没有常驻保活服务，系统回收应用或登录过期后可能需要重新连接。

## Kimi Code 有手机版吗？

如果想用手机接着操作电脑上的 Kimi Code，可以按[官方远程控制指南](https://www.kimi.com/code/docs/kimi-code-desktop/remote-control.html)开启远控，用手机浏览器打开电脑端生成的链接。想在安卓手机上安装 App，还可以用 **Kimi Code Mobile**。这是社区独立维护的客户端，支持全屏项目列表、运行状态提示和多设备切换。

**Kimi Code 安卓版 APK 在哪里下载？** [国内下载（腾讯 CNB）](https://cnb.cool/huan0111/kimi-code-mobile/-/releases)和 [GitHub 最新版](https://github.com/huan0111/kimi-code-mobile/releases/latest)提供相同的安装包。请选择以 `.apk` 结尾的文件，手机上不需要解压源码。

**电脑关机后，手机还能继续跑任务吗？** 不能。请保持电脑唤醒、联网并运行 Kimi Code Desktop。手机负责远程操作，文件操作和命令执行仍由电脑完成。

**可以用 iPhone 吗？** 本项目只提供 Android 9 及以上版本的 APK。iPhone 用户可以使用官方远程控制网页。

## 如何用安卓手机远程控制电脑上的 Kimi Code？

1. 确认账号有远程控制权限。在电脑的 Kimi Code Desktop 中打开「设置 → 远程控制」，开启后找到配对二维码或链接。
2. 在安卓手机上下载并安装上方的 **APK**。发布页里的 Source code 压缩包无需下载。
3. 打开应用，在「远程设备」页点 **＋**，扫码或粘贴配对链接。保存后点设备名，用与电脑端相同的 Kimi 账号登录，选择项目和会话。请勿分享配对二维码或链接。

## 已安装的用户怎么升级

- **手动更新** 在「远程设备 → 设置 → 检查更新」中查看新版。较早版本的入口叫「版本」。
- **自动检查** 开启自动检查后，解锁时在后台检查，每 24 小时最多一次。首页出现「有新版本」时，由你决定是否下载安装。
- **本地升级** 可下载本项目签名相同、版本更高的 APK，在「设置 → 选择本地升级包」中打开。无需卸载旧版。

## 隐私与安装校验

请保管好配对链接和二维码。截屏保护可在设置中调整。反馈问题前请遮挡设备名、项目路径、账号和对话内容。

- 登录、Cookie、配对和对话由 WebView 与 `https://code-rc.kimi.com/` 等官方 Kimi 域名交互。使用官方服务时，相应数据仍受官方服务规则约束。
- 配对链接使用 Android Keystore 的 AES-GCM 密钥加密后保存在本机。各账号使用独立进程和 WebView 数据目录隔离登录状态。
- “登录状态”面板只有在本人通过系统锁屏验证后才读取并显示 Cookie，默认掩码，面板强制截屏保护。
- 系统通知使用固定状态文案，不携带网页标题或对话正文。通知与截屏保护默认值偏向隐藏内容。
- 应用只向本项目的 CNB 和 GitHub 更新源检查版本。请求不包含账号、Cookie、配对链接、项目名或对话内容。下载地址和重定向受域名及仓库路径限制。
- 不加入分析 SDK、广告、遥测、远程日志或作者服务器。
- `allowBackup=false`，WebView 禁用明文流量、文件访问、第三方 Cookie 和远程调试，SSL 错误不会被绕过。

### 权限用途

| 权限 | 用途 |
| --- | --- |
| 网络 | 官方远控网页及自有更新源 |
| 查看网络状态 | 网络恢复后重试加载失败的官方远控页 |
| 安装未知应用 | 用户主动选择或确认 APK 后交给系统升级 |
| 生物识别 | 应用锁与查看登录状态前本人验证 |
| 相机 | 扫描配对二维码，不需要时无需授权 |
| 通知、振动 | 远控状态提醒 |

不申请麦克风、通讯录、位置或短信权限。

### 安装包校验

两个下载入口提供同一份 APK。应用优先从 CNB 检查更新，失败后尝试 GitHub。交给 Android 安装前会校验文件完整性、包名、签名和版本。包名为 `com.ka01.remote`。首次安装时，Android 可能要求你允许当前应用安装 APK。

也可以使用 Android SDK Build Tools 核对 APK。

```bash
apksigner verify --print-certs Kimi-Code-Mobile-1.1.apk
sha256sum Kimi-Code-Mobile-1.1.apk
```

macOS 可使用 `shasum -a 256` 替代 `sha256sum`。

## 自行构建

无需 Gradle、AndroidX、GMS 或原生库。构建脚本直接使用 `aapt2 → javac → d8 → zipalign → apksigner`。

请先准备以下工具。

- JDK 21 或更高版本。
- Android SDK Platform 34、Build Tools 35.0.0 或更高版本。
- Python 3（或 `zip`）、`curl`、`sha256sum`。
- 仓库已附带固定哈希的 ZXing Core 3.5.3，正常构建不需要下载依赖。

设置构建环境。

```bash
export ANDROID_HOME=/path/to/android-sdk
export PATH=/path/to/jdk-21/bin:$PATH
```

输出位于 `dist/`。未提供签名环境变量时使用本机调试签名，只适合测试。

正式发布应使用自己保管的签名密钥，并通过文件提供口令，避免把口令写进命令历史或源码。

```bash
export RELEASE_STORE_FILE=/path/to/private.keystore
export RELEASE_STORE_PASS_FILE=/path/to/private-store-pass.txt
export RELEASE_KEY_ALIAS=your_alias
export RELEASE_KEY_PASS_FILE=/path/to/private-key-pass.txt
```

相同私钥与库口令时，可省略 `RELEASE_KEY_PASS_FILE`。签名材料不得放入公开目录。覆盖已安装版本必须继续使用相同签名。

### 配置双源并构建

构建脚本接受两个可选环境变量。留空时不启用在线更新。1.1 正式版使用以下配置。

```bash
export KA01_UPDATE_CNB_MANIFEST_URL="https://cnb.cool/huan0111/kimi-code-mobile/-/git/raw/main/latest.json"
export KA01_UPDATE_GITHUB_API_URL="https://api.github.com/repos/huan0111/kimi-code-mobile/releases/latest"
bash build.sh
```

不要配置上游作者的仓库。CNB 清单与 GitHub Release 必须提供更高的 `versionCode`、预期 APK 文件名、准确大小和 SHA-256。GitHub Release 正文还需包含“版本代码”行。发布前应在隔离环境验证清单和下载回退。

## 项目来源与许可

本项目基于 [KimiRC 0.1.11](https://github.com/Yann-Up/coding-for-rc) 修改，保留原作者署名与 MIT 许可。Kimi Code Mobile 由社区独立维护，与 Moonshot AI 和 OpenAI 均无隶属关系，未获官方背书。相关名称归各自权利人所有。

- 本项目的修改同样采用 MIT 许可。详见 [LICENSE](https://github.com/huan0111/kimi-code-mobile/blob/main/LICENSE) 和 [NOTICE](https://github.com/huan0111/kimi-code-mobile/blob/main/NOTICE)。
- ZXing Core 3.5.3 采用 Apache-2.0 许可，仅用于二维码解码。Jar 固定 SHA-256 为 `8d8064c1636fdaef7189dd9055c7d59950a8940a12f2293956446ec3c109fd82`，完整许可位于 `licenses/Apache-2.0.txt`。
- 手机图标的源文件为 [artwork/phone.svg](artwork/phone.svg)。构建时直接使用仓库中的 PNG。如需重新生成图标，先用 Node.js 和 Playwright 运行 `node tools/render-phone-svg.cjs`，再安装 Pillow 并依次运行 `python3 tools/make-icons.py` 和 `python3 tools/make-notification-icon.py`。通知栏使用[专用的单色图标](artwork/notification.svg)，由安卓系统根据背景着色。

详细归属见 `NOTICE`。构建脚本会将 MIT、NOTICE 和 Apache-2.0 文本放入 APK 的 `assets/licenses/`。示例图片使用虚构数据。

## Is there a Kimi Code app for Android?

**Kimi Code Mobile** is an unofficial Android client for Kimi Code Desktop. [Download the latest APK](https://github.com/huan0111/kimi-code-mobile/releases/latest) for Android 9 or later. Enable Remote Control on your computer, scan the pairing QR code in the app and sign in with the same Kimi account. You can switch projects, check progress, approve requests and continue existing sessions. Your computer must stay awake and online.

## 反馈与联系

[提交问题或建议](https://github.com/huan0111/kimi-code-mobile/issues) · 联系作者 [tanhuan@vip.163.com](mailto:tanhuan@vip.163.com)。
