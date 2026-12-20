# 图标和项目页示意图

| 用途 | 素材 |
| --- | --- |
| 桌面图标、启动页、大通知图 | [彩色原图](phone.svg) · [透明底 PNG](../assets/logo.png) |
| Android 状态栏通知 | [单色图形](notification.svg) · [白底预览](notification-preview.png) |
| 项目页介绍 | [浅色](../assets/projects-light.png) · [深色](../assets/projects-dark.png) · [并排对照](../docs/images/projects.png) |

本项目为手机端单独绘制了手持竖屏手机的助手，替换上游的平板图标。状态栏图标采用透明底，由 Android 着色。白底预览只用于查看轮廓。

项目页示意图使用虚构的设备、路径和会话名称。蓝字代表当前会话，圆圈标出正在执行的任务。分享时请注明「界面示意」，演示点击、审批等实际操作时请使用脱敏的实录。

## 重新生成图标

常规构建直接使用现有 PNG。更新图标时，在仓库根目录运行以下命令。需要 Node.js、Playwright 的 Chromium 和 Python Pillow。

```sh
node tools/render-phone-svg.cjs
python3 tools/make-icons.py
python3 tools/make-notification-icon.py
```

最后一步会重新生成单色 SVG、预览图和各显示密度的状态栏图标。修改单色造型时，请同步修改生成脚本。
