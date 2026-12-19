# API · Style.kt

> **来源**：`core/styles/src/jsMain/kotlin/org/lignting/thestar/styles/Style.kt` 的 KDoc 提取。
> 本文件是人工摘录，**改源码注释时必须同步本文件**；条目不得新增源码里没有的结论。
> [返回 API 速览](../api.md) · [原理剖析](../architecture.md) · [快速上手](../guide.md)

---

<a id="t-style"></a>
### `value class Style`

**公开** · 值类

样式句柄：一个 `style {}` 块在构建期算出的类名集合。

句柄是不透明的——调用方只能把它交给宿主元素，不得手写或假设类名格式。
用 value class 承载是为了让编译器插件能把整个 `style {}` 调用折叠成类名常量，
产物里不留对象分配。

- **关键设计点**：
  - 类名由声明内容哈希决定，同样声明必得同样类名
  - 一个句柄可以展开成多个类（P2 分桶后），P1 阶段固定一个

| 标签 | 内容 |
|---|---|
| `@property className` | 空格分隔的类名串 |
| `@author` | lignting |
| `@since` | 0.0.1 |

<a id="m-style-classname"></a>
#### `Style.className: String`

**公开** · 属性

空格分隔的类名串；P1 一个块一个类，P2 分桶后可能多个。

<a id="m-style-classes"></a>
#### `Style.classes(): List<String>`

**公开** · 方法

展开成类名列表。

- **关键设计点**：按空格切分并去掉空串，保证空句柄得到空列表而不是 `[""]`。

| 标签 | 内容 |
|---|---|
| `@return` | 类名列表，顺序与 [className](#m-style-classname) 一致 |

<a id="f-style"></a>
### `style(block: StyleScope.() -> Unit): Style`

**公开** · 函数

定义一个样式块。

声明写在块内，用属性赋值表达，例如 `padding = 4.px`。
构建期由编译器插件识别并折叠成 CSS 规则，运行期只拿到一个类名常量。

- **关键设计点**：
  - 没有编译器插件时直接失败，不静默降级——这是本模块的既定契约
  - 块内只允许可折叠的常量表达式；变量或函数返回值会构建失败

| 标签 | 内容 |
|---|---|
| `@param block` | 样式声明块，接收 [StyleScope](StyleScope.md#t-stylescope) 作为接收者 |
| `@return` | 不透明样式句柄 |
| `@throws IllegalStateException` | 未启用编译器插件时调用 |
| `@author` | lignting |
| `@since` | 0.0.1 |
