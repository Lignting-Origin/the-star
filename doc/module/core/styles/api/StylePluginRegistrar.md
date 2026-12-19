# API · StylePluginRegistrar.kt

> **来源**：`core/styles/compile/src/main/kotlin/org/lignting/thestar/styles/compile/StylePluginRegistrar.kt` 的 KDoc 提取。
> 本文件是人工摘录，**改源码注释时必须同步本文件**；条目不得新增源码里没有的结论。
> [返回 API 速览](../api.md) · [原理剖析](../architecture.md) · [快速上手](../guide.md)

---

<a id="p-style_plugin_id"></a>
### `const val STYLE_PLUGIN_ID: String`

**公开** · 顶层属性

插件 id；Gradle 侧 `-P plugin:<id>:<key>=<value>` 里的 id 必须与它一致。

<a id="p-style_output_dir"></a>
### `val STYLE_OUTPUT_DIR: CompilerConfigurationKey<String>`

**公开** · 顶层属性

产物输出目录，由 Gradle 侧传入；约定位于模块的 `build/` 下。

<a id="t-stylecommandlineprocessor"></a>
### `class StyleCommandLineProcessor : CommandLineProcessor`

**公开** · 类

命令行选项解析器。

- **关键设计点**：只暴露一个必填的 `outputDir`，产物目录是编译产物、
  必须由构建侧决定，编译器插件不应该自己猜。

| 标签 | 内容 |
|---|---|
| `@author` | lignting |
| `@since` | 0.0.1 |

<a id="m-stylecommandlineprocessor-pluginid"></a>
#### `StyleCommandLineProcessor.pluginId: String`

**公开** · 属性

插件 id，等于 [STYLE_PLUGIN_ID](#p-style_plugin_id)。

<a id="m-stylecommandlineprocessor-pluginoptions"></a>
#### `StyleCommandLineProcessor.pluginOptions: Collection<AbstractCliOption>`

**公开** · 属性

声明的命令行选项：唯一必填的 `outputDir`。

<a id="m-stylecommandlineprocessor-processoption"></a>
#### `StyleCommandLineProcessor.processOption(option, value, configuration)`

**公开** · 方法

处理命令行选项：`outputDir` 写入 [STYLE_OUTPUT_DIR](#p-style_output_dir)，其余选项报错。

<a id="t-stylepluginregistrar"></a>
### `class StylePluginRegistrar : CompilerPluginRegistrar`

**公开** · 类

插件注册入口：把 IR 扩展挂到编译流程上。

- **关键设计点**：支持 K2；注册阶段只做挂载，所有分析在
  [StyleIrGenerationExtension](StyleIrGenerationExtension.md#t-styleirgenerationextension) 里完成。

| 标签 | 内容 |
|---|---|
| `@author` | lignting |
| `@since` | 0.0.1 |

<a id="m-stylepluginregistrar-supportsk2"></a>
#### `StylePluginRegistrar.supportsK2: Boolean`

**公开** · 属性

是否支持 K2；固定为 `true`。

<a id="m-stylepluginregistrar-registerextensions"></a>
#### `StylePluginRegistrar.registerExtensions(configuration)`

**公开** · 方法

注册 [StyleIrGenerationExtension](StyleIrGenerationExtension.md#t-styleirgenerationextension)。

> 源码未给该 override 方法单独写 KDoc；条目描述由类 KDoc 与实现归纳，不新增源码结论。
