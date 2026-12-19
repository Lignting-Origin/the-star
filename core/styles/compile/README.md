# core/styles/compile

`:core:styles:compile` 是 `core/styles` 的 JVM 编译器插件模块：在 Kotlin IR 生成阶段识别
`style {}`、折叠属性声明、算类名、写 `styles.css`，并把调用点替换成类名常量。
库部分见 [../README.md](../README.md)，设计与使用文档见 [doc/module/core/styles](../../../doc/module/core/styles/)。

源文件 5 个（<8 档，逐个详述），没有测试文件（端到端验证在 `example/style-demo` 的 `verifyStyles` 任务）。

## 目录树

```text
core/styles/compile/
├── build.gradle.kts
├── README.md
└── src/main/
    ├── kotlin/org/lignting/thestar/styles/compile/
    │   ├── IrFolding.kt
    │   ├── StyleDeclaration.kt
    │   ├── StyleIrGenerationExtension.kt
    │   ├── StylePluginRegistrar.kt
    │   └── StylePruning.kt
    └── resources/META-INF/services/
        ├── org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
        └── org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
```

## 源文件导读

- [IrFolding.kt](src/main/kotlin/org/lignting/thestar/styles/compile/IrFolding.kt)：IR 求值器。负责把 `style {}` 块、helper 调用与值类包装折叠成 `StyleDeclaration`，并在不可折叠时给出带 `file:line` 的分类错误。读它的时机：想加属性识别规则、封装写法支持或错误分类时。
- [StyleDeclaration.kt](src/main/kotlin/org/lignting/thestar/styles/compile/StyleDeclaration.kt)：声明数据类与类名算法。`toCssPropertyName` 做 camelCase → kebab-case，`classNameFor` 用 FNV-1a 按声明顺序算 `c-<hash>`。读它的时机：改属性名换算或类名稳定性时。
- [StyleIrGenerationExtension.kt](src/main/kotlin/org/lignting/thestar/styles/compile/StyleIrGenerationExtension.kt)：IR 扩展入口。先做未引用块剪枝，再替换 `style {}` 调用点为字符串常量，最后按类名排序写 `styles.css`。读它的时机：改产物路径、排序或调用点替换时。
- [StylePluginRegistrar.kt](src/main/kotlin/org/lignting/thestar/styles/compile/StylePluginRegistrar.kt)：插件接入点。暴露 `STYLE_PLUGIN_ID`、`STYLE_OUTPUT_DIR` 与 `outputDir` 选项解析，并把 IR 扩展注册到编译流程。读它的时机：改 Gradle 接线或插件参数时。
- [StylePruning.kt](src/main/kotlin/org/lignting/thestar/styles/compile/StylePruning.kt)：局部引用分析。区分被读取的句柄与未读局部 `val` / 丢弃表达式语句，返回不进产物的 `style {}` 调用。读它的时机：扩展剪枝判据或排查「为什么这个块没进 CSS」时。

## 测试与验证

本模块没有 JVM 测试；插件行为由 `example/style-demo` 验证：

```bash
./gradlew :core:styles:compileKotlin
./gradlew :example:style-demo:check
./gradlew build
```

`verifyStyles` 断言 `styles.css` 内容与 JS 产物中的 `style(` 零残留。

## 推荐阅读顺序

1. [StylePluginRegistrar.kt](src/main/kotlin/org/lignting/thestar/styles/compile/StylePluginRegistrar.kt)：先看插件如何挂上编译流程。
2. [StyleIrGenerationExtension.kt](src/main/kotlin/org/lignting/thestar/styles/compile/StyleIrGenerationExtension.kt)：看一次编译里插件做了什么。
3. [IrFolding.kt](src/main/kotlin/org/lignting/thestar/styles/compile/IrFolding.kt)：再看声明如何被折叠与报错。
4. [StyleDeclaration.kt](src/main/kotlin/org/lignting/thestar/styles/compile/StyleDeclaration.kt) + [StylePruning.kt](src/main/kotlin/org/lignting/thestar/styles/compile/StylePruning.kt)：类名与剪枝细节。

## 文档

- [原理剖析](../../../doc/module/core/styles/architecture.md)
- [快速上手](../../../doc/module/core/styles/guide.md)
- [API 速览](../../../doc/module/core/styles/api.md)
- [API 参考](../../../doc/module/core/styles/api/)
