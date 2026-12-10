---
name: thestar-code-style
description: >-
  the-star 仓库通用代码风格规范：注释（KDoc）、命名、编码与测试约定。
  在本项目任何模块新增或修改代码前加载；适用于所有模块，不只限于响应式模块。
---

# the-star 代码风格规范

## 适用范围

本规范适用于整个 the-star 仓库的**所有模块、所有源集**：`core/reactive`、`example/*` 以及后续新增模块。
它不是响应式模块的专属约定，新模块和旧代码的改动都必须按此规范执行。

> 模块路径统一写成目录形式（如 `core/reactive`、`example/clock`）。用户或外部文档用点号写法的模块名
> （如 `core.reactive`）按同一含义理解，落到仓库路径时换成 `/`，落到 Gradle 任务路径时换成 `:`。
如果与其他模块的既有写法冲突，以本规范为准，并在改动时顺手补齐同文件内的注释。

## 1. 语言约定

- **注释（含 KDoc）用中文**；标识符、字符串字面量、异常 message、日志文本、测试输出一律用英文。
- 代码中只允许注释出现中文。异常信息、log 信息、UI 文案中混入中文都视为违规。
- 错误信息要说明“哪个对象出了什么问题、期望是什么”，不要只写 `error`：
  `"Circular dependency detected: MemoNode cannot depend on itself directly or indirectly"`。

## 2. 注释规范（文档生成依赖它）

所有类、接口、对象、属性、方法、函数——包括 `internal` 与 `private` 声明——都必须有 KDoc 注释。
文档插件会直接读取这些注释生成 API 文档，缺注释视为未完成。

不同声明类型的侧重点：

| 声明 | 注释重点 |
|------|----------|
| 类 / 接口 / 对象 | 它描述了什么数据类型或图结构、承担什么职责、与哪些类型协作 |
| 属性 | 这个属性存什么、由谁读写、变化会影响什么 |
| 方法 / 函数 | 先用一句话说明逻辑，再用“关键设计点”列出为什么这样实现、边界条件、异常路径 |

书写要求：

- 引用其他声明一律使用 `[Symbol]` 语法，例如 `[ObservedNode.read]`、`[scheduleFlush]`、`[TrackingContext.pendingEffects]`。
- 构造器属性用类 KDoc 的 `@property`（公开/内部）或 `@param`（私有）补充说明。
- 标签顺序固定：`@param` → `@return` → `@throws` → `@see` → `@author lignting` → `@since 0.0.1`。
- 行内注释只解释“为什么”，不重复代码字面意思；例如 `// 快照并清空，执行期间可能有新 effect 加入`。
- 修改行为时必须同步修改注释，禁止保留过期注释。

模板：

```kotlin
/**
 * 派生节点，用纯函数从上游响应式值计算并缓存结果。
 *
 * 默认惰性求值；[eager] 为 true 时会在构造和上游变更时立即重算。
 *
 * 关键设计点：
 * - 通过 [ObservedNode.compute] 标记计算状态，重入读取会被识别为循环依赖
 * - 依赖登记通过 [cleanupSourcesSafety] 原子更新，异常时回滚
 *
 * @param eager 是否在上游变更时立即重算
 * @param callback 纯计算函数，内部读取的响应式值会被自动追踪
 * @author lignting
 * @since 0.0.1
 */
```

## 3. 编码风格

- 4 空格缩进；不留行尾空格；文件以换行结尾。
- 函数参数、构造参数、枚举项保留尾逗号（Kotlin 2.x 官方风格）。
- 公共 API 显式写返回类型；局部变量优先 `val`，确需重赋值才用 `var`。
- 单表达式函数用 `=`；包含 try/finally、提前 return 或多步逻辑时用块体。
- 可见性默认 `internal`；只有工厂函数、门面类型和调用方必须捕获的异常是 `public`。
- 命名：
  - 节点类型以 `Node` 结尾，基类以 `Basic` 开头；
  - 工厂函数用小驼峰（`signal`、`memo`、`effect`）；
  - 私有辅助函数用动词短语（`recompute`、`cleanupSources`、`scheduleFlush`）。
- 不写多余的 `this.`；内部成员直接调用。
- 泛型约束显式写出（如 `T : Any`），不要依赖类型推断的隐式约束。
- 一个文件只放一类关注点：节点模型、门面类型、调度、工具各自独立。
- import 逐条书写，不使用通配符；`kotlin.*` 默认导入不重复写。
- 不使用 `!!`；测试中构造延迟初始化场景时例外。
- 不引入非必要依赖；新增依赖前先确认标准库与现有依赖能否完成。
- 平台相关 API（`window`、`document` 等）只允许出现在对应平台源集，核心逻辑保持可移植。

## 4. API 设计约定

- 对外统一通过工厂函数创建实例，构造器保持 `internal`。
- `internal` 类型不得出现在 public 签名中；门面类型只做委托，不承载图逻辑。
- 调用方需要捕获的异常才设为 `public`，并在 KDoc 中写清 `@throws`。
- 不保留仅为兼容旧调用而存在的别名、桥接构造器或分叉实现；旧调用方按新 API 迁移。

## 5. 测试风格

- 一个公开能力一个测试文件，文件名与类名一致（如 `SignalTest.kt` / `SignalTest`）。
- 测试方法不再单独写 KDoc：测试类 KDoc 说明覆盖范围，反引号用例名说明单个用例，这是注释规范的唯一例外。
- 测试类顶部用 KDoc 列出覆盖范围；类内按分组使用固定横幅：

```kotlin
class MemoTest {

    // ========================================================================
    // 惰性求值（默认 eager = false）
    // ========================================================================

    @Test
    fun `memo is lazy - does not compute until first read`() {
        val count = signal(0)
        var computeCount = 0
        val derived = memo { computeCount++; count.value * 2 }
        assertEquals(0, computeCount)
        assertEquals(0, derived.value)
        assertEquals(1, computeCount)
    }
}
```

- 用例名用反引号英文短句，描述期望行为而不是实现细节。
- 断言统一 `assertEquals(期望, 实际)`；异常路径用 `assertFailsWith<T> { ... }` 并断言 message 关键片段。
- 异步调度测试统一写成 `= runTest {`，第一行 `resetSchedulerScope(this)`，写入后 `runCurrent()` 驱动微任务；
  不用 `delay` 赌时序（真实协程场景除外）。
- 需要观察内部结构时直接访问 `internal` 成员（`signal.node.observers`、`memo.basicNode`）；
  测试与主代码同包，不额外暴露测试 API。
- 每个用例自己创建、自己释放：结束前 dispose 本用例创建的 effect / memo / signal。
- 压力测试只断言正确性（不崩溃、无泄漏），不打印耗时、不做性能硬断言。
- 修缺陷先写能复现的失败用例，测试名描述“修复后的期望行为”。

执行测试：

```bash
./gradlew :core:reactive:jsBrowserTest   # 模块路径用 : 连接
```

## 6. 提交前 checklist

- [ ] 新增/修改的每个类、属性、方法都有中文 KDoc，并包含 `[Symbol]` 引用。
- [ ] 异常 message、日志、字符串字面量均为英文；中文只出现在注释里。
- [ ] 没有为兼容旧调用保留的别名、桥接构造器或第二套实现。
- [ ] `internal` 声明没有泄漏到 public API。
- [ ] 新逻辑有对应测试，用例名能说明期望行为。
- [ ] 异步测试调用 `resetSchedulerScope(this)`，并在结尾清理资源。
- [ ] `./gradlew :core:reactive:jsBrowserTest` 全绿。
