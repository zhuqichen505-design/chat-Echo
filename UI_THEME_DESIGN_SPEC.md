# Echo UI 与主题设计流程及规范

> **最后同步日期**：2026-12-11
> **同步基线**：Echo v2.9.20/255（多对话 3 标签页与重绘标签/替换图标、顶栏右侧三键 44dp 等距无底色高亮、标签栏与工具栏一体/隐藏独立显示、创建分支新标签页打开及软键盘收缩光标可见性修复）
> **权威状态**：本文档是 Echo 项目 UI 与主题设计的单一事实规范；源码实现与本文档发生冲突时，以仓库实际代码和用户最新指令为准，并**必须立即回写更新本文档**。

---

## 0. 自动维护与同步触发机制（Mandatory Auto-Update）

为确保规范始终准确且随产品演进自动保持同步，任何开发或维护任务只要涉及以下任一变更，**必须在同一任务内同步更新本文档对应章节并在文末「修订记录」追加条目**：

1. **设计令牌变更**：修改 `EchoDesignTokens.kt`（间距、圆角、玻璃透明度、模糊半径、阴影、图标、触控目标、组件高度、排版扩展）或 `EchoMotion.kt`（时长、周期、缓动、弹簧、合帧预算）。
2. **色彩与无障碍规范变更**：修改 `Color.kt`、`Theme.kt`、`EchoSemanticColors.kt`、`ReadableColors.kt` 或 `UiPolishRegressionTest.allPresetThemeTextPairsMeetReadableContrastInBothModes`。
3. **主题预设与材质工艺变更**：在 `PersonalizationManager.kt`（`EchoAppearancePreset`）、`EchoThemeStyle.kt`、`EchoPaperTexture.kt`、`EchoThemeChrome.kt`、`Type.kt` 中新增、调整或下线主题预设、材质、纹样、边饰、版头、分隔线、标题或元数据样式。
4. **共享容器与自适应布局变更**：修改 `EchoHaze.kt`、`EchoGlassCard.kt`、`EchoControls.kt`、`EchoSwitch.kt`、`EchoSectionHeader.kt`、`EchoBadge.kt`、`EchoAdaptiveLayout.kt`、`SmoothReorderState.kt` 或 `ChatInputComponents.kt` 中的输入拖动手柄联动策略。
5. **创作阅读页与正文字体变更**：修改 `EchoStoryReadingStyle`、`EchoStoryFont`、`StoryReadingComponents.kt`、`MarkdownText.kt` 段落策略或 `SettingsAppearanceTab.kt` 预览与选项。
6. **用户提出新的设计偏好或视觉红线**：当用户在对话中明确调整视觉风格、排版规则或组件形态准则时，将新规则持久化写入本文档对应章节。

---

## 1. 设计令牌体系（Single Source of Truth）

所有页面与组件必须消费令牌，**严禁在业务页面中硬编码裸 `dp` 间距、裸 `sp` 字号、裸 `tween(NNN)` 时长或硬编码颜色**。

### 1.1 空间与尺寸令牌（`ui/theme/EchoDesignTokens.kt` -> `EchoTokens`）

| 令牌域 | 令牌名 | 数值 / 规则 | 用途与约束 |
|---|---|---|---|
| **Spacing** | `xxs / xs / sm / md / lg / xl / xxl` | `2 / 4 / 8 / 12 / 16 / 20 / 28 dp` | 基础阶梯 |
| **Spacing 语义别名** | `pageGutter` | `16.dp` | 页面水平统一边距（替代已废弃 `screenHorizontal`） |
| | `cardPadding` / `cardPaddingCompact` | `16.dp` / `12.dp` | 标准卡片 / 弹窗内紧凑卡片内边距 |
| | `cardGap` / `sectionGap` | `12.dp` / `20.dp` | 卡片间距 / 分区组间距 |
| | `inlineGap` / `inlineGapTight` | `8.dp` / `4.dp` | 行内元素间距 / 紧凑行内间距 |
| **Radius** | `xs / sm / md / lg / xl / pill` | `6 / 8 / 12 / 18 / 24 / 999 dp` | 基础圆角阶梯及对应 `shapeXs..shapePill` |
| **内容固定形状** | `shapeInput` / `shapeEditor` / `shapeCodeBlock` | `22.dp` / `14.dp` / `10.dp` | **内容类容器豁免主题控件圆角覆盖**（`EchoGlassInputShape` 在 `flatSurfaces` 下仍随 `panelCornerRadius`，而内置编辑器与代码块保持固定形状） |
| **Glass** | `cardAlphaLight / Dark` | `0.28f / 0.38f` | 经典玻璃卡背景透明度 |
| | `panelAlphaLight / Dark` | `0.88f / 0.85f` | 面板透明底色 |
| | `strongAlphaLight / Dark` | `0.94f / 0.92f` | 强面板底色 |
| | `softAlphaLight / Dark` | `0.72f / 0.68f` | 弱面板底色 |
| | `dialogAlphaLight / Dark` | `0.85f / 0.90f` | 弹窗面板透明度 |
| | `controlAlphaLight / Dark` | `0.80f / 0.76f` | 控件底色透明度 |
| | `inputAlphaLight / Dark` | `0.93f / 0.90f` | 输入框与悬浮工具栏透明度 |
| | `borderWidth / activeBorderWidth` | `1.dp` / `1.3.dp` | 默认描边宽 / 激活描边宽 |
| | `blurRadiusStandard / Heavy / Subtle` | `20.dp / 30.dp / 12.dp` | Haze 实时高斯模糊半径 |
| **Elevation** | `card(isDark)` / `overlay(isDark)` / `raised(isDark)` | `2.dp / 4.dp / 6.dp`（中性黑，深色降低 alpha 至 `0.10f..0.14f`） | L1 静止卡片 / L2 浮层 / L3 拖拽按压态；深色靠提升 Surface 明度区分层级而非加深黑影 |
| **IconSize** | `action / inline / badge / header` | `24 / 18 / 14 / 22 dp` | 列表操作 / 行内辅助 / 徽章内 / 卡片标题图标 |
| **TouchTarget** | `minimum` / `compact` | `48.dp` / `36.dp` | 标准触控热区 48dp；`compact` 仅限高密度工具条且须配 ≥ 6dp 间距补偿 |
| **Component** | `settingRowMinHeight` / `WithSubtitle` | `56.dp` / `64.dp` | 设置行最小高度 |
| | `menuItemMinHeight` | `72.dp` | 菜单条目最小高度 |
| | `settingIconBackdrop` / `avatarSize` / `colorSwatchSize` | `42.dp` / `72.dp` / `40.dp` | 固定组件尺寸 |
| | `switchTrackWidth × switchTrackHeight` | `44.dp × 26.dp` | `EchoSwitch(Compact)` 轨道尺寸（外层仍保 `48.dp` 触控目标） |
| **Type 扩展** | `chatBody` / `badgeLabel` / `cardTitle` | `16sp(26sp LH)` / `12sp(16sp LH)` / `16sp(24sp LH)` | 长文气泡 / 徽章 / 卡片标题扩展排版 |

