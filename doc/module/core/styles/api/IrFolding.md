# API · IrFolding.kt

> **来源**：`core/styles/compile/src/main/kotlin/org/lignting/thestar/styles/compile/IrFolding.kt` 的 KDoc 提取。
> 本文件是人工摘录，**改源码注释时必须同步本文件**；条目不得新增源码里没有的结论。
> [返回 API 速览](../api.md) · [原理剖析](../architecture.md) · [快速上手](../guide.md)

---

## 识别锚点常量

<a id="p-style_entry_fq"></a>
### `const val STYLE_ENTRY_FQ: String`

**internal** · 顶层属性

`style {}` 入口的完全限定名；识别规则以它为准。

<a id="p-style_scope_fq"></a>
### `const val STYLE_SCOPE_FQ: String`

**private** · 顶层属性

样式属性接收者的完全限定名；只有它的属性 setter 能成为 CSS 声明。

<a id="p-px_getter_fq"></a>
### `const val PX_GETTER_FQ: String`

**private** · 顶层属性

`4.px` 这类单位扩展属性的 getter 完全限定名。

<a id="p-percent_getter_fq"></a>
### `const val PERCENT_GETTER_FQ: String`

**private** · 顶层属性

`50.percent` 这类单位扩展属性的 getter 完全限定名。

<a id="p-color_class_fq"></a>
### `const val COLOR_CLASS_FQ: String`

**private** · 顶层属性

颜色构造器的完全限定名。

<a id="p-length_class_fq"></a>
### `const val LENGTH_CLASS_FQ: String`

**private** · 顶层属性

长度构造器的完全限定名。

<a id="p-unsafe_css_value_chars"></a>
### `const val UNSAFE_CSS_VALUE_CHARS: String`

**private** · 顶层属性

会截断或伪造生成 CSS 规则的值字符。

## 参数环境

<a id="t-foldbinding"></a>
### `class FoldBinding`

**internal** · 类

helper 函数参数在调用点的绑定：右值表达式连同它的源文件与求值环境一起保存。

- **关键设计点**：参数表达式必须在调用方的环境里求值，不能拿被调函数的环境去解读，
  否则嵌套 helper 会把调用方的变量读错。

| 标签 | 内容 |
|---|---|
| `@property expression` | 调用点传入的实参表达式 |
| `@property file` | 实参所在的源文件，用于错误定位 |
| `@property environment` | 实参求值时应使用的调用方参数环境 |
| `@author` | lignting |
| `@since` | 0.0.1 |

<a id="m-foldbinding-expression"></a>
#### `FoldBinding.expression: IrExpression`

**internal** · 属性

调用点传入的实参表达式。

<a id="m-foldbinding-file"></a>
#### `FoldBinding.file: IrFile?`

**internal** · 属性

实参所在的源文件，用于错误定位。

<a id="m-foldbinding-environment"></a>
#### `FoldBinding.environment: FoldEnvironment?`

**internal** · 属性

实参求值时应使用的调用方参数环境。

<a id="t-foldenvironment"></a>
### `class FoldEnvironment`

**internal** · 类

一层函数参数绑定表。

| 标签 | 内容 |
|---|---|
| `@param bindings` | 参数符号到调用点实参的映射 |
| `@author` | lignting |
| `@since` | 0.0.1 |

<a id="m-foldenvironment-resolve"></a>
#### `FoldEnvironment.resolve(symbol): FoldBinding?`

**internal** · 方法

查找参数绑定。

| 标签 | 内容 |
|---|---|
| `@param symbol` | 被读取的参数符号 |
| `@return` | 对应绑定；不是当前层参数时返回 null |

## 折叠入口与语句

<a id="f-foldstyleblock"></a>
### `foldStyleBlock(call: IrCall, file: IrFile?): List<StyleDeclaration>`

**internal** · 函数

把一个 `style {}` 调用折叠成 CSS 声明列表。

- **关键设计点**：
  - 块内只接受 `StyleScope` 属性赋值与声明封装 helper 调用；其他语句显式失败
  - `style {}` 的 lambda 体在折叠后整体清空，调用点由扩展替换为类名常量

| 标签 | 内容 |
|---|---|
| `@param call` | `style {}` 调用表达式 |
| `@param file` | 调用点所在源文件 |
| `@return` | 按源码顺序排列的声明 |
| `@throws IllegalStateException` | 块内出现不可折叠的语句或右值时 |
| `@author` | lignting |
| `@since` | 0.0.1 |

<a id="f-blockstatements"></a>
### `blockStatements(function, file, label): List<IrStatement>`

