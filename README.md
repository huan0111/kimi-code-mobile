# <img src="res/mipmap-xxxhdpi/ic_launcher.png" width="48" height="48" alt=""> Kimi Code Mobile

**离开电脑，也能用手机接着指挥 Kimi Code。**

出门前，把任务交给电脑上的 Kimi Code。出门后，随时用手机查看执行进度、处理审批、继续对话，指挥 AI 完成下一步工作。

**[国内下载 APK](https://cnb.cool/huan0111/kimi-code-mobile/-/releases/download/v0.1.11-ka01.15/Kimi-Code-Mobile-0.1.11-ka01.15.apk)** · [GitHub 下载 APK](https://github.com/huan0111/kimi-code-mobile/releases/download/v0.1.11-ka01.15/Kimi-Code-Mobile-0.1.11-ka01.15.apk) · [版本说明](https://github.com/huan0111/kimi-code-mobile/releases/tag/v0.1.11-ka01.15)

非官方安卓版 · Android 9+ · `0.1.11-ka01.15`

从 .15 起，桌面图标换成了双手捧着手机的蓝色助手。旧版用户可以直接覆盖升级。

## 同时跑着几个任务，怎么来回切换？

我们参考了 **Codex 手机版** 的项目导航，把半屏弹窗改成全屏项目页。会话里保留 **Kimi Code** 原有的布局和操作习惯。

![项目列表的浅色和深色示例，当前会话为设计手机界面，运行中的会话为测试新版应用](docs/images/projects.png)

*项目列表示例 · 使用 .15 项目页脚本与虚构数据。*

- **按项目找会话。** 展开「移动端开发」，就能在同一个项目下找到设计界面和测试应用的两段对话。
- **看哪个任务还在跑。** 上图中，蓝字「设计手机界面」是当前会话。另一行的转圈表示「测试新版应用」还在执行。
- **返回原来的位置。** 从会话返回项目列表时，尽量保留展开的项目和滚动位置。再返回就是设备页，可以换电脑或进入设置。

## 熟悉的 Kimi Code 界面

项目列表的选中样式参考了 Kimi Code 桌面端的搜索面板。当前会话只用蓝字标识，按下时短暂显示灰底，松手后灰底消失。设备列表和项目页都采用简洁的细灰边框，按下设备时也会显示灰色。设备、项目和会话页的标题统一为常规字重，切换会话时不再短暂叠出两行标题。

进入会话，正文、任务进度、模型选择、权限和输入框仍由 Kimi 官方远控页提供。你可以在原来的对话里继续安排工作，不用把上下文复制到手机上。

## 回消息、断网、换电脑时会怎样？

- **切出去回消息。** 短暂离开后再回来，或回到设备列表再点同一台电脑，应用会尽量保留原页面，减少重复加载。
- **路上网络不稳。** 已打开的页面不会因切回前台就被强制刷新。首次打开因断网失败时，恢复联网后会自动重试，也可以点提示手动重试。
- **有几台电脑或多个账号。** 可以保存多台设备，各账号的登录状态独立。应用只保留最近一台设备的远控页，切换设备或账号时关闭旧页面。

任务仍在电脑上执行。请保持电脑在线并开启 Kimi Code 远程控制。手机端没有常驻保活服务，系统回收应用或登录过期后可能需要重新连接。

## 第一次连接

1. 在电脑上打开 Kimi Code，开启「远程控制」，找到配对二维码或链接。
2. 在安卓手机上下载并安装上方的 **APK**。发布页里的 Source code 压缩包无需下载。
3. 打开应用，在「远程设备」页点 **＋**，扫码或粘贴配对链接。保存后点设备名，按提示登录，选择项目和会话。

## 已安装的用户怎么升级

- **.10 至 .12 用户** 可在「远程设备 → 设置 → 版本」里检查更新，可以直接升到 .15。
- **.14 及以上版本** 可点「设置 → 检查更新」手动检查。开启自动检查后，解锁时在后台检查，每 24 小时最多一次。首页出现「有新版本」时，由你决定是否下载安装。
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
apksigner verify --print-certs Kimi-Code-Mobile-0.1.11-ka01.15.apk
sha256sum Kimi-Code-Mobile-0.1.11-ka01.15.apk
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

构建脚本接受两个可选环境变量。留空时不启用在线更新。本站发布的 `.15` 使用以下配置。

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

## 反馈与联系

[提交问题或建议](https://github.com/huan0111/kimi-code-mobile/issues) · 联系作者 [tanhuan@vip.163.com](mailto:tanhuan@vip.163.com)。