### 1.2 动效与流畅度红线（`ui/theme/EchoMotion.kt` -> `EchoMotion`）

- **时长阶梯 (`Duration`)**：`instant = 80ms`、`fast = 150ms`、`standard = 250ms`、`emphasized = 350ms`、`slow = 500ms`。页面内**禁止手写 `tween(NNN)` 裸值**，统一走 `EchoMotion.tweenSpec(...)`。
- **循环周期 (`Cycle`)**：`pulse = 1600ms`、`reconnectArc = 1200ms`、`thinkingDots = 1500ms`、`shimmer = 1500ms`。
- **弹簧 (`Spring`)**：`gentle()`（阻尼比 `0.8f`，刚度 `380f`）用于尺寸过渡；`snappy()`（阻尼比 `0.75f`，刚度 `600f`）用于按压回弹。
- **打字机合帧 (`Typewriter`)**：`frameBudgetMs = 33L`（≈30fps 合帧消费流式 token）、`cursorBlinkMs = 530ms`、`cursorFadeMs = 300ms`。
- **性能铁律**：循环动画**只允许驱动绘制层（`Canvas` / `graphicsLayer`）**，严禁驱动布局测量或整屏重组。
- **无障碍降级**：所有装饰性/过渡动效必须响应 `rememberReducedMotion()`（当系统 `ANIMATOR_DURATION_SCALE == 0f` 时归零或使用 `snap()`，仅保留状态切换结果）。

---

## 2. 色彩系统与无障碍对比度红线

### 2.1 双模式色板结构（`Color.kt` & `Theme.kt`）
- 浅色与深色必须分别独立调校，严禁将深色色板直接反转或机械调暗充当浅色，也不允许浅色直接套用暗灰背景冒充深色。
- `echoColorScheme(appearancePreset, darkTheme)` 负责补全 5 阶容器明度梯度（`surfaceContainerLowest` → `surfaceContainerLow` → `surfaceContainer` → `surfaceContainerHigh` → `surfaceContainerHighest`）以及 `surfaceBright` / `surfaceDim` / `inverseSurface` / `inverseOnSurface` / `inversePrimary`。
- 深色模式中 `background` 与 `surface` 必须保持清晰明度阶差，使卡片不用重阴影即可辨识层级。
- 透明 `Scaffold` 或自绘容器必须显式继承或提供 `onBackground` / `onSurface`，防止深色模式下出现默认黑字。

### 2.2 WCAG AA ≥ 4.5:1 硬性门禁
全仓任意主题预设的浅色与深色模式，必须通过 `UiPolishRegressionTest.allPresetThemeTextPairsMeetReadableContrastInBothModes` 验证。以下 **13 组角色色对**对比度必须均 **≥ 4.5:1**：
1. `onBackground` / `background`（页面正文）
2. `onSurface` / `surface`（卡片正文）
3. `onSurfaceVariant` / `surfaceVariant`（次级文本）
4. `onPrimary` / `primary`（主操作按钮）
5. `onSecondary` / `secondary`（次操作）
6. `onTertiary` / `tertiary`（第三强调）
7. `onError` / `error`（错误操作）
8. `onPrimaryContainer` / `primaryContainer`（选中态容器）
9. `onSecondaryContainer` / `secondaryContainer`（次级容器）
10. `onTertiaryContainer` / `tertiaryContainer`（第三容器）
11. `onErrorContainer` / `errorContainer`（错误容器）
12. `onSurface` / `surfaceContainer`（菜单与控件表面）
13. `inverseOnSurface` / `inverseSurface`（反色提示条/Snackbar）

