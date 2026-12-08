# API · index.kt

> **来源**：`core.reactive/src/jsMain/kotlin/org/lignting/thestar/reactive/index.kt` 的 KDoc 提取。
> 本文件是人工摘录，**改源码注释时必须同步本文件**；条目不得新增源码里没有的结论。
> [返回 API 速览](../api.md) · [原理剖析](../architecture.md) · [快速上手](../guide.md)

模块唯一公开入口：五个顶层工厂函数，负责「参数 → 节点 → 门面」的组装，不含图算法。
用法示例见 [API 速览 · 工厂函数](../api.md#工厂函数indexkt)。

---

<a id="f-signal"></a>
### `signal(data: T): Signal<T>`

**公开** · 工厂函数

创建一个可写信号。

- **关键设计点**：[Signal](types.md#t-signal) 只做门面委托，值的存储与依赖追踪由 [SignalNode](core.md#t-signalnode) 承担。

| 标签 | 内容 |
|---|---|
| `@param data` | 信号初始值 |
| `@return` | 可写信号门面 |
| `@see` | [Signal](types.md#t-signal) |
| `@since` | 0.0.1 |

---

<a id="f-memo"></a>
### `memo(eager: Boolean = false, callback: () -> T): Memo<T>`

**公开** · 工厂函数

创建一个派生值。

- **关键设计点**：
  - 默认惰性求值，只有被读取且依赖已过期时才执行 [callback]；
  - `eager = true` 时在构造和上游变更时立即重算。

| 标签 | 内容 |
|---|---|
| `@param eager` | 是否在上游变更时立即重算 |
| `@param callback` | 纯计算函数，内部读取的响应式值会被自动追踪 |
| `@return` | 派生值门面 |
| `@see` | [Memo](types.md#t-memo) |
| `@since` | 0.0.1 |

---

<a id="f-effect"></a>
### `effect(callback: () -> Unit): Effect`

**公开** · 工厂函数

创建副作用。

- **关键设计点**：
  - 创建时同步执行一次 [callback]，完成首轮依赖收集；
  - 初次执行异常会记录日志后吞掉，保证调用方仍能拿到 [Effect](types.md#t-effect) 句柄；
  - 后续执行由调度器在微任务中批量触发。

| 标签 | 内容 |
|---|---|
| `@param callback` | 副作用逻辑，内部读取的响应式值会被自动追踪 |
| `@return` | 用于停止监听的副作用句柄 |
| `@see` | [Effect](types.md#t-effect) |
| `@since` | 0.0.1 |

> 异常被吞掉的直接后果是：首轮执行失败不会抛给调用方，只能从 `logger` 的日志里发现。
> 详见 [utils.md · logger](utils.md#p-logger)。

---

<a id="f-untrack"></a>
### `untrack(callback: () -> T): T`

**公开** · 函数

在不建立依赖的前提下执行一次读取。

- **关键设计点**：执行期间把当前观察者切换为 [emptyObserver](core.md#p-emptyobserver)，
  内部对信号/Memo 的读取不会登记到外层观察者上。

| 标签 | 内容 |
|---|---|
| `@param callback` | 需要跳过依赖追踪的逻辑 |
| `@return` | `callback` 的返回值 |
| `@since` | 0.0.1 |

> 实现落在 [changeCurrentObserver](core.md#f-changecurrentobserver)，见 [原理 · 第 1 节](../architecture.md#1-全局追踪上下文依赖收集的锚点)。

---

<a id="f-batch"></a>
### `batch(callback: () -> Unit)`

**公开** · 函数

在同一个批次中执行多次写入。

- **关键设计点**：
  - 用 [TrackingContext.batchDepth](core.md#m-trackingcontext-batchdepth) 记录嵌套层级；
  - 批次内只标记脏，不调度 effect；只有最外层结束时才触发一次 [scheduleFlush](scheduler.md#f-scheduleflush)；
  - 使用 `finally` 保证异常路径也能正确回退计数器。

| 标签 | 内容 |
|---|---|
| `@param callback` | 需要合并写入的代码块 |
| `@since` | 0.0.1 |

> `batch` 只推迟刷新，不回滚写入：回调中途抛异常时，已经发生的写入依然生效。

---

## 本文件符号

| 符号 | 类型 | 锚点 |
|---|---|---|
| `signal` | 顶层函数 | [f-signal](#f-signal) |
| `memo` | 顶层函数 | [f-memo](#f-memo) |
| `effect` | 顶层函数 | [f-effect](#f-effect) |
| `untrack` | 顶层函数 | [f-untrack](#f-untrack) |
| `batch` | 顶层函数 | [f-batch](#f-batch) |
