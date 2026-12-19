# API · StylePruning.kt

> **来源**：`core/styles/compile/src/main/kotlin/org/lignting/thestar/styles/compile/StylePruning.kt` 的 KDoc 提取。
> 本文件是人工摘录，**改源码注释时必须同步本文件**；条目不得新增源码里没有的结论。
> [返回 API 速览](../api.md) · [原理剖析](../architecture.md) · [快速上手](../guide.md)

---

<a id="f-findunusedstylecalls"></a>
### `findUnusedStyleCalls(moduleFragment: IrModuleFragment): Set<IrCall>`

**internal** · 函数

找出运行时不会使用的 `style {}` 调用，供插件跳过 CSS 产出。

引用判据（Q1）：
- 句柄被读取、传参、返回或作为其他表达式的一部分使用时算引用
- 只赋给从未读取的局部 `val`、或作为被丢弃的表达式语句时不算引用

- **关键设计点**：
  - 只做局部变量与块体语句的使用分析；跨声明、跨模块的引用图留给 P4
  - 必须区分函数返回值是否被丢弃：Unit 函数的最后一条语句同样不进入产物
  - 返回值交给调用方后由 P4 的引用图结算，这里保守地不剪

| 标签 | 内容 |
|---|---|
| `@param moduleFragment` | 当前编译单元 |
| `@return` | 结果不会被使用的 `style {}` 调用集合 |
| `@author` | lignting |
| `@since` | 0.0.1 |

<a id="f-isstyleentry"></a>
### `IrCall.isStyleEntry(): Boolean`

**private** · 扩展函数

判断调用是否是 `style {}` 入口。

| 标签 | 内容 |
|---|---|
| `@return` | 被调函数完全限定名等于 [STYLE_ENTRY_FQ](IrFolding.md#p-style_entry_fq) 时为 true |

<a id="f-asstyleentrycall"></a>
### `IrExpression.asStyleEntryCall(): IrCall?`

**private** · 扩展函数

剥掉丢弃表达式时编译器包上的类型转换，取出其中的 `style {}` 调用。

- **关键设计点**：`style {}` 作为语句时 IR 会包一层类型转换（如转 Unit 的强制转换），
  不剥掉这一层就会把被丢弃的块误判成已引用。

| 标签 | 内容 |
|---|---|
| `@return` | 剥去类型转换后命中的 `style {}` 调用；不是 `style {}` 时为 null |

<a id="f-asstylecall"></a>
### `IrStatement.asStyleCall(): IrCall?`

**private** · 扩展函数

把语句转换成表达式后寻找被丢弃的 `style {}` 调用。

| 标签 | 内容 |
|---|---|
| `@return` | 命中的 `style {}` 调用；不是 `style {}` 语句时为 null |