**private** · 函数

取出函数体的语句列表。

| 标签 | 内容 |
|---|---|
| `@param function` | 待读取函数 |
| `@param file` | 错误定位使用的源文件 |
| `@param label` | 错误信息里的函数称呼 |
| `@return` | 函数体语句 |
| `@throws IllegalStateException` | 函数体不是块体时 |

<a id="f-foldstatements"></a>
### `foldStatements(statements, file, environment, activeFunctions): List<StyleDeclaration>`

**private** · 函数

按顺序折叠一组语句。

| 标签 | 内容 |
|---|---|
| `@param statements` | 待折叠语句 |
| `@param file` | 这些语句所在的源文件 |
| `@param environment` | 当前参数环境 |
| `@param activeFunctions` | 正在展开的 helper 链，用于检测递归 |
| `@return` | 折叠出的声明 |

<a id="f-foldstatement"></a>
### `foldStatement(statement, file, environment, activeFunctions): List<StyleDeclaration>`

**private** · 函数

折叠单条语句：StyleScope 属性赋值产出声明，helper 调用递归展开函数体。

- **关键设计点**：
  - setter 的真实名字是 `<set-padding>`，属性名必须从 `correspondingPropertySymbol` 取
  - 只认 `StyleScope` 的属性，避免把其他类型的 setter 误当 CSS 声明

| 标签 | 内容 |
|---|---|
| `@param statement` | `style {}` 或 helper 体内的一条语句 |
| `@param file` | 语句所在的源文件 |
| `@param environment` | 当前参数环境 |
| `@param activeFunctions` | 正在展开的 helper 链 |
| `@return` | 折叠出的声明 |
| `@throws IllegalStateException` | 语句不是可折叠的属性赋值或 helper 调用时 |

<a id="f-isstylescopeproperty"></a>
### `IrProperty.isStyleScopeProperty(): Boolean`

**private** · 扩展函数

判断属性是否声明在 `StyleScope` 上。

| 标签 | 内容 |
|---|---|
| `@return` | 属性所属类是 `StyleScope` 时为 true |

<a id="f-valueargument"></a>
### `IrCall.valueArgument(): IrExpression?`

**private** · 扩展函数

取属性 setter 调用的值参数。

| 标签 | 内容 |
|---|---|
| `@return` | 值实参；调用缺少值参数时为 null |

<a id="f-expandhelper"></a>
### `expandHelper(call, file, environment, activeFunctions): List<StyleDeclaration>`

**private** · 函数

展开 helper 调用：把被调函数体按调用点参数绑定重新折叠。

- **关键设计点**：
  - 被调函数体可来自同模块任意文件，错误定位使用函数所在文件
  - 值参数绑定到调用点实参表达式，实参保留调用方环境
  - 递归 helper 显式失败，不无限展开

| 标签 | 内容 |
|---|---|
| `@param call` | helper 调用表达式 |
| `@param file` | 调用点所在源文件 |
| `@param environment` | 调用方参数环境 |
| `@param activeFunctions` | 正在展开的 helper 链 |
| `@return` | helper 体内折叠出的声明 |
| `@throws IllegalStateException` | helper 无函数体、缺实参、递归或函数体形态不支持时 |

## 右值求值

<a id="f-foldvalue"></a>
### `foldValue(expression, file, environment, property): String`

**internal** · 函数

把右值折叠成 CSS 文本。

- **关键设计点**：失败按「变量 / 函数返回值 / 非白名单类型」给出不同原因，
  每条错误都带声明名与源位置。

| 标签 | 内容 |
|---|---|
| `@param expression` | 属性赋值的右值或 helper 参数实参 |
| `@param file` | 表达式所在源文件 |
| `@param environment` | 当前参数环境 |
| `@param property` | 当前正在折叠的声明名，仅用于错误信息 |
| `@return` | CSS 值文本 |
| `@throws IllegalStateException` | 右值不是已知的可折叠形态时 |

<a id="f-foldconstructor"></a>
### `foldConstructor(call, file, environment, property): String`

**private** · 函数

折叠 `Color("#333")` / `Length("4px")` 这类白名单构造器。

| 标签 | 内容 |
|---|---|
| `@param call` | 构造调用 |
| `@param file` | 表达式所在源文件 |
| `@param environment` | 当前参数环境 |
| `@param property` | 声明名，仅用于错误信息 |
| `@return` | CSS 值文本 |
| `@throws IllegalStateException` | 构造器不属于白名单或参数不可折叠时 |

<a id="f-foldcall"></a>
### `foldCall(call, file, environment, property): String`

