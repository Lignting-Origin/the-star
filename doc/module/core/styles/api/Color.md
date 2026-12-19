# API · Color.kt

> **来源**：`core/styles/src/jsMain/kotlin/org/lignting/thestar/styles/Color.kt` 的 KDoc 提取。
> 本文件是人工摘录，**改源码注释时必须同步本文件**；条目不得新增源码里没有的结论。
> [返回 API 速览](../api.md) · [原理剖析](../architecture.md) · [快速上手](../guide.md)

---

<a id="t-color"></a>
### `value class Color`

**公开** · 值类

颜色值，同时是「常量颜色」与「响应式颜色」的共同类型。

P1 只接受 CSS 颜色文本（`#333`、`#333333`、`rebeccapurple`），不做颜色空间解析。

- **关键设计点**：
  - 构造器公开，调用方直接写 `Color("#333")`
  - 值以 CSS 文本形式保存，构建期折叠后原样写进规则

| 标签 | 内容 |
|---|---|
| `@property raw` | CSS 颜色文本 |
| `@author` | lignting |
| `@since` | 0.0.1 |

<a id="m-color-raw"></a>
#### `Color.raw: String`

**internal** · 属性

CSS 颜色文本，例如 `#333333`。

<a id="m-color-value"></a>
#### `Color.value: Color`

**公开** · 属性

读取自身；常量颜色没有额外状态。
