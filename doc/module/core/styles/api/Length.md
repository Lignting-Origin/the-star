# API · Length.kt

> **来源**：`core/styles/src/jsMain/kotlin/org/lignting/thestar/styles/Length.kt` 的 KDoc 提取。
> 本文件是人工摘录，**改源码注释时必须同步本文件**；条目不得新增源码里没有的结论。
> [返回 API 速览](../api.md) · [原理剖析](../architecture.md) · [快速上手](../guide.md)

---

<a id="t-length"></a>
### `value class Length`

**公开** · 值类

长度值，同时是「常量长度」与「响应式长度」的共同类型。

构造器是 `internal`：调用方用 [px](#p-px) / [percent](#p-percent) 这类扩展构造，
这样单位写法只有一处来源，编译器插件也只需要识别这几个入口。

- **关键设计点**：
  - 值以 CSS 文本形式保存，序列化不需要单位换算
  - 实现 [Value](../../reactive/api/types.md#t-value) 让属性表可以同时接受常量与信号；P1 只用到常量路径

| 标签 | 内容 |
|---|---|
| `@property raw` | CSS 文本，例如 `4px` 或 `50%` |
| `@author` | lignting |
| `@since` | 0.0.1 |

<a id="m-length-raw"></a>
#### `Length.raw: String`

**internal** · 属性

CSS 文本，例如 `4px` 或 `50%`。

<a id="m-length-value"></a>
#### `Length.value: Length`

**公开** · 属性

读取自身；常量长度没有额外状态。

<a id="p-px"></a>
### `Int.px: Length` / `Double.px: Length`

**公开** · 扩展属性

整数的像素长度，例如 `4.px` 序列化为 `4px`。

小数的像素长度，例如 `4.5.px` 序列化为 `4.5px`。

<a id="p-percent"></a>
### `Int.percent: Length`

**公开** · 扩展属性

整数的百分比长度，例如 `50.percent` 序列化为 `50%`。