### 2.3 语义色与壁纸可读性（`EchoSemanticColors.kt` & `ReadableColors.kt`）
- **语义四元组 (`SemanticColorGroup`)**：`error`、`warning`、`success`、`info` 均包含 `main / container / onContainer / border` 四角色。
- **单色主题收敛 (`isMonochrome == true`)**：如「墨白」主题，在 `rememberEchoSemanticColors()` 中将 `warning / success / info` 收敛为中性表面色，**仅保留 `error` 红色**以提示需要处理的操作。
- **自定义壁纸适配**：叠加用户壁纸时，顶部工具栏、消息气泡与文本层必须经 `readableTextColorFor(...)` 与 `rememberReadableBackdropColors(bitmap)` 对背景图采样后计算高对比前景文字色。
- **内置纯色背景（`BackgroundImageManager.PRESET_SOLID_COLORS`）**：共 14 项（6 浅色粉彩 + 6 深色饱和暗调 + 纯白/纯黑），浅深模式下锁定所选原色不反转；6 款浅色保持可见粉彩色相（饱和度约 13%–21%，不再惨白近似纯白）且相对深色正文维持 ≥ 10:1 对比度；6 款深色彩色保持清晰可辨色相（相对亮度 `0.063–0.079`，不再发黑近似纯黑）且相对白字维持 ≥ 7:1 对比度。

---

## 3. 多维主题架构与 12 套主题矩阵

Echo 主题绝非单一换色，而是由 **12 个正交设计维度**共同塑造完整视觉体验（已归档备用的「放映室 `screening`」「声呐 `sonar`」「拾页 `folio`」完整源码定义保存于仓库 `design/archived-themes/`，不参与 `app/src/main` 编译与 APK 打包；读取旧存档 ID 时由 `EchoAppearancePreset.sanitize()` 安全回退至 `existing`）：

1. **双模式 ColorScheme**（`Theme.kt`）
2. **形态几何与轮廓策略**（`EchoThemeStyle.kt`：`panelCornerRadius`、`controlCornerRadius`、`dialogCornerRadius`、`flatSurfaces`、`cutCorners`、`hardShadow`、`strongOutline`、`accentUserBubble`）
3. **纸质/材质纹理 (`EchoPaperMaterial`)**：`None`, `Deckle`, `Cotton`, `Celadon`, `Lacquer`, `Newsprint`, `SkyMist`, `IndexStock`, `NauticalVellum`（`EchoPaperTexture.kt` 固定随机种子生成 Tileable `ShaderBrush`，`paperBrushCache` 容量 24）
4. **页面级底纹 (`EchoSurfacePattern`)**：12 套互异——`None`, `SkyCurrents`, `CeladonCrackle`, `BlueprintDraft`, `LacquerFrame`, `IndexCatalogue`, `NewsRegister`, `NauticalChart`, `SwissGrid`, `LetterColumns`, `BauhausGeometry`, `DeckleEdge`
5. **容器边框工艺 (`EchoFrameOrnament`)**：12 套互异——`None`, `SkyHorizon`, `CeramicRim`, `BlueprintBrackets`, `LacquerDoubleFrame`, `IndexTab`, `CropMarks`, `VoyageCompass`, `SwissRule`, `DeckleSpine`, `LetterSlip`, `BauhausBlock`
6. **首页与分区版头 (`EchoHeaderStyle`)**：12 套互异——`Default`, `AiryHorizon`, `NauticalLog`, `CatalogueBar`, `SwissEditorial`, `BookPlate`, `VerseSlip`, `BauhausBar`, `CeladonSeal`, `BlueprintSpec`, `LacquerPlaque`, `NewspaperMasthead`（含 `EchoSectionHeader` 12 套独立前导微标）
7. **结构分隔线 (`EchoDividerStyle`)**：12 套互异——`Default`, `DoubleRule`, `DashedTick`, `HeavyEditorial`, `LiteraryOrnament`, `CatalogRule`, `HorizonFade`, `VersePause`, `CeramicWave`, `GiltDoubleRule`, `NauticalRhumb`, `BauhausTriad`
8. **Markdown 标题饰样与引用块 (`EchoMarkdownHeadingStyle`)**：12 套互异——`Default`, `EditorialRule`, `TechnicalPrefix`, `LiteraryChapter`, `GeometricBlock`, `AiryHorizon`, `NauticalHeading`, `CatalogHeading`, `VerseHeading`, `CeladonSeal`, `LacquerPlaque`, `SwissHeading`（引用块自适应全高且按主题分流）
9. **消息元数据与计时格式 (`EchoMessageMetaStyle`)**：12 套互异——`Default`, `CatalogueStamp`, `Logbook`, `SwissStamp`, `Colophon`, `VerseNote`, `GeometricTag`, `SealMark`, `PlaqueStamp`, `PressDateline`, `AiryNote`, `DraftStamp`
10. **代码块语法高亮与表格版式 (`EchoCodeSyntaxStyle`)**：12 套主题协调语法调色板（浅/深双模式核心语义色对比度均 ≥ 4.5:1，墨白严格纯黑白灰 R==G==B）+ 主题语言标头 + 书本表/网格表/反色表头分流
11. **界面排版韵律 (`Type.kt` -> `echoTypographyFor`)**：结合内置 `PaperFontFamily`（思源宋体：毛边文库全文、晨刊粗体刊头、索引标题）、`ClassicalSlenderFontFamily`（站酷小薇体：棉纸诗笺/青瓷/漆匣标题）、`CrispSansFontFamily`（霞鹜新晰黑：晴空/墨白/构型标题与晴空/晨刊正文）、系统无衬线（漆匣正文）与等宽标签塑造字体差异
12. **段落缩进、对话气泡与实时微缩预览 (`MarkdownText.kt`、`ChatMessageComponents.kt`、`SettingsAppearanceTab.kt`)**：毛边文库保留 2.0em 典籍首行缩进与两端对齐，漆匣与晨刊取消首行缩进采用左对齐以强化三者区隔 + 用户气泡专属方向圆角与边饰 + 设置页实时响应浅深模式的微缩材质预览卡（`ThemePresetMiniPreview`）