**private** · 函数

折叠单位 getter 与值类属性读取。

- **关键设计点**：
  - `4.px` / `50.percent` 的接收者先按统一规则折叠，再拼单位
  - 用户值类 `Spacing(4.px).value` 通过构造器与其单属性解包，不产生运行时构造

| 标签 | 内容 |
|---|---|
| `@param call` | getter 调用 |
| `@param file` | 表达式所在源文件 |
| `@param environment` | 当前参数环境 |
| `@param property` | 声明名，仅用于错误信息 |
| `@return` | CSS 值文本 |
| `@throws IllegalStateException` | getter 不受支持或接收者不可折叠时 |

<a id="f-receiverexpression"></a>
### `IrCall.receiverExpression(): IrExpression?`

**private** · 扩展函数

取调用表达式的接收者实参：优先扩展接收者，其次成员派发接收者。

- **关键设计点**：Kotlin 2.2 已废弃旧的 `dispatchReceiver` / `extensionReceiver` 属性，
  改为通过函数参数表里的参数种类找到对应实参槽位。

| 标签 | 内容 |
|---|---|
| `@return` | 接收者表达式；调用没有接收者时为 null |

<a id="f-foldunitvalue"></a>
### `foldUnitValue(call, file, environment, property, unit): String`

**private** · 函数

折叠 `4.px` / `50.percent` 这类单位 getter。

| 标签 | 内容 |
|---|---|
| `@param call` | 单位 getter 调用 |
| `@param file` | 表达式所在源文件 |
| `@param environment` | 当前参数环境 |
| `@param property` | 声明名，仅用于错误信息 |
| `@param unit` | 追加的 CSS 单位 |
| `@return` | 形如 `4px` / `50%` 的文本 |
| `@throws IllegalStateException` | getter 没有接收者或接收者不可折叠时 |

<a id="f-foldpropertygetter"></a>
### `foldPropertyGetter(call, file, environment, property): String`

**private** · 函数

折叠属性 getter：只支持值类的解包与 `Color` / `Length` 的自身读取。

| 标签 | 内容 |
|---|---|
| `@param call` | getter 调用 |
| `@param file` | 表达式所在源文件 |
| `@param environment` | 当前参数环境 |
| `@param property` | 声明名，仅用于错误信息 |
| `@return` | CSS 值文本 |
| `@throws IllegalStateException` | getter 不是值类读取或接收者不可解包时 |

<a id="f-foldvalueclassproperty"></a>
### `foldValueClassProperty(call, propertyOwner, ownerClass, receiver, file, environment, property): String`

**private** · 函数

解包值类构造并取出其单属性。

- **关键设计点**：
  - `Color` / `Length` 的 `value` 自身读取直接折叠构造器
  - 其他值类只支持单构造参数且属性名与参数名一致的形态，避免猜测映射

| 标签 | 内容 |
|---|---|
| `@param call` | 值类属性 getter 调用 |
| `@param propertyOwner` | 被读取的属性 |
| `@param ownerClass` | 属性所属值类 |
| `@param receiver` | getter 接收者 |
| `@param file` | getter 所在源文件 |
| `@param environment` | 当前参数环境 |
| `@param property` | 声明名，仅用于错误信息 |
| `@return` | 解包后的 CSS 值文本 |
| `@throws IllegalStateException` | 接收者不是值类构造调用或值类形态不受支持时 |

<a id="f-validatecssvalue"></a>
### `validateCssValue(value, property, node, file)`

**private** · 函数

校验折叠出的 CSS 值不会截断或伪造规则。

- **关键设计点**：分号、花括号与换行能结束当前声明或规则，注释符能吞掉后续规则；
  这些字符一律拒绝，错误信息不回显导致注入的完整值以外的额外上下文。

| 标签 | 内容 |
|---|---|
| `@param value` | 折叠出的 CSS 值 |
| `@param property` | 声明名，仅用于错误信息 |
| `@param node` | 出错节点，用于定位 |
| `@param file` | 出错节点所在源文件 |
| `@throws IllegalStateException` | 值包含破坏 CSS 结构的字符或为空时 |

<a id="f-failat"></a>
### `failAt(file: IrFile?, offset: Int, message: String): Nothing`

**internal** · 函数

构造带源位置的折叠错误。

| 标签 | 内容 |
|---|---|
| `@param file` | 出错节点所在源文件，未知时为 null |
| `@param offset` | 源文件内偏移 |
| `@param message` | 具体失败原因 |
| `@return` | 永不返回 |
| `@throws IllegalStateException` | 始终抛出 |
