# API · StyleScope.kt

> **来源**：`core/styles/src/jsMain/kotlin/org/lignting/thestar/styles/StyleScope.kt` 的 KDoc 提取。
> 本文件是人工摘录，**改源码注释时必须同步本文件**；条目不得新增源码里没有的结论。
> [返回 API 速览](../api.md) · [原理剖析](../architecture.md) · [快速上手](../guide.md)

---

<a id="t-stylescope"></a>
### `class StyleScope`

**公开** · 类

`style {}` 块内的声明接收者。

每个属性对应一条 CSS 声明。属性只负责让声明写起来像 CSS，
真正的读取与序列化发生在编译期，构造器因此是 `internal`。

- **关键设计点**：
  - 属性 setter 是编译器插件的识别入口，不要改成普通函数
  - 无插件时 getter / setter 都直接失败，避免误用后静默消失

| 标签 | 内容 |
|---|---|
| `@author` | lignting |
| `@since` | 0.0.1 |

<a id="m-stylescope-margin"></a>
#### `StyleScope.margin: Value<Length>`

**公开** · 属性

外边距；对应 CSS 简写属性 `margin`。

<a id="m-stylescope-margintop"></a>
#### `StyleScope.marginTop: Value<Length>`

**公开** · 属性

上外边距；对应 CSS 属性 `margin-top`。

<a id="m-stylescope-padding"></a>
#### `StyleScope.padding: Value<Length>`

**公开** · 属性

内边距；对应 CSS 简写属性 `padding`。

<a id="m-stylescope-paddingtop"></a>
#### `StyleScope.paddingTop: Value<Length>`

**公开** · 属性

上内边距；对应 CSS 属性 `padding-top`。

<a id="m-stylescope-width"></a>
#### `StyleScope.width: Value<Length>`

**公开** · 属性

宽度；对应 CSS 属性 `width`。

<a id="m-stylescope-height"></a>
#### `StyleScope.height: Value<Length>`

**公开** · 属性

高度；对应 CSS 属性 `height`。

<a id="m-stylescope-color"></a>
#### `StyleScope.color: Value<Color>`

**公开** · 属性

文本颜色；对应 CSS 属性 `color`。

<a id="m-stylescope-background"></a>
#### `StyleScope.background: Value<Color>`

**公开** · 属性

背景；对应 CSS 属性 `background`。

<a id="f-unsupported"></a>
### `unsupported(): Nothing`

**private** · 函数

无编译器插件时的统一失败出口。

返回 `Nothing`，可以直接用在任何属性类型的 getter / setter 里。