### 3.1 主题差异化与装饰层级红线
- **全维唯一约束**：全部 **12 套活跃主题**在 `surfacePattern`、`frameOrnament`、`headerStyle`、`dividerStyle`、`markdownHeadingStyle`、`messageMetaStyle` 与 `codeSyntaxStyle` 七个维度上**必须各自互异**，由 `UiPolishRegressionTest.allTwelvePresetsHaveUniqueStructuralChromeAndReadableSyntaxPalettes` 自动守护。
- **反干扰与边饰层级约束**：所有 `echoPaperTexture`、`echoThemeFrameOrnament` 与 `echoThemeHardShadow` 均运行在 `drawBehind` / `drawWithContent` 绘制层，**严禁拦截触控点击或文本划选**；边框工艺细节须严格收敛在容器外缘 `1.5–4.5dp` 范围内，绝不侵占标题或按钮区域。`echoThemeFrameOrnament` 遵循统一的容器层级规则：**仅主内容卡片（`EchoGlassCard` / 内容类 `echoHazePanel` / `HomeStorySpotlight`）、主弹窗（`EchoGlassDialog`）与用户消息气泡启用主题边饰**；输入框、顶部导航栏、双对话切换条、下拉选择器与弹出菜单、主操作按钮、搜索框、临时提示/报错横幅及紧凑指标小卡必须关闭边饰（`showOrnament = false`），保持功能控件纯净利落。

### 3.2 现行 12 套活跃主题预设对照表

| ID (`EchoAppearancePreset`) | 名称 | 圆角 (面板/控件/弹窗 dp) | 材质 (`PaperMaterial`) | 底纹 (`SurfacePattern`) | 框饰 (`FrameOrnament`) | 版头 (`HeaderStyle`) | 特殊标志 |
|---|---|---|---|---|---|---|---|
| `existing` | 经典 | 18 / 12(pill) / 24 | `None` | `None` | `None` | `Default` | 液态玻璃实时模糊 + 顶底双缘折射 + 透镜字标 |
| `clear_sky` | 晴空 | 24 / 16 / 28 | `SkyMist` | `SkyCurrents` | `SkyHorizon` | `AiryHorizon` | 双层气流与晨光晕弧 + 霞鹜晰黑 + 露点计时 `AiryNote` |
| `night_voyage` | 夜航 | 12 / 8 / 16 | `NauticalVellum` | `NauticalChart` | `VoyageCompass` | `NauticalLog` | 大圆航向弧 + 黄铜四芒星 + 航程分隔 `NauticalRhumb` |
| `index` | 索引 | 6 / 4 / 8 | `IndexStock` | `IndexCatalogue` | `IndexTab` | `CatalogueBar` | `strongOutline` + 朱红双栏 + 中央归档圆孔 + 挂签 |
| `mono` | 墨白 | 4 / 3 / 6 | `None` | `SwissGrid` | `SwissRule` | `SwissEditorial` | `isMonochrome` + 纯黑白代码高亮 + 反色表头 + 对称精密上下建筑内细线 |
| `deckle` | 毛边文库 | 6 / 6 / 12 | `Deckle` | `DeckleEdge` | `DeckleSpine` | `BookPlate` | 暖旧羊皮书页 + 鞍褐/苔绿 + 全书宋 + 2em 典籍缩进 + 贴边双折痕与微针脚 |
| `cotton` | 棉纸诗笺 | 8 / 8 / 14 | `Cotton` | `LetterColumns` | `LetterSlip` | `VerseSlip` | 乌丝栏折角回钩 + 小薇诗题 + 贴边对称折饰 + 三点诗节 |
| `bauhaus` | 构型 | 3 / 3 / 4 | `None` | `BauhausGeometry` | `BauhausBlock` | `BauhausBar` | `hardShadow` + `strongOutline` + 顶缘三原色精密比例条 + `BauhausTriad` |
| `celadon` | 青瓷 | 20 / 14 / 24 | `Celadon` | `CeladonCrackle` | `CeramicRim` | `CeladonSeal` | 金丝铁线冰裂 + 小薇宋题 + 渐隐玉釉/暖金双唇与轻盈内框 + 涟漪玉环 |
| `blueprint` | 蓝图 | 2 / 2 / 4 | `None` | `BlueprintDraft` | `BlueprintBrackets` | `BlueprintSpec` | 双轴标尺 + 四角精密对准角标 + 右下微基准点 + `DraftStamp` |
| `lacquer` | 漆匣 | 12 / 8 / 16 | `Lacquer` | `LacquerFrame` | `LacquerDoubleFrame` | `LacquerPlaque` | 绯红绢底/黑曜深漆 + 朱红/镏金/碧玉 + 小薇标头配无衬线正文 + 克制描金内双框与贴框金钉 |
| `edition` | 晨刊 | 2 / 2 / 4 | `Newsprint` | `NewsRegister` | `CropMarks` | `NewspaperMasthead` | 冷灰蓝新闻纸/深夜印厂灰蓝 + 油墨青灰/赭石 + 报刊双线眉栏与底角微刻 + `⊕` 套准靶 |

> 已归档备用主题（不打包进 APK，源码备份位于 `design/archived-themes/`）：`screening`（放映室）、`sonar`（声呐）、`folio`（拾页）。

