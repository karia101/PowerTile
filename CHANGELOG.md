# 更新记录

## v1.3.0

- 整理为独立仓库并补充构建脚本、README 和兼容性说明。
- 电源命令改为等待执行结果；失败时在界面上显示退出码与错误信息，不再静默退出。
- 增加“刷新状态”，显示 Shizuku 以 shell 还是 root 身份运行。
- 移除开发用的“测试 Shizuku 命令”按钮。
- 使用自适应应用图标；界面使用 dp 适配不同屏幕密度；移除重复的 ActionBar 标题。
- 保留 Android 14+ 的 `PendingIntent` 磁贴启动路径。

## v1.2

- Android 14+ 使用 `startActivityAndCollapse(PendingIntent)`。
- 修复启动时缺少 Shizuku AIDL 导致的崩溃。

## v1.1

- 补充 Shizuku AIDL 依赖。

## v1.0

- 首个可用版本：快捷设置磁贴打开重启/关机菜单。
