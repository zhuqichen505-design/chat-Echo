# 当前版本说明

## Echo 2.9.11/246（2026-12-01）

- **悬浮窗输入框选区光标样式统一**：
  - 在完整保留既有悬浮窗输入框防错位坐标定位代码的前提下（`EchoNativeTextField.kt` 零改动），将悬浮窗输入框的选区拖拽手柄（`EchoEditorSelectionHandles.kt`）由旧版竖杆圆球样式统一为与全屏正常模式完全一致的 Compose 标准 `25dp` 水滴光标（含 `40dp` 触控热区、左柄尖端对齐右上 / 右柄尖端对齐左上，并同步遵循 `LocalTextSelectionColors` 主题选区配色与多语言 Bidi 方向）。
- **悬浮窗消息文本选区光标错位修复**：
  - 新增 `EchoSelectionContainer.kt` 并在 `ChatMessageComponents.kt` 中替换模型回复、用户消息及引用/工具详情共 3 处 `SelectionContainer`：仅在悬浮窗模式下为选区手柄子面板（`TYPE_APPLICATION_SUB_PANEL`）的 `WindowManager` 注入实时坐标漂移自校准代理（动态计算 `positionInWindow() - (positionInRoot() + hostViewLocationInWindow)` 并克隆 `LayoutParams` 抵消平台重复叠加的悬浮窗原点偏移），并在容器内部立即恢复原始 `LocalView`，确保弹窗、菜单、输入框与全屏正常模式零副作用。
  - 支持自由悬浮窗移动、软键盘弹出/收起与消息列表滚动期间实时校准，无双倍扣减或 `ClassCastException` 风险。
- **回归测试与关于页同步**：
  - 新增 `FloatingSelectionHandleTest`（6 项单元与 Robolectric 回归测试）并更新 `ApiChatExperienceUpgradesTest` 及「设置 → 关于 → 本次更新」。
- **数据库与备份兼容性**：Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更，支持直接无缝覆盖升级。

冻结验收 `20261201-210159-710`：脚本 / Gradle 退出 0，514.162 秒；101 套件 / 1,222 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 33 秒；`Echo-v2.9.11.apk` 46,015,715 字节，SHA-256 `511a87697a78d79f67eef4402b4ac377b58aadde17179b2a306062c08a91ee6b`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致（Android Debug **非正式生产签名**）；454 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过），`resources.arsc` 与 186 张位图与 2.9.10 一致，DEX 8,389,228 字节（+4,732 字节）、唯一字符串 35,345 条（+42 / -25），7 条新增可读中文人工逐条核验完毕，隐私扫描新增命中 0。

真机验证与边界：已通过 `adb install -r` 将本次 Release APK 覆盖安装至 Android 平板真机并完成自由悬浮窗与全屏模式实测（涵盖模型回复中段/首字、用户消息选字与拖拽扩选、移动悬浮窗实时跟手、输入框中段/首字标准 `25dp` 水滴光标样式统一与拖拽扩选、消息菜单/弹窗正常打开及全屏无回归，`logcat` 零崩溃）；其它厂商 ROM 的自由窗口实现仍建议实机关注。
