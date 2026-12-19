# API · StyleIrGenerationExtension.kt

> **来源**：`core/styles/compile/src/main/kotlin/org/lignting/thestar/styles/compile/StyleIrGenerationExtension.kt` 的 KDoc 提取。
> 本文件是人工摘录，**改源码注释时必须同步本文件**；条目不得新增源码里没有的结论。
> [返回 API 速览](../api.md) · [原理剖析](../architecture.md) · [快速上手](../guide.md)

---

<a id="t-styleirgenerationextension"></a>
### `class StyleIrGenerationExtension : IrGenerationExtension`

**公开** · 类

样式提取的 IR 扩展。

做四件事：
1. 找到会被运行时使用的 `style {}` 调用，取出 lambda 体；
2. 递归展开声明 helper、折叠每条属性赋值并校验值；
3. 由声明内容算类名，按类名稳定排序写到 `styles.css`；
4. 把 `style {}` 调用整体替换成 `Style` 类型的类名常量，并清空 lambda 体，
   让产物里不再有 setter 调用。

- **关键设计点**：
  - 用 [IrTransformer] 而不是只读 visitor：Kotlin 2.2 的 IR 没有 `replaceWith` 扩展，
    替换必须由 transformer 的返回值完成
  - `Style` 是 value class，IR 类型就是 `Style`、底层值是 `String`，
    所以直接用字符串常量替换调用点，不需要再建构造调用
  - 识别失败一律抛异常中断编译，不静默跳过
  - 未被引用的 `style {}` 调用同样被替换成常量，但不写 CSS 规则
  - 每次编译覆盖写 `styles.css`，规则按类名排序、声明保持源码顺序，
    同一源码两次构建产物逐字节一致

| 标签 | 内容 |
|---|---|
| `@param configuration` | 编译器配置，含 [STYLE_OUTPUT_DIR](StylePluginRegistrar.md#p-style_output_dir) |
| `@author` | lignting |
| `@since` | 0.0.1 |

<a id="m-styleirgenerationextension-generate"></a>
#### `StyleIrGenerationExtension.generate(moduleFragment, pluginContext)`

**公开** · 方法

编译期入口。

- **关键设计点**：输出目录不存在时直接返回，不写任何东西——
  让「没传参数」表现为没有产物，而不是写到当前工作目录。

| 标签 | 内容 |
|---|---|
| `@param moduleFragment` | 当前编译单元的 IR 模块 |
| `@param pluginContext` | 插件上下文，用于查符号与类型 |

<a id="m-styleirgenerationextension-styleconstant"></a>
#### `StyleIrGenerationExtension.styleConstant(original, className): IrExpression`

**private** · 方法

生成类名常量，类型沿用原调用的 `Style`。

- **关键设计点**：`Style` 是 value class，IR 里类型不变、底层值就是字符串，
  因此字符串常量可以合法占据该位置，并让 JS 后端内联成字面量。

| 标签 | 内容 |
|---|---|
| `@param original` | 原始 `style {}` 调用 |
| `@param className` | 折叠得到的类名 |
| `@return` | 替换后的字符串常量表达式 |

<a id="m-styleirgenerationextension-rendercss"></a>
#### `StyleIrGenerationExtension.renderCss(rules): String`

**private** · 方法

渲染 CSS；规则按类名排序，声明保持源码顺序，保证产物逐字节稳定。

| 标签 | 内容 |
|---|---|
| `@param rules` | 类名到声明的映射 |
| `@return` | CSS 文本；没有规则时为空串 |
