# core/styles API 速览

> 每个 API 一行描述 + 最小可用写法。完整 KDoc（参数、异常、设计点）点「详细」列。
> 原理与设计取舍见 [architecture.md](architecture.md)，上手教程见 [guide.md](guide.md)。

## 目录

- [入口与句柄（Style.kt）](#entry)
- [声明接收者（StyleScope.kt）](#scope)
- [长度与颜色（Length.kt / Color.kt）](#values)
- [插件注册（StylePluginRegistrar.kt）](#plugin)
- [声明与哈希（StyleDeclaration.kt）](#decl)
- [IR 折叠（IrFolding.kt）](#fold)
- [IR 扩展入口（StyleIrGenerationExtension.kt）](#gen)
- [未引用块剪枝（StylePruning.kt）](#prune)

---

<a id="entry"></a>
## 入口与句柄（Style.kt）

| API | 一行描述 | 最小用法 | 详细 |
|---|---|---|---|
| `style(block)` | 声明一个样式块；编译器插件把它折叠成 CSS 并替换成类名句柄。 | `val card = style { padding = 4.px }` | [→](api/Style.md#f-style) |
| `Style` | 不透明类名集合，value class 承载。 | `val s: Style = style { ... }` | [→](api/Style.md#t-style) |
| `Style.className` | 空格分隔的类名串。 | `card.className` | [→](api/Style.md#m-style-classname) |
| `Style.classes()` | 按空格展开成类名列表。 | `card.classes()` | [→](api/Style.md#m-style-classes) |

<a id="scope"></a>
## 声明接收者（StyleScope.kt）

| API | 一行描述 | 最小用法 | 详细 |
|---|---|---|---|
| `StyleScope.margin` | 外边距（`margin`）。 | `margin = 8.px` | [→](api/StyleScope.md#m-stylescope-margin) |
| `StyleScope.marginTop` | 上外边距（`margin-top`）。 | `marginTop = 4.px` | [→](api/StyleScope.md#m-stylescope-margintop) |
| `StyleScope.padding` | 内边距（`padding`）。 | `padding = 4.px` | [→](api/StyleScope.md#m-stylescope-padding) |
| `StyleScope.paddingTop` | 上内边距（`padding-top`）。 | `paddingTop = 2.px` | [→](api/StyleScope.md#m-stylescope-paddingtop) |
| `StyleScope.width` | 宽度（`width`）。 | `width = 100.percent` | [→](api/StyleScope.md#m-stylescope-width) |
| `StyleScope.height` | 高度（`height`）。 | `height = 50.px` | [→](api/StyleScope.md#m-stylescope-height) |
| `StyleScope.color` | 文本颜色（`color`）。 | `color = Color("#333333")` | [→](api/StyleScope.md#m-stylescope-color) |
| `StyleScope.background` | 背景（`background`）。 | `background = Color("#ffffff")` | [→](api/StyleScope.md#m-stylescope-background) |

<a id="values"></a>
## 长度与颜色（Length.kt / Color.kt）

| API | 一行描述 | 最小用法 | 详细 |
|---|---|---|---|
| `Length` | 长度值，实现 `Value<Length>`。 | `padding = 4.px` | [→](api/Length.md#t-length) |
| `Int.px` / `Double.px` | 像素长度扩展属性。 | `4.px` / `4.5.px` | [→](api/Length.md#p-px) |
| `Int.percent` | 百分比长度扩展属性。 | `100.percent` | [→](api/Length.md#p-percent) |
| `Color` | 颜色值，实现 `Value<Color>`。 | `color = Color("#333333")` | [→](api/Color.md#t-color) |

<a id="plugin"></a>
## 插件注册（StylePluginRegistrar.kt）

| API | 一行描述 | 最小用法 | 详细 |
|---|---|---|---|
| `STYLE_PLUGIN_ID` | 编译器插件 id。 | `-P plugin:org.lignting.thestar.style:outputDir=...` | [→](api/StylePluginRegistrar.md#p-style_plugin_id) |
| `STYLE_OUTPUT_DIR` | 产物输出目录的配置键。 | 由 `outputDir` 选项写入 | [→](api/StylePluginRegistrar.md#p-style_output_dir) |
| `StyleCommandLineProcessor` | 解析 `outputDir` 选项。 | 由 kotlinc 通过 `META-INF/services` 加载 | [→](api/StylePluginRegistrar.md#t-stylecommandlineprocessor) |
| `StylePluginRegistrar` | 把 IR 扩展挂到编译流程。 | 由 kotlinc 通过 `META-INF/services` 加载 | [→](api/StylePluginRegistrar.md#t-stylepluginregistrar) |

<a id="decl"></a>
## 声明与哈希（StyleDeclaration.kt）

| API | 一行描述 | 最小用法 | 详细 |
|---|---|---|---|
| `StyleDeclaration` | 一条已折叠的 CSS 声明。 | `StyleDeclaration("padding", "4px")` | [→](api/StyleDeclaration.md#t-styledeclaration) |
| `toCssPropertyName` | camelCase 属性名转 kebab-case。 | `"paddingTop".toCssPropertyName()` | [→](api/StyleDeclaration.md#f-tocsspropertyname) |
| `classNameFor` | 按声明内容算稳定类名。 | `classNameFor(declarations)` | [→](api/StyleDeclaration.md#f-classnamefor) |

<a id="fold"></a>
## IR 折叠（IrFolding.kt）

| API | 一行描述 | 最小用法 | 详细 |
|---|---|---|---|
| `foldStyleBlock` | 把一个 `style {}` 调用折叠成声明列表并清空 lambda 体。 | 由 `StyleIrGenerationExtension` 调用 | [→](api/IrFolding.md#f-foldstyleblock) |
| `foldValue` | 把右值折叠成 CSS 文本。 | 由 `foldStatement` 调用 | [→](api/IrFolding.md#f-foldvalue) |
| `expandHelper` | 展开 helper 函数体并绑定参数。 | 由 `foldStatement` 调用 | [→](api/IrFolding.md#f-expandhelper) |
| `failAt` | 构造带 `file:line` 的折叠错误。 | 所有不可折叠路径调用 | [→](api/IrFolding.md#f-failat) |
| `FoldEnvironment` | 一层函数参数绑定表。 | 由 `expandHelper` 构造 | [→](api/IrFolding.md#t-foldenvironment) |

<a id="gen"></a>
## IR 扩展入口（StyleIrGenerationExtension.kt）

| API | 一行描述 | 最小用法 | 详细 |
|---|---|---|---|
| `StyleIrGenerationExtension` | IR 扩展：剪枝、折叠、替换调用点并写 `styles.css`。 | 由 `StylePluginRegistrar` 注册 | [→](api/StyleIrGenerationExtension.md#t-styleirgenerationextension) |
| `StyleIrGenerationExtension.generate` | 编译器调用入口。 | 由 kotlinc 触发 | [→](api/StyleIrGenerationExtension.md#m-styleirgenerationextension-generate) |

<a id="prune"></a>
## 未引用块剪枝（StylePruning.kt）

| API | 一行描述 | 最小用法 | 详细 |
|---|---|---|---|
| `findUnusedStyleCalls` | 找出未被读取的 `style {}` 调用。 | 由 `StyleIrGenerationExtension.generate` 调用 | [→](api/StylePruning.md#f-findunusedstylecalls) |

---

## 速查：该用哪一个

| 意图 | 用哪个 |
|---|---|
| 写一段样式并拿到类名 | `style { ... }` |
| 在块内声明单个 CSS 属性 | `StyleScope` 的 8 个属性赋值 |
| 复用一组声明 | `StyleScope` 扩展函数或 inline 函数 helper |
| 包装长度/颜色值 | 单构造参数同名属性的值类，如 `Spacing(4.px).value` |
| 构造长度/颜色常量 | `4.px`、`50.percent`、`Color("#333")` |
| 取类名或拆分类名 | `Style.className` / `Style.classes()` |
| 让样式块进入构建产物 | 读取 `style {}` 返回的句柄 |
| 接入编译器插件 | 在宿主 build 脚本挂 `kotlinCompilerPluginClasspathJsMain` 并传 `outputDir` |
