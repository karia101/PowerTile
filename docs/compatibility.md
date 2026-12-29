# 兼容性与故障排查

## 支持范围

| 项目 | 说明 |
| --- | --- |
| 最低 Android 版本 | 8.0（API 26） |
| 编译 SDK | API 35（仅编译用） |
| targetSdk | 28 |
| 已验证设备 | Redmi 23117RK66C，Android 16，Shizuku shell |
| Shizuku 版本 | 13.1.5（客户端已打包） |
| 网络权限 | 无 |

Android 14 开始，`TileService.startActivityAndCollapse(Intent)` 的旧路径不再适合新应用，本应用在 API 34+ 改用 `PendingIntent` 重载；Android 8–13 使用旧重载。两种路径都在代码里，但目前只在 Android 16 上做了真机打开验证。

## 为什么不能“所有机型都能用”

1. **Shizuku 依赖**：没有正在运行且已授权的 Shizuku，应用只有授权引导页，无法执行电源命令。
2. **ADB 权限差异**：Shizuku 以 ADB shell 身份运行时受 Android 权限控制。不同系统可能移除或限制 shell 的 `android.permission.REBOOT`，或改掉 `svc power` 的实现。
3. **磁贴拉起界面限制**：部分系统会阻止后台启动 Activity，导致点磁贴后没有界面。Android 14+ 使用系统提供的 `PendingIntent` 路径可以缓解，但不能消除厂商拦截。
4. **快捷开关区域差异**：Android Go、部分平板和定制 ROM 可能没有可添加第三方磁贴的入口。
5. **多用户 / 工作资料**：应用没有处理跨用户启动。如果磁贴所在用户与授权用户不同，可能表现为无反应或重新要求授权。
6. **锁屏**：锁屏是否显示快捷磁贴由系统策略决定；部分系统要求先解锁。

## 常见故障

### 磁贴显示为灰色或未激活

Shizuku 没有运行，或 PowerTile 没有获得 Shizuku 授权。打开应用查看状态，重新授权；如果 Shizuku 已经停止，先启动 Shizuku。

### 点磁贴进入“电源磁贴”引导页，而不是重启/关机菜单

这通常表示 `ShellRunner.isReady()` 返回了 false。检查 Shizuku 是否在运行，以及在 Shizuku 的“已授权应用”里是否能看到 PowerTile。

### 点磁贴完全没反应

- 确认磁贴已放到快捷开关区域，而不是只在编辑列表里。
- 在 MIUI / HyperOS 中，为“电源磁贴”允许“后台弹出界面”；不同版本路径可能是“权限管理 → 后台弹出界面”。
- 检查是否启用了“省电模式”或后台限制；将应用设为“无限制”后重试。
- 锁屏下先解锁再试。
- 查看日志：`adb logcat -s PowerTile`，正常会看到 `menu opened, shizukuReady=true`；异常会记录 `cannot open power menu`。

### 选了重启或关机，但没有任何变化

菜单会显示命令退出码和错误信息。常见原因是系统没有给 shell 身份授予 `REBOOT`，或 ROM 修改了 `svc power` 参数。可以先在 ADB shell 中检查：

```bash
dumpsys package com.android.shell | grep -A1 'android.permission.REBOOT'
svc power  # 仅查看用法，不会重启
```

如果 `REBOOT` 没有授权，或 ROM 不支持相应 `svc power` 子命令，需要换用该 ROM 支持的方式，或由 root 权限的 Shizuku 执行。

### 手机重启后磁贴失效

用 ADB 启动的 Shizuku 通常不会自动开机启动。重新通过无线调试启动 Shizuku 后，磁贴会恢复；应用不需要重新安装。

### 安装失败

发布 APK 使用了固定签名。如果你之前安装的是自己重新签名的版本，先卸载旧版再装；卸载会移除磁贴，需要重新添加到控制中心。

## 隐私

应用清单没有 `INTERNET` 权限，不包含统计或崩溃上报 SDK。Shizuku 通信只在本机通过 Binder / ContentProvider 完成。应用不读取联系人、存储或位置数据。
