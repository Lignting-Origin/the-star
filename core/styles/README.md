# core/styles

`core/styles` 是 the-star 的构建期样式 DSL：源码里用 `style { padding = 4.px }` 声明样式，
由编译器插件在编译期折叠成一份 CSS，并把 `style {}` 调用点替换成不透明的 `Style` 类名句柄。
运行期只选类名，不生成 CSS 规则。

本模块包含两个 Gradle 子项目：库 `core/styles` 与 JVM 编译器插件 `core/styles/compile`。
源文件 9 个（8~20 档，逐个一行概述），测试文件 2 个（<8 档，逐个详述）。

## 目录树

```text
core/styles/
├── build.gradle.kts                                     # KMP/JS 库模块，api 依赖 core/reactive
├── README.md
├── compile/
│   ├── build.gradle.kts                                 # JVM 编译器插件模块
│   └── src/main/kotlin/org/lignting/thestar/styles/compile/
│       ├── IrFolding.kt
│       ├── StyleDeclaration.kt
│       ├── StyleIrGenerationExtension.kt
│       ├── StylePluginRegistrar.kt
│       └── StylePruning.kt
└── src/
    ├── jsMain/kotlin/org/lignting/thestar/styles/
    │   ├── Color.kt
    │   ├── Length.kt
    │   ├── Style.kt
    │   └── StyleScope.kt
    └── jsTest/kotlin/org/lignting/thestar/styles/
        ├── LengthTest.kt
        └── StyleTest.kt
```

## 源文件导读

- [Color.kt](src/jsMain/kotlin/org/lignting/thestar/styles/Color.kt)：`Color` 值类，保存 CSS 颜色文本并实现 `Value<Color>`。
- [Length.kt](src/jsMain/kotlin/org/lignting/thestar/styles/Length.kt)：`Length` 值类与 `px` / `percent` 单位扩展，实现 `Value<Length>`。
- [Style.kt](src/jsMain/kotlin/org/lignting/thestar/styles/Style.kt)：不透明类名句柄 `Style` 与 `style {}` 公开入口。
- [StyleScope.kt](src/jsMain/kotlin/org/lignting/thestar/styles/StyleScope.kt)：`style {}` 内的声明接收者，提供 8 个属性 setter。
- [IrFolding.kt](compile/src/main/kotlin/org/lignting/thestar/styles/compile/IrFolding.kt)：IR 求值器，折叠 setter、helper 与值类并输出错误分类。
- [StyleDeclaration.kt](compile/src/main/kotlin/org/lignting/thestar/styles/compile/StyleDeclaration.kt)：声明数据类、属性名换算与内容哈希类名。
- [StyleIrGenerationExtension.kt](compile/src/main/kotlin/org/lignting/thestar/styles/compile/StyleIrGenerationExtension.kt)：IR 扩展入口，替换调用点并写出 `styles.css`。
- [StylePluginRegistrar.kt](compile/src/main/kotlin/org/lignting/thestar/styles/compile/StylePluginRegistrar.kt)：插件注册、`outputDir` 命令行选项与插件 id。
- [StylePruning.kt](compile/src/main/kotlin/org/lignting/thestar/styles/compile/StylePruning.kt)：局部引用分析，找出不被运行时使用的 `style {}` 调用。

## 测试导读

- [LengthTest.kt](src/jsTest/kotlin/org/lignting/thestar/styles/LengthTest.kt)：覆盖 `Length` / `Color` 的 CSS 文本序列化——整数 px、小数 px、百分比与颜色原文。值类型只保存文本，不做单位换算。
- [StyleTest.kt](src/jsTest/kotlin/org/lignting/thestar/styles/StyleTest.kt)：覆盖 `Style` 句柄的类名展开——空串得到空列表，空格分隔的类名按顺序展开。句柄是不透明的类名集合，测试不假设单类。

编译器插件的端到端验证在 [example/style-demo](../../example/style-demo/)：`verifyStyles` 任务断言
CSS 内容与 JS 产物中 `style(` 零残留，并接入 `check`。

## 推荐阅读顺序

1. [StyleScope.kt](src/jsMain/kotlin/org/lignting/thestar/styles/StyleScope.kt) + [Style.kt](src/jsMain/kotlin/org/lignting/thestar/styles/Style.kt)：先看用户怎么写样式。
2. [Length.kt](src/jsMain/kotlin/org/lignting/thestar/styles/Length.kt) + [Color.kt](src/jsMain/kotlin/org/lignting/thestar/styles/Color.kt)：值类型如何承载文本。
3. [StyleDeclaration.kt](compile/src/main/kotlin/org/lignting/thestar/styles/compile/StyleDeclaration.kt) → [IrFolding.kt](compile/src/main/kotlin/org/lignting/thestar/styles/compile/IrFolding.kt) → [StyleIrGenerationExtension.kt](compile/src/main/kotlin/org/lignting/thestar/styles/compile/StyleIrGenerationExtension.kt)：编译期如何折叠与替换。
4. [StylePruning.kt](compile/src/main/kotlin/org/lignting/thestar/styles/compile/StylePruning.kt)：哪些块不会进产物。
5. [StylePluginRegistrar.kt](compile/src/main/kotlin/org/lignting/thestar/styles/compile/StylePluginRegistrar.kt)：插件如何挂到编译器与 Gradle。

## 构建与测试

最终文档位于 [doc/module/core/styles](../../doc/module/core/styles/)：

- [原理剖析](../../doc/module/core/styles/architecture.md)
- [快速上手](../../doc/module/core/styles/guide.md)
- [API 速览](../../doc/module/core/styles/api.md)
- [API 参考](../../doc/module/core/styles/api/)

```bash
./gradlew :core:styles:compileKotlinJs
./gradlew :core:styles:jsBrowserTest
./gradlew :example:style-demo:check
./gradlew build
```

`gradlew` 没有执行权限时用 `bash gradlew`；WSL 下跑浏览器测试需要 `CHROME_BIN` 指向带 `--no-sandbox` 的 Chrome wrapper。

## 最小示例

```kotlin
import org.lignting.thestar.styles.px
import org.lignting.thestar.styles.style

val card = style { padding = 4.px }
println(card.className) // c-9b063268
```

`style {}` 必须启用编译器插件；接线方式见 [example/style-demo/build.gradle.kts](../../example/style-demo/build.gradle.kts)
与 [快速上手](../../doc/module/core/styles/guide.md)。