---

## 4. 共享组件、自适应布局与阅读解耦规范

### 4.1 液态玻璃 vs 实体材质双轨渲染
- `EchoGlassCard` 与 `Modifier.echoHazePanel` 根据 `LocalEchoThemeStyle.current.flatSurfaces` 自动分流：
  - `flatSurfaces == false`（经典主题）：启用 Haze 实时模糊、半透明叠色、45° 折射高光与渐变微光描边；
  - `flatSurfaces == true`（11 套风格主题）：转为不透明纸质/实体表面，叠加 `echoThemeHardShadow`、`echoPaperTexture()`、自适应描边（`strongOutline` 时 `1.6.dp`）与 `echoThemeFrameOrnament()`。
- **一体化向下展开选择器与浮层防斑块规范 (`EchoUnifiedDropdown.kt` / `EchoSelectionIndicator.kt`)**：
  - 全宽列表型选择器（`EchoUnifiedDropdownSelector`，含对话设置模型切换、辅助模型选择器、创作/角色/场景弹窗、设置页默认 API / 外观排版与字体 / 向量嵌入渠道等）默认启用 **`expandInPlace = false`** 原位覆盖浮层：在原触发器同一像素坐标以完全一致的圆角形状（`EchoGlassSubPanelShape` 或 `SettingsInnerShape`/`SettingsPanelShape`）、不透明合成底色、宽度与描边宽度向下平滑伸展（靠近底缘时无缝向上翻转），**直接覆盖下方内容而绝不推动下方页面上下滑动**；
  - 紧凑行内触发器（`EchoCompactUnifiedDropdownSelector`，含聊天顶栏/输入栏选模、首页配置、全部 API、统计排序、故事模板与右侧记录范围筛选）以及 `EchoGlassDropdownMenu` / `EchoAnchoredDropdownPopup` 必须保持不透明自绘 `Popup`（`tonalElevation = 0.dp`、`shadowElevation = 0.dp`），收起与展开态严格使用**相同形状（`EchoGlassSubPanelShape`）、相同顶栏底色/文字色/内边距/高度与描边宽度**，禁止展开时突兀追加主题边框装饰线；对窄胶囊筛选器（如右侧搜索范围选择器 `AnchorScopeFilterButton`），通过 `triggerHeight = 36.dp` 与搜索框等高、`matchAnchorWidth = true` + `unifiedSurfaceColor = true` 保持同宽同色同框无缝展开且无右侧多余空白；
  - 选项行 `EchoUnifiedDropdownOptionRow` 采用非交互 `Surface` + `clickable` 消除 M3 `Surface(onClick)` 48dp 隐性撑高，对话设置模型列表选项主标题统一为与原窗口一致的 `bodyMedium` 并在左侧通过 `EchoSelectionIndicator` 渲染选中对勾；窄筛选器（如右侧搜索范围选择）显式设置 `showSelectionIndicator = false` 去除左侧对勾；
  - 搜索框内嵌下拉（如 API 编辑页读取模型列表 `EchoUnifiedSearchDropdown`）将展开/收起按钮收纳至搜索框内，采用主题自适应圆角与收起/展开完全一致的不透明底色，下拉列表贴合搜索框下缘无缝浮层展开，保持输入焦点且不推动下方页面；
  - **悬浮窗（自由小窗）浮层定位与高度自适应 (`EchoFloatingPopupPosition.kt`)**：所有基于 Compose `Popup` 的下拉选择器、搜索框浮层、玻璃菜单与底部长按悬浮提示统一接入 `FloatingPopupPositionCorrector`；在悬浮窗宿主或实测存在 `positionInWindow()` 坐标漂移时，按实时 `positionInRoot() + hostView.locationInWindow`（或宿主变换矩阵逆变换）还原宿主窗口局部锚点并按 `minOf(windowSize, hostWindowSize)` 钳制可用窗口边界（保留 IME 收缩高度），同时在较矮/较窄悬浮窗内动态收敛列表正文高度与胶囊最大宽度，确保头部与搜索框紧贴原触发位不跳移，全屏正常模式保持零侵入直通；
  - **同页多对话标签页栏（最多 3 对话）与限高报错窗口**：聊天顶栏右侧「添加对话标签页（`EchoAddTabIcon`）」「对话上下文容量（`ContextUsageButton`）」「对话设置（`Tune` / `AutoStories`）」三个按键统一为 `44dp` 等宽等距触控区并取消标签页按钮底色高亮；顶部工具栏可见时，多对话标签页区（`AttachedConversationTabSection`）直接内嵌于同一块工具栏 `Surface + echoHazePanel` 下方并以细分隔线自然融为一体；隐藏输入栏与顶部工具栏时，由 `StandaloneConversationTabBar` 独立悬浮于顶部显示而不跟随隐藏（切换标签保持隐藏态）；标签栏右侧「更换对话标签页」采用专属双向弧尾箭头 `EchoReplaceTabIcon` 以区别于 `Tune`；顶部避让高度统一由 `computeChatTopFloatingBarHeightDp` 计算。顶部报错横幅（`computeChatErrorBannerBodyMaxHeightDp` 钳制至 `140–220dp`）、消息内报错卡（正文上限 `260dp`）及实时 Key 异常明细（上限 `180dp`）均须支持内部纵向滑动且固定标题与操作栏，禁止超长错误撑满全屏。

