# API · StyleDeclaration.kt

> **来源**：`core/styles/compile/src/main/kotlin/org/lignting/thestar/styles/compile/StyleDeclaration.kt` 的 KDoc 提取。
> 本文件是人工摘录，**改源码注释时必须同步本文件**；条目不得新增源码里没有的结论。
> [返回 API 速览](../api.md) · [原理剖析](../architecture.md) · [快速上手](../guide.md)

---

<a id="t-styledeclaration"></a>
### `data class StyleDeclaration`

**internal** · 数据类

一条已折叠的 CSS 声明。

| 标签 | 内容 |
|---|---|
| `@property property` | CSS 属性名（kebab-case） |
| `@property value` | CSS 值文本 |
| `@author` | lignting |
| `@since` | 0.0.1 |

<a id="m-styledeclaration-property"></a>
#### `StyleDeclaration.property: String`

**internal** · 属性

CSS 属性名（kebab-case）。

<a id="m-styledeclaration-value"></a>
#### `StyleDeclaration.value: String`

**internal** · 属性

CSS 值文本。

<a id="m-styledeclaration-text"></a>
#### `StyleDeclaration.text: String`

**internal** · 属性

序列化成 `property:value`，用于哈希与产物。

<a id="f-tocsspropertyname"></a>
### `String.toCssPropertyName(): String`

**internal** · 扩展函数

把 Kotlin 属性名转成 CSS 属性名。

- **关键设计点**：只处理 camelCase → kebab-case；首批属性里没有连续大写，
  遇到时按单个大写字母逐个转换，结果仍可读。

| 标签 | 内容 |
|---|---|
| `@return` | CSS 属性名 |

<a id="f-classnamefor"></a>
### `classNameFor(declarations: List<StyleDeclaration>): String`

**internal** · 函数

由声明集合算出稳定类名。

- **关键设计点**：
  - 用 FNV-1a 32 位哈希，跨平台稳定，不依赖 Kotlin 的 `hashCode`
  - 哈希输入是「属性:值」按声明顺序拼接的文本，顺序不同即不同类
  - 前缀 `c-` 保证类名以字母开头，符合 CSS 标识符规则

| 标签 | 内容 |
|---|---|
| `@param declarations` | 按源码顺序排列的声明 |
| `@return` | 形如 `c-1a2b3c4d` 的类名 |
