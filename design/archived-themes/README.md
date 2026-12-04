# 已归档备用主题（不参与 APK 编译与打包）

本目录位于 `design/` 下（不在 Gradle `app/src/main` 源码集与资源集内），仅用于将已下线的主题完整保留在仓库中备用，**不会被编译进 DEX，也不会被打包进 APK**。

## 归档清单

| 原 ID (`EchoAppearancePreset`) | 名称 | 归档原因 | 归档日期 |
|---|---|---|---|
| `screening` | 放映室 | 按用户需求下线并归档备用 | 2026-12-04 |
| `sonar` | 声呐 | 按用户需求下线并归档备用 | 2026-12-04 |
| `folio` | 拾页 | 与「毛边文库」同属暖纸典籍阅读语义高度重叠，按用户需求归档；同时重构「毛边文库」「漆匣」「晨刊」三套主题使色系、字体、几何与材质彻底区隔 | 2026-12-04 |

## 历史用户兼容性

`EchoAppearancePreset.sanitize(value)` 会将已保存在 SharedPreferences 中的旧值（`"screening"` / `"sonar"` / `"folio"`）自动安全回退至 `EchoAppearancePreset.EXISTING`（「经典」主题），不产生崩溃或异常状态。

## 恢复方式

如需恢复其中任意主题，可直接从同目录 [`archived_themes_reference.kt`](archived_themes_reference.kt) 拷贝对应的：
1. `EchoAppearancePreset` 常量与列表项
2. `EchoThemeStyle` 枚举值与映射
3. `Theme.kt` 浅色/深色 `ColorScheme`
4. `Type.kt` `echoTypographyFor` 排版配置
5. `EchoPaperTexture.kt` 材质纹理、页面底纹与边框工艺
6. `EchoThemeChrome.kt` 分隔线、版头字标与消息时间格式
7. `EchoSectionHeader.kt`、`MarkdownText.kt`、`MarkdownTableBlock.kt`、`SyntaxHighlighter.kt`、`ChatContextComponents.kt`、`ChatMessageComponents.kt`、`SettingsAppearanceTab.kt` 对应分支