### 4.2 全局几何与输入框手柄联动
- 全局形状令牌：`EchoGlassDialogShape`、`EchoGlassPagePanelShape`、`EchoGlassControlShape`、`EchoGlassInputShape`、`EchoGlassSubPanelShape`、`EchoGlassCompactPanelShape`、`EchoGlassIconButtonShape`。
- **输入框右上角拖动手柄 (`ChatInputComponents.kt`)**：`inputResizeHandleStyleFor(themeStyle)` 必须随外框形态自动匹配四态之一：
  - `cutCorners` → `CutBevel`（切角斜边折线）
  - `flatSurfaces && panelCornerRadius <= 4.dp` → `RightAngle`（直角折线）
  - `flatSurfaces && panelCornerRadius < 12.dp` → `RoundedAngle`（小圆角折线）
  - 其余大圆角/玻璃主题 → `Arc`（同心圆弧）
- **核心输入框保护**：`EchoNativeTextField.kt` 的焦点、点击与 IME 会话逻辑独立于主题样式，仅做外观调整时不得改动其交互与输入会话链路；编辑器视口或外层可滚容器因输入法弹出而向上收缩时，仅通过只读滚动位置计算（`computeViewportShrinkTargetScroll` / `computeCursorLocalBringIntoViewRect`）将已定位的可见光标滚入可视区，不干涉选区、焦点或输入法弹出链路。

### 4.3 宽屏自适应与布局解耦（`EchoAdaptiveLayout.kt`）
- 窗口断点：`Compact`（< 600dp）、`Medium`（600–839dp）、`Expanded`（≥ 840dp）。
- `echoContentInset(base, maxContentWidth)` 在大屏对称收拢内容列宽：设置页 / 首页 / 历史页默认 `720.dp`，对话消息列与输入栏上限为 `900.dp`。
- **首页布局与主题完全解耦**：`EchoHomeLayoutStyle`（`FOCUS` 聚焦对话 / `WORKBENCH` 侧栏工作台）独立于 12 套配色预设与阅读设置，仅控制导航与会话列表排布。

### 4.4 创作阅读页与正文字体独立规范
创作阅读排版（`EchoStoryReadingStyle`）与创作正文字体（`EchoStoryFont`）**独立于 12 套主题预设**，支持通过 `applyReadingStyleToChats` 与 `applyReadingFontToChats` 各自控制是否应用到普通对话，**设置页与操作控件永不继承正文字体层**：
- **6 种创作阅读页 (`EchoStoryReadingStyle`)**：
  - `immersive`（沉浸叙事）：1.95x 行高，用户消息去气泡改为左侧细引线
  - `plain`（简洁正文）：1.65x 行高，标准气泡
  - `split`（分栏上下文）：1.65x 行高，宽屏并排资料侧栏 / 窄屏顶部可折叠资料卡
  - `book`（书页典籍）：1.85x 行高，2.0em 首行缩进 + 两端对齐 + 书签双竖线用户区
  - `compact`（紧凑速览）：1.48x 行高，8dp 紧凑消息间距，取消首行缩进
  - `script`（剧本分镜）：1.72x 行高，上下细线分镜提示用户行动/对白
- **8 种创作正文字体 (`EchoStoryFont`)**：
  - `system`（**默认字体**，默认选中且为未知值回退项，直接使用手机系统字体 `FontFamily.Default`）
  - 其余 7 款均绑定内置 SIL OFL 1.1 中文字体资源（`res/font/echo_*.ttf`）并开启 `FontSynthesis.All`，彻底避免国产系统通用字体族缺少中文覆盖而静默退回系统字体：
    - `literary`（沉浸衬线，思源宋体 `echo_literary_regular.ttf`）
    - `system_serif`（经典宋体，站酷小薇体 `echo_xiaowei_regular.ttf` + `0.2sp` 字距）
    - `print_book`（精印书宋，思源宋体 `SemiBold` 合成字重 + `0.55sp` 字距）
    - `clear`（清晰无衬线，霞鹜新晰黑 `echo_xihei_regular.ttf` `SemiBold` + `0.1sp` 字距）
    - `elegant_light`（轻盈细黑，霞鹜新晰黑 `Regular` + `0.4sp` 字距）
    - `typewriter`（稿纸等宽，霞鹜文楷等宽 `echo_typewriter_regular.ttf` + `0.15sp` 字距）
    - `calligraphy`（随笔手写，龙藏手写体 `echo_calligraphy_regular.ttf` + `0.45sp` 字距）
  - `StoryReadingTypography` 须同步覆盖 `headline*` / `title*` / `body*` / `labelLarge` 并通过 `LocalTextStyle` 提供 `bodyLarge`，确保 Markdown 标题、正文与用户消息统一继承；外观设置中由 `StoryReadingPreviewCard` 提供真实缩微阅读页预览（含当前排版/字体/行距徽章、分栏资料条、对应样式用户消息与双段叙事正文）。

### 4.5 拖拽重排组件规范（`SmoothReorderState.kt`）
- **稳定身份**：必须使用业务稳定 ID（如配置 ID、Key UUID、模型名、消息 ID），严禁使用列表下标作 Key；外部列表容器必须配合 `key(itemId)` 使用。
- **精确间距**：容器外围不得额外叠加未计入 `spacingPx` 的 `padding(vertical = ...)`；`reorderItem(..., spacingPx = ...)` 必须与父布局 `Arrangement.spacedBy(...)` 的真实像素值严格一致。
- **视觉反馈与落座补偿**：仅激活拖拽项获得 `getItemLift(key)` 的缩放与投影；松手瞬间先按拖拽项实测高度同步抵消受影响非拖拽项的让位偏移，再并行播放落座与抬升回落动画，杜绝松手后双倍跳动与闪回。
- **边缘自动滚动（`ReorderAutoScrollController`）**：长列表（如 `ApiConfigTab`）通过 `reorderDragHandle(..., autoScroll = ...)` 接入基于帧时钟的边缘热区自动滚动（`computeDragAutoScrollSpeedPxPerSec`），滚动实际消耗像素实时同步叠加至 `onDragDelta`，确保拖拽卡片跨屏长距离移动时持续跟手不中断且松手落座精准。

