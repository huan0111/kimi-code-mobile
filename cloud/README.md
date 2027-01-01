# 离线语音与腾讯短期授权

## Android 本地/模拟器复验

默认 `res/raw/cloud_speech_config.properties` 的 `authorization_endpoint` 保持为空。未配置时保留系统语音识别；配置授权地址后，录音和恢复可运行，授权失败会保留原音。

模拟器本地 mock：

1. 用真实的 16 kHz、单声道、signed 16-bit little-endian PCM 替换 `res/raw/cloud_speech_test.pcm`。开启 `test_audio` 后不会再打开麦克风。
2. 修改 `res/raw/cloud_speech_config.properties`：

```properties
authorization_endpoint=http://10.0.2.2:8080
test_mode=true
test_audio=true
test_realtime=false
```

3. 在开发机运行 `python3 cloud/local_mock.py`。模拟器通过 `10.0.2.2` 访问。`test_realtime=true` 可按真实时长供流。
4. 可选 `MOCK_MODE=success|network_once|network|auth|quota` 验证成功、首次网络失败后重试、持续等待网络、授权失败和额度失败。mock 不记录音频或识别正文。

生产授权地址必须为 HTTPS；只有上述本地测试地址允许 cleartext。`test_mode=false` 时音频只向 `asr.tencentcloudapi.com` 发送，云函数仅提供短期凭证。

## SCF 正式事件函数

`scf/index.py` 仅接受 HTTPS 函数 URL 的 `POST /authorize`：

- 请求体最多 2048 字节，JSON 只能包含 `installationId`，格式为 8–64 位字母、数字、下划线或连字符。
- 不接收音频或用户信息，不记录请求和返回值日志，响应含 `Cache-Control: no-store`。
- 使用官方 `tencentcloud-sdk-python-sts` 调用 `AssumeRole`，角色只来自固定 `KCM_TARGET`，会话 900 秒，不传额外 Policy，入参不能改变角色或权限。
- 配置 `TENCENTCLOUD_SECRETID`、`TENCENTCLOUD_SECRETKEY`、`TENCENTCLOUD_SESSIONTOKEN` 和 `KCM_TARGET`。目标角色仅允许 `asr:SentenceRecognition`，函数不返回自身身份或永久密钥。
- 无 Redis、测试模式、测试头、共享密码或长期密钥硬编码。后付费保持关闭，不申请购买资源。

运行角色仅允许 `sts:AssumeRole`。正式授权地址由部署方注入 Android `authorization_endpoint`。

## 费用与网络边界

费用告警不替代额度控制。腾讯拒绝、授权失败、网络中断或额度用尽均保留本机录音，用户可重试或改用手机系统语音识别。未获得同意的音频不会转交其他识别服务。系统 VPN 状态不做检测或绕过，仅在停止后调用一句话识别。
