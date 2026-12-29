# 电源磁贴 · PowerTile

一个很小的 Android 快捷设置磁贴：点一下打开**重启 / 关机**菜单。电源操作通过 [Shizuku](https://shizuku.rikka.app/) 以 shell 或 root 身份执行。

> 版本：v1.3.0　｜　包名：`com.yg.powertile`　｜　最低系统：Android 8.0（API 26）

## 能否在所有机型上使用？

**不能保证。** 它不是免依赖的系统功能，需要目标手机满足以下条件：

| 条件 | 是否可用 |
| --- | --- |
| Android 8.0 及以上 | 可以安装，代码包含 Android 14+ 的磁贴启动分支 |
| Android 8.0 以下 | 不能安装 |
| 已安装并启动 Shizuku，且给 PowerTile 授权 | 磁贴可打开菜单并尝试执行命令 |
| Shizuku 未运行 / 未授权 | 磁贴呈未激活状态，点击会进入授权引导页 |
| 厂商系统限制磁贴拉起界面或修改了 `svc power` | 可能点磁贴无反应，或命令执行失败 |
| iPhone、功能机、非 Android 设备 | 不适用 |

已在 **Redmi 23117RK66C / Android 16 / Shizuku shell** 上实际验证：应用安装、Shizuku 授权、磁贴绑定、点击磁贴打开电源菜单、shell 命令执行以及错误返回链路正常；并确认系统给 shell 授予了 `android.permission.REBOOT`。为避免自动验证中断设备，发布前没有实际按下“重启/关机”按钮。另有一台 Redmi 上用户反馈可以打开使用。**没有**做全品牌、全机型、全系统版本测试；Android 17 及后续版本也没有验证。

详细说明和排查方法见 [兼容性说明](docs/compatibility.md)。

## 安装与使用

1. 先安装并启动 [Shizuku](https://shizuku.rikka.app/download/)。
   - 免 root 时通常通过“无线调试”启动；手机重启后往往需要重新启动 Shizuku。
   - 已 root 的手机也可以用 root 方式启动 Shizuku。
2. 下载本仓库 [Releases](https://github.com/karia101/PowerTile/releases) 页面中的 APK（`PowerTile-1.3.0.apk`）并安装。
3. 打开“电源磁贴”，点“授权 Shizuku”，在系统弹窗中允许。
4. 下拉控制中心 → 编辑快捷开关 → 把“电源”拖到快捷开关区域。
5. 点“电源”磁贴 → 选择“重启”或“关机”。

如果点磁贴后没有弹出菜单，而 Shizuku 已经授权，请先检查系统的“后台弹出界面”权限（MIUI / HyperOS 常见），并确认该磁贴已放在快捷开关区域。更多情况见 [兼容性说明](docs/compatibility.md)。

## 兼容性要点

- **Shizuku 是必需项**。App 通过网络执行命令的能力来自 Shizuku，不申请 root 权限；Shizuku 以 shell 身份运行时，设备必须有对应的 `REBOOT` 权限并能执行 `svc power reboot/shutdown`。
- **Android 14+** 使用 `TileService.startActivityAndCollapse(PendingIntent)`；旧系统走旧的 `Intent` 分支。
- **系统重启后**，用 ADB 启动的 Shizuku 通常需要再次启动，磁贴才会恢复可用。
- **锁屏状态**下能否显示磁贴取决于系统设置；部分 ROM 会要求先解锁。
- **Android Go / 平板 / 定制 ROM** 可能没有可编辑的快捷设置磁贴，或会限制第三方磁贴。App 没有针对这些场景做专门适配。
- 本 App **没有**申请网络权限，也不收集、上传数据。

## 从源码构建

依赖已经放在 `libs/`，来源与校验值见 [libs/README.md](libs/README.md)。需要 JDK 17+、Android SDK Platform 34+ 和一套 aapt2 / d8 / zipalign / apksigner。

```bash
export ANDROID_HOME=/path/to/android-sdk
export AAPT2="$ANDROID_HOME/build-tools/35.0.0/aapt2"
export D8="$ANDROID_HOME/build-tools/35.0.0/d8"
export ZIPALIGN="$ANDROID_HOME/build-tools/35.0.0/zipalign"
export APKSIGNER="$ANDROID_HOME/build-tools/35.0.0/apksigner"

# 仅构建未签名 APK
./scripts/build.sh

# 签名发布包（签名文件不要提交到仓库）
KEYSTORE="$HOME/.keys/powertile.keystore" \
KEYSTORE_PASSWORD='***' KEY_ALIAS='powertile' KEY_PASSWORD='***' \
./scripts/build.sh
```

产物在 `build/PowerTile-1.3.0.apk`（未配置 `KEYSTORE` 时为 `PowerTile-1.3.0-unsigned.apk`）。项目当前没有使用 Gradle，构建脚本直接调用 Android SDK 命令行工具，便于在一台小内存主机上复现。

## 项目结构

```text
app/src/main/
  AndroidManifest.xml
  java/com/yg/powertile/
    MainActivity.java        授权与状态页
    PowerMenuActivity.java   重启 / 关机菜单
    PowerTileService.java    快捷设置磁贴
    ShellRunner.java         Shizuku 命令执行与错误回传
  res/                       图标、字符串与颜色
libs/                        Shizuku 13.1.5 依赖
scripts/build.sh             编译、打包与签名脚本
docs/compatibility.md        兼容性与故障排查
```

## 更新与签名

发布 APK 使用固定签名密钥，后续版本可覆盖安装。**仓库不包含签名私钥**；重新签名的 APK 签名不同，无法直接覆盖已安装版本。

## 许可

本项目代码采用 [MIT License](LICENSE)。第三方组件见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