---

## 5. 主题与 UI 变更标准研发流程（SOP）

### 阶段 1：概念定调与差异化评审
1. 明确目标主题/界面的视觉隐喻（如纸张、器物、印刷、仪器、胶片等）与信息层级优先级。
2. 若新增或修改主题预设，确定其独有的 `(frameOrnament, headerStyle)` 组合与几何轮廓（圆角/切角/硬阴影/粗描边）。

### 阶段 2：双模式色板与对比度预检
1. 同时设计浅色（Light）与深色（Dark）两套完整色板（含 `surfaceContainerLowest..Highest` 五阶）。
2. 逐一核对 13 组角色色对，确保浅深双模式对比度均 **≥ 4.5:1**；校验 `EchoSemanticColors` 与暗色表面明度差。

### 阶段 3：材质、边饰、排版与动效设计
1. 设计 `EchoPaperMaterial` 固定种子底纹、`EchoSurfacePattern` 页面纹样、`EchoFrameOrnament` 容器工艺与 `EchoDividerStyle` / `EchoHeaderStyle`。
2. 配置 `echoTypographyFor` 标题/标签/正文韵律与 `paperParagraphStyle` 段落缩进。
3. 核查所有动效均使用 `EchoMotion` 令牌且遵循 `rememberReducedMotion()`；布局间距与圆角均来自 `EchoTokens`。

### 阶段 4：逐文件接入核对清单（以主题预设为例）
1. `app/src/main/java/com/aiassistant/utils/PersonalizationManager.kt`：登记 `EchoAppearancePreset` 常量与 `values`（或 `EchoStoryReadingStyle` / `EchoStoryFont`）。
2. `app/src/main/java/com/aiassistant/ui/theme/EchoThemeStyle.kt`：补充枚举分支并完成 `echoThemeStyleFor` 映射。
3. `app/src/main/java/com/aiassistant/ui/theme/Theme.kt`：补充 `lightColorSchemeFor` 与 `darkColorSchemeFor`。
4. `app/src/main/java/com/aiassistant/ui/theme/Type.kt`：补充 `echoTypographyFor`。
5. `app/src/main/java/com/aiassistant/ui/theme/EchoPaperTexture.kt`：实现材质纹理、页面纹样与边框工艺绘制。
6. `app/src/main/java/com/aiassistant/ui/theme/EchoThemeChrome.kt`：实现分隔线、版头字标与消息时间戳格式。
7. `app/src/main/java/com/aiassistant/ui/components/EchoSectionHeader.kt` & `MarkdownText.kt`：接入分区前导符、Markdown 标题装饰与段落缩进。
8. `app/src/main/java/com/aiassistant/ui/screens/chat/ChatMessageComponents.kt`：适配用户气泡圆角、轮廓与边饰。
9. `app/src/main/java/com/aiassistant/ui/screens/settings/SettingsAppearanceTab.kt`：补充预设条目、中文说明、三色色板与缩略预览。
10. `app/src/test/java/com/aiassistant/UiPolishRegressionTest.kt` & `RetryPreferencesTest.kt`：补全持久化、样式映射与 13 组双模式对比度断言。

### 阶段 5：自动化验证与人工验收
1. 在 `app/chat-Echo` 执行全量验证：
   ```powershell
   pwsh -File scripts/verify.ps1
   git diff --check
   ```
2. 确认关键测试通过：`allPresetThemeTextPairsMeetReadableContrastInBothModes`、`RetryPreferencesTest`、`SmoothReorderTest`、`UiPolishRegressionTest`。
3. 真机人工复核清单：浅/深模式切换、自定义壁纸叠加可读性、长文/大字体（1.25x）无截断折行、输入栏右上角手柄几何贴合、拖拽与滚动手感流畅无闪烁。
4. 同步更新本规范文档及维护留痕（`UPDATE_LOG.md`、`WORKFLOW_GUIDELINES.md`、`PROJECT.md`）。

---

## 6. 规范修订记录

