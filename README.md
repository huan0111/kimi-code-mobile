# <img src="res/mipmap-xxxhdpi/ic_launcher.png" width="48" height="48" alt=""> Kimi Code Mobile

**离开电脑，也能用手机接着指挥 Kimi Code。**

Kimi Code Mobile 是一款非官方的 Kimi Code 安卓客户端，免费开源。它通过 Kimi Code Desktop 的远程控制功能连接电脑。在手机上展开项目，就能看到哪些会话还在运行。点进原会话，查看进度、处理审批或继续发指令。任务仍在电脑上执行。

**[国内下载 APK](https://cnb.cool/huan0111/kimi-code-mobile/-/releases/download/1.10/Kimi-Code-Mobile-1.10.apk)** · [GitHub 下载 APK](https://github.com/huan0111/kimi-code-mobile/releases/download/1.10/Kimi-Code-Mobile-1.10.apk) · [产品主页与使用指南](https://huan0111.github.io/kimi-code-mobile/) · [版本说明](https://github.com/huan0111/kimi-code-mobile/releases/tag/1.10)

非官方安卓版 · Android 9+ · **[1.10 正式版](https://github.com/huan0111/kimi-code-mobile/releases/latest)**

**1.10 支持先录音，联网后再转文字。** 选择腾讯云转写后，在已打开的会话里点麦克风就能说话。中途停顿不用抢着说完。点黑色方块留作草稿，点蓝色箭头转写并发送，点 × 取消。断网时录音暂存在手机上，保持会话打开，联网后会继续转写。

**会话里的文件可以保存到手机了。** 点 PDF、Word、Excel、PPT 或 ZIP 文件选择保存位置，图片和文本也可从预览页保存。从文件页滑动返回会回到原会话。发送前点图片缩略图可以放大查看，只有点右上角的 × 才会移除图片。

已适配 Kimi Code 官方新版远程控制界面，使用 Kimi Code Desktop 1.8.1 和 1.9.0 的移动界面组件验证。

认准双手捧着手机的蓝色助手图标。已有用户可在「设置 → 检查更新」中直接升级，无需卸载。

## 在全屏项目页切换会话

项目页参考了 Codex 手机版的导航。顶部显示当前连接的电脑名称，在线时亮起绿点。点右上角的放大镜搜索会话，点叉号退出搜索，回到刚才的列表位置。项目页和会话页的更多菜单都从右上角的竖三点打开。在会话里按一次返回键回到项目，再返回就能换电脑。

![项目列表的浅色和深色示例，检查更新是当前会话，设计手机界面正在运行](docs/images/projects.png)

*新版项目页示例，使用虚构数据。* [单独查看浅色图](assets/projects-light.png) · [单独查看深色图](assets/projects-dark.png)

- **看任务状态。** 蓝字标出当前会话「检查更新」。转圈表示「设计手机界面」仍在运行，蓝点表示未读，「待审批」提示你需要处理权限请求。
- **接着上次的对话。** 列表底部的「最近」最多显示三条已加载的会话。返回列表时，应用会尽量保留展开状态和滚动位置。
- **在项目里开新会话。** 点项目名右侧的气泡加号。输入区默认一行，长文字自动展开。麦克风和发送键在文字右侧，附件、权限和模型选择留在下排。
- **添加电脑上的文件夹。** 在右上角「⋮」里选「新建项目」，选择电脑目录或新建文件夹，再确认添加。只信任你了解来源的项目。

## 在手机上继续工作

项目名、会话名和「最近」列表的字体与行距已统一。折叠项目后能在一屏看到更多内容，切换会话时文字保持对齐。

电脑端未提供设备名时，项目页会隐藏设备信息。旧版远控页的入口和布局可能不同。若项目列表空白或加载失败，请先更新手机的 Android System WebView 和 Chrome，再重新连接。

## 切换应用、网络和设备

- **重新打开应用。** 配对后优先连接上次使用的电脑，尽量回到原会话或项目列表。电脑离线时，可以重试或切换设备。升级后如果保存了多台电脑，首次可能需要手动选一次。
- **切出去回消息。** 短暂离开后再回来，或回到设备列表再点同一台电脑，应用会尽量保留原页面，减少重复加载。
- **路上网络不稳。** 已打开的页面不会因切回前台就被强制刷新。首次打开因断网失败时，恢复联网后会自动重试，也可以点提示手动重试。
- **有几台电脑或多个账号。** 可以保存多台设备，各账号的登录状态独立。应用只保留最近打开的一台设备的页面，切换设备或账号时会关闭上一页。

请保持电脑唤醒、联网并运行 Kimi Code Desktop。系统回收手机应用或登录过期后，可能需要重新连接。

## 连接电脑上的 Kimi Code

1. 确认账号有远程控制权限。在电脑的 Kimi Code Desktop 中打开[「设置 → 远程控制」](https://www.kimi.com/code/docs/kimi-code-desktop/remote-control.html)，开启后找到配对二维码或链接。
2. 在安卓手机上下载并安装上方的 **APK**。发布页里的 Source code 压缩包无需下载。
3. 打开应用，在「远程设备」页点 **＋**，扫码或粘贴配对链接。保存后点设备名，用与电脑端相同的 Kimi 账号登录，选择项目和会话。请勿分享配对二维码或链接。

## 升级应用

- **手动更新** 在「远程设备 → 设置 → 检查更新」中查看新版。较早版本的入口叫「版本」。
- **自动检查** 开启自动检查后，打开应用时在后台检查，每 24 小时最多一次。首页出现「有新版本」时，由你决定是否下载安装。
- **本地升级** 可下载本项目签名相同、版本更高的 APK，在「设置 → 选择本地升级包」中打开。无需卸载旧版。

## 隐私与安装校验

请保管好配对链接和二维码。截屏保护可在设置中调整。反馈问题前请遮挡设备名、项目路径、账号和对话内容。

- 登录、Cookie、配对和对话由 WebView 与 `https://code-rc.kimi.com/` 等官方 Kimi 域名交互。使用官方服务时，相应数据仍受官方服务规则约束。
- 配对链接使用 Android Keystore 的 AES-GCM 密钥加密后保存在本机。各账号使用独立进程和 WebView 数据目录隔离登录状态。
- 新安装默认关闭应用锁，可在设置中开启。升级保留原来已生效的应用锁。用于恢复会话的标识在本机加密保存。
- “登录状态”面板只有在本人通过系统锁屏验证后才读取并显示 Cookie，默认掩码，面板强制截屏保护。
- 系统通知使用固定状态文案，不携带页面标题或对话正文。通知与截屏保护默认值偏向隐藏内容。
- 应用只向本项目的 CNB 和 GitHub 更新源检查版本。请求不包含账号、Cookie、配对链接、项目名或对话内容。下载地址和重定向受域名及仓库路径限制。
- 不加入分析 SDK、广告、遥测或远程日志。语音授权与转写的数据流见下文。
- `allowBackup=false`，WebView 禁用明文流量、文件访问、第三方 Cookie 和远程调试，SSL 错误不会被绕过。

### 权限用途

| 权限 | 用途 |
| --- | --- |
| 网络 | 连接 Kimi 官方远程控制服务及本项目更新源 |
| 查看网络状态 | 网络恢复后重试首次连接 |
| 安装未知应用 | 用户主动选择或确认 APK 后交给系统升级 |
| 生物识别 | 应用锁与查看登录状态前本人验证 |
| 麦克风 | 按你的选择使用腾讯云转写或手机系统识别 |
| 相机 | 扫描配对二维码，不需要时无需授权 |
| 通知、振动 | 远控状态提醒 |

语音输入可选。在「远程设备 → 设置 → 语音输入」可选腾讯云、手机系统或关闭。不使用语音也能正常打字。

选择腾讯云并同意后，手机用随机生成的安装标识向本项目的授权服务申请临时凭证，再将录音直接发给腾讯云转写。授权服务不接收录音、聊天内容或 Kimi 登录信息。转写额度由用户共享，额度用尽时可稍后重试，或改用手机系统进行下一次语音输入。系统识别也可能联网。

待转写录音暂存在应用私有目录，可手动删除。应用清理临时文件时会移除超过 24 小时的录音。请及时处理未完成的录音。

不申请通讯录、位置或短信权限。

### 安装包校验

两个下载入口提供同一份 APK。应用优先从 CNB 检查更新，失败后尝试 GitHub。交给 Android 安装前会校验文件完整性、包名、签名和版本。包名为 `com.ka01.remote`。首次安装时，Android 可能要求你允许当前应用安装 APK。

也可以使用 Android SDK Build Tools 核对 APK。

```bash
apksigner verify --print-certs Kimi-Code-Mobile-1.10.apk
sha256sum Kimi-Code-Mobile-1.10.apk
```

macOS 可使用 `shasum -a 256` 替代 `sha256sum`。

发布前可在仓库根目录运行 `python3 tools/check-release.py --git dist/Kimi-Code-Mobile-1.10.apk`，离线核对构建版本、下载链接、安装包大小和首页提交说明。

## 自行构建

无需 Gradle、AndroidX、GMS 或原生库。构建脚本直接使用 `aapt2 → javac → d8 → zipalign → apksigner`。

请先准备以下工具。

- JDK 21 或更高版本。
- Android SDK Platform 36、Build Tools 36.0.0 或更高版本。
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

自行构建时，`res/raw/cloud_speech_config.properties` 的 `authorization_endpoint` 默认为空，使用手机系统识别。正式 APK 在打包时写入 HTTPS 授权服务地址。自建服务请参考[语音授权说明](cloud/README.md)，请勿将云账号密钥写入 APK。

构建脚本接受两个可选环境变量。留空时不启用在线更新。1.10 正式版使用以下配置。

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

图标和示例图见[素材说明](artwork/README.md)，详细归属见 `NOTICE`。构建脚本会将 MIT、NOTICE 和 Apache-2.0 文本放入 APK 的 `assets/licenses/`。示例图片使用虚构数据。

## Kimi Code Mobile for Android

**Kimi Code Mobile** is an unofficial Android client for Kimi Code Desktop. [Download the latest APK](https://github.com/huan0111/kimi-code-mobile/releases/latest) for Android 9 or later. Enable Remote Control on your computer, scan the pairing QR code in the app and sign in with the same Kimi account. You can switch projects, check progress, approve requests and continue existing sessions. Your computer must stay awake and online.

## 反馈与联系

[提交问题或建议](https://github.com/huan0111/kimi-code-mobile/issues) · 联系作者 [tanhuan@vip.163.com](mailto:tanhuan@vip.163.com)。