| 日期 | 变更摘要 | 关联文件 / 基线 |
|---|---|---|
| 2026-11-26 | 初始建立 Echo UI 与主题设计流程及规范文档；完整收录 15 套主题矩阵、设计令牌、13 组 WCAG AA 对比度红线、6 种创作阅读页排版、8 种创作正文字体、拖拽重排规范与自动更新触发机制。 | v2.9.3/238 基线 + 本轮阅读/字体/API 配置/拖拽重排优化 |
| 2026-11-26 | 增补内置 14 款纯色背景粉彩/深色调校红线（§2.3）；新增 `EchoAnchoredDropdownPopup` 独立浮层选择器规范（§4.1）；将创作正文字体默认项改为 `system`（默认字体）并内置 5 款开源中文字体（`echo_literary/xiaowei/xihei/typewriter/calligraphy_regular.ttf`）与真实缩微排版预览卡 `StoryReadingPreviewCard`（§4.4）。 | v2.9.4/239 基线 + 10 项体验与视觉优化（未发版） |
| 2026-11-29 | 全面重排创作模式 UI 与工作台排版：重构 `StoryUnifiedSettingsDialog` 为 6 分区居中 760dp 版心卡片化布局（写作/章节/人物/设定/时间线/工具），新增创作专属横滑状态条 `StoryStudioHudStrip` 与双端通用原地 Diff 精修弹窗 `InPlaceDiffRefineDialog`，升级 `StoryContextPanel` 与 `PlotActionDialog`（移除裸 Emoji 与硬编码 `14.sp`，统一 `EchoGlassCard`/`EchoSectionHeader`/`EchoTokens`/15 套主题自适应语义色）；普通对话默认零视觉侵入。 | API 对话体验全面升级（P0+P1+P2，未发版） |
| 2026-12-02 | 全量 15 套主题逐个深度优化特点与微工艺（7 维全互异、15 套代码高亮与表格/引用块适配、小薇与晰黑字体接入、实时缩微材质预览卡），并同步升级对话消息底栏（用户/模型底栏交换收藏与编辑入口、统一铅笔图标、新增「铅笔 + 重新生成箭头」复合矢量符号 `EchoEditRegenerateIcon`、全底栏纯符号按键支持长按悬浮提示 `FooterTooltipActionButton`）。 | Echo v2.9.12/247 |
| 2026-12-04 | 归档下线「放映室」「声呐」「拾页」三套主题至 `design/archived-themes/`（不编入 APK，旧值安全回落 `existing`），活跃主题精简为 12 套（7 维仍 100% 互异）；重设「毛边文库 / 漆匣 / 晨刊」浅深双模式色板、字族体系、圆角、段落缩进与代码高亮实现高辨识度区隔；外观设置「正文排版方式」与「正文字体」改为 `EchoAnchoredDropdownPopup` 悬浮展开列表；API 配置卡片略微收紧上下与行间留白、接入 `ReorderAutoScrollController` 边缘拖拽自动滚动并在标题栏右侧新增可展开的「全部 API」快捷入口。 | Echo v2.9.14/249 |
| 2026-12-05 | 制定全应用一体化向下展开选择器规范（`EchoUnifiedDropdownSelector` / `EchoCompactUnifiedDropdownSelector` / `EchoUnifiedSearchDropdown`），统一在原窗口连续外框上向下伸展动画并将 `EchoSelectionIndicator` 升级为左侧对勾标记；补充聊天页同页双对话切换条 `DualConversationBar` 顶栏避让规范及对话页顶部报错横幅/消息报错卡/实时 Key 报错明细的限高内部滑动规范。 | Echo v2.9.15/250 |
| 2026-12-06 | 新增悬浮窗（自由小窗）`Popup` 定位校正与矮小窗高度自适应规范（`EchoFloatingPopupPosition.kt`），全仓下拉选择器、搜索框模型下拉、玻璃菜单与底栏长按悬浮提示统一消除悬浮窗坐标漂移、按宿主窗口钳制边界并动态收敛剩余高度，全屏正常模式零侵入直通。 | Echo v2.9.16/251 |
| 2026-12-07 | 确立全应用主题边饰层级规则（仅主内容卡片、主弹窗与用户气泡应用 `echoThemeFrameOrnament`，输入框/导航栏/切换条/下拉菜单/按钮/搜索框/横幅/指标小卡关闭边饰）；重构「墨白」主题边框工艺为对称精密建筑内细线并全面精修 12 套主题边饰细节；将全仓全宽下拉选择器升级为原位单一 `Surface` 展开（`expandInPlace = true`），并统一全部紧凑与搜索下拉的收起/展开形状、底色、内边距与描边一致性；同步调整聊天页输入栏底缘留白（`6dp / 16dp`）及发送文件气泡右对齐与右侧导航记录范围筛选。 | Echo v2.9.18/253 |
| 2026-12-08 | 恢复全仓下拉选择器为原位覆盖浮层（`expandInPlace = false`，含辅助模型选择器），展开/收起直接覆盖下方内容不推动页面位移；统一对话设置模型列表展开项字号为 `bodyMedium`、移除 `Surface(onClick)` 48dp 隐性撑高收紧间距并强化左侧选中标记；重构右侧搜索范围选择按钮为与搜索框等高 `36dp`、同宽同色无缝展开、左侧无勾且右侧无空白；重画「重新编辑」图标 `EchoEditRegenerateIcon` 为画布中心 `(12, 12)` 同心叠映（圆环位于铅笔正后方）；外观设置将「阅读排版也用于普通对话」移至「正文字体也用于普通对话」正上方。 | Echo v2.9.19/254 |
| 2026-12-11 | 将「选择第二对话」重绘为标签页加号矢量图标 `EchoAddTabIcon` 并更名为「添加对话标签页」，扩展至最多同时显示 3 个对话标签页；取消标签页按钮底色亮起并将顶栏右侧三键统一为 `44dp` 等宽等距；多对话标签栏在工具栏显示时融入同一工具栏面板、在隐藏输入框和顶部工具栏时以 `StandaloneConversationTabBar` 独立悬浮显示；创建分支弹窗新增「在新标签页打开」；重绘标签栏「更换对话标签页」双向弧尾箭头 `EchoReplaceTabIcon` 与 `Tune` 彻底区隔；为 `EchoNativeTextField` 及编辑模型回复/系统设定编辑器补齐无侵入输入法收缩光标可见性跟随。 | Echo v2.9.20/255 |
