# core/styles 原理剖析

> 目标：读懂 `core/styles` 为什么能把 `style { padding = 4.px }` 在编译期变成一份 CSS，
> 以及哪些写法不在本期能力范围内。
> 上手代码见 [guide.md](guide.md)，逐个 API 见 [api.md](api.md)。

## 0. 问题总表

| 要解决的问题 | 本模块的答案 | 主要位置 |
|---|---|---|
| 让样式声明像 CSS，又能被编译期求值 | 属性赋值 + `StyleScope` 的 8 个 `var` 属性 + `Length` / `Color` 值类 | [StyleScope.kt](api/StyleScope.md)、[Length.kt](api/Length.md)、[Color.kt](api/Color.md) |
| 把声明从 IR 里识别出来 | 按完全限定名与 `correspondingPropertySymbol` 识别 setter；fold helper 递归展开 | [IrFolding.kt](api/IrFolding.md) |
| 支持 inline / 扩展函数 / 值类三种封装 | 参数环境递归绑定、单构造参数值类解包 | [IrFolding.kt](api/IrFolding.md) |
| 运行期没有 `style {}` 与 setter 调用 | 调用点整体替换为类名字符串常量，清空 lambda 体 | [StyleIrGenerationExtension.kt](api/StyleIrGenerationExtension.md) |
| 未引用的块不进 CSS | 局部引用分析：未读 `val` 与丢弃语句不写规则 | [StylePruning.kt](api/StylePruning.md) |
| 两次构建产物逐字节一致 | 内容哈希类名、规则按类名排序、声明保持源码顺序、覆盖写文件 | [StyleDeclaration.kt](api/StyleDeclaration.md)、[StyleIrGenerationExtension.kt](api/StyleIrGenerationExtension.md) |
| 构建侧拿到 CSS 与错误位置 | `outputDir` 插件参数、`file:line` 错误信息、三类不可折叠原因 | [StylePluginRegistrar.kt](api/StylePluginRegistrar.md)、[IrFolding.kt](api/IrFolding.md) |

## 1. 声明 DSL 与值类型如何对齐

**要解决什么**：用户写 `padding = 4.px`，既要像 CSS，又要让编译器插件在 IR 里识别并折叠，
同时属性类型要能接住 P3 的动态值。

**代码位置**：[StyleScope.kt](api/StyleScope.md)、[Length.kt](api/Length.md)、
[Color.kt](api/Color.md)、[Style.kt](api/Style.md)。

**机制拆解**：

- `StyleScope` 是 `style {}` 的接收者，8 个 `var` 属性类型都是 `Value<Length>` 或
  `Value<Color>`；属性 setter 是插件识别的入口。
- `Length` / `Color` 是只保存 CSS 文本的 value class，同时实现 `Value<T>`；
  `4.px`、`50.percent`、`Color("#333333")` 都是普通 Kotlin 表达式，稍后由 IR 求值器折叠。
- 没有插件时 `get` / `set` 都走 `unsupported()` 抛 `IllegalStateException`，不静默降级。
- `style()` 在 IR 替换前返回 `Style`（value class，包一个空格分隔的类名串）；
  `className` 与 `classes()` 是句柄上唯一的读取方式。

```kotlin
var padding: Value<Length>
    get() = unsupported()
    set(value) = unsupported()
```

**边界与失败路径**：值类型只做文本序列化，不解析颜色空间、不做单位换算；属性表本期只有 8 个，
条件、层与动态 `signal` 不在 P1。未启用插件调用 `style {}` 会在运行时抛异常。

**为什么这样设计**：属性赋值是最接近 CSS 的写法；把值类型同时当作常量与响应式值，
P3 接动态值时不需要第二套声明语法。

## 2. IR 识别与折叠

**要解决什么**：从 `style {}` 的 lambda 体里取出属性赋值，并把 inline 函数、扩展函数、
值类这三种封装展开成同一组 CSS 声明。

**代码位置**：[IrFolding.kt](api/IrFolding.md) 的 `foldStyleBlock`、`expandHelper`、`foldValue`。

**机制拆解**：

1. `foldStyleBlock` 取 `style {}` 的第一个参数（lambda `IrFunctionExpression`），
   逐条处理块体语句。
2. 属性赋值语句是 `IrCall`：通过 `correspondingPropertySymbol` 取属性名，并确认属性属于
   `StyleScope`；右值按参数位置取出。
3. 右值求值 `foldValue` 依次识别：
   - `IrConst`：直接取文本；
   - `IrGetValue`：若绑定在当前参数环境（helper 实参）中，回到调用方环境继续求值；
   - `IrConstructorCall`：只接受 `Color` / `Length` 白名单构造器；
   - `IrCall`：识别 `px` / `percent` 单位 getter，以及值类单构造参数属性解包；
   - `IrTypeOperatorCall`：剥掉编译器插入的类型转换。
4. helper 调用在语句位置用 `expandHelper` 读取 `owner.body` 的块体语句，
   把 helper 的普通值参数绑定到调用点实参，递归折叠；`activeFunctions` 检测递归。
5. 折叠出的值统一经过 `validateCssValue`，拒绝 `;`、`{`、`}`、换行与注释符。

```mermaid
flowchart LR
    A["style { ... } 调用"] --> B["foldStyleBlock"]
    B --> C{"语句形态"}
    C -->|"StyleScope 属性 setter"| D["foldValue 求值右值"]
    C -->|"helper 调用"| E["expandHelper 绑定参数并递归"]
    E --> B
    D --> F["StyleDeclaration"]
    F --> G["validateCssValue"]
```

**边界与失败路径**：不可折叠的右值按三类报错并带 `file:line`：变量、函数返回值、
非白名单值类型；helper 函数体必须是块体且语句只能是 setter 或 helper 调用；递归 helper、
缺少 body 的依赖 helper、非 `StyleScope` 属性 setter 都会显式失败：
`Style folding failed at <file>:<line>: ...`。未引用块跳过折叠，不报错也不产出规则。

**为什么这样设计**：识别以符号完全限定名与属性符号为准，不靠函数名截字符串；helper 展开在
IR 生成期完成，调用点的 lambda 体随后被整体替换掉，不需要运行期求值器。

## 3. 零残留替换

**要解决什么**：产物 JS 里不能留下 `style(` 调用或 setter 调用。

**代码位置**：[StyleIrGenerationExtension.kt](api/StyleIrGenerationExtension.md) 的 `visitCall`
与 `styleConstant`，以及 [IrFolding.kt](api/IrFolding.md) 中清空 lambda 体的逻辑。

**机制拆解**：

- `IrTransformer.visitCall` 先递归处理子表达式，再判断被调函数完全限定名是否为
  `org.lignting.thestar.styles.style`。
- 是：折叠声明、算类名、记入规则表；随后返回
  `IrConstImpl.string(startOffset, endOffset, original.type, className)`。
- `Style` 是 value class，IR 类型不变、底层值是 `String`，字符串常量可以合法占据该位置；
  Kotlin/JS 后端会把它内联成字面量。
- `foldStyleBlock` 折叠完成后清空 `style {}` lambda 的语句表，保证 lambda 体不随产物留下。

**边界与失败路径**：Kotlin 2.2 的 IR 构造调用 API 是 internal 的，不能新建 `Style("hash")` 构造调用，
所以用字符串常量直接替换；`IrElement.replaceWith` 也不存在，替换必须通过 `IrTransformer` 返回值。
同一文件多个 `style {}` 各产一条规则；类名相同的声明按内容哈希覆盖为同一份（相同内容）。

**为什么这样设计**：既然类名在编译期已经确定，就把运行期降到「只拿一个字符串」；
value class 的底层表示让这种替换不需要额外分配。

## 4. 未引用块剪枝

**要解决什么**：`val unused = style { ... }` 这种没人用的块不应该进入最终 CSS，
否则产物里会堆着不会被任何元素使用的类。

**代码位置**：[StylePruning.kt](api/StylePruning.md) 的 `findUnusedStyleCalls`。

**机制拆解**：

- 第一遍 visitor 收集整个模块里所有 `IrGetValue` 的符号（局部变量/参数被读取即算引用）。
- 第二遍 visitor 判断每个 `style {}` 调用的使用位置：
  - 作为块体中不是最后一条的表达式语句，或 Unit 函数里的最后一条表达式语句——被丢弃；
  - `style {}` 作为裸语句时 IR 会包一层 `IrTypeOperatorCall`（如转 Unit 的强制转换），
    `asStyleEntryCall` / `asStyleCall` 会剥掉这层；
  - 局部 `val` 的初始化器是 `style {}` 且变量符号不在已读集合里——未引用。
- 命中未引用集合的调用在 `StyleIrGenerationExtension` 里仍替换成类名常量，
  但**不**折叠声明、不写入 CSS。

```kotlin
val pruned = style { margin = 99.px } // 不进入 styles.css
style { margin = 77.px }               // 作为丢弃表达式，同样不进入
```

**边界与失败路径**：只做局部变量与块体语句分析；跨声明的顶层属性、跨函数返回、跨模块引用图
留给 P4。赋给未读局部 `val` 之外的其他使用（传参、返回、复合表达式）保守地视为已引用。
未引用块不折叠，所以块内的不可折叠表达式不会让编译失败，也不会产出规则。

**为什么这样设计**：P1 还没有元素绑定可以消费 `Style` 句柄；若要求「被元素消费才算引用」，
demo 无法产出任何 CSS。因此把「读取句柄」作为引用，同时用 P4 的完整引用图接走剩余场景。

## 5. 确定性产物与错误治理

**要解决什么**：同一源码两次构建产物必须逐字节一致；折叠失败要能定位到文件和行号。

**代码位置**：[StyleDeclaration.kt](api/StyleDeclaration.md)、
[StyleIrGenerationExtension.kt](api/StyleIrGenerationExtension.md)、[IrFolding.kt](api/IrFolding.md)。

**机制拆解**：

- 一条声明的文本是 `property:value`；类名由声明顺序拼接后做 FNV-1a 32 位哈希，
  32 位输出不足时按 8 位十六进制补齐，前缀 `c-`。
- `rules` 用 `sortedMapOf` 收集，`renderCss` 再按类名排序；同一条规则内声明保持源码顺序。
- 每次编译覆盖写 `<outputDir>/styles.css`，空规则时写空文件；不读取旧产物，避免把旧规则带回来。
- 错误信息统一经 `failAt` 拼成 `Style folding failed at <file>:<line>: <原因>`；
  `Color` / `Length` 文本在写进 CSS 前拒绝能截断规则的字符。

**边界与失败路径**：类名碰撞没有检测，不同声明理论上可能得到同一类名；demo 把产物目录登记到
`compileKotlinJs` 的输出，构建缓存命中时可以恢复 `styles.css`，但插件本身仍不提供 Gradle 接线，
dev / prod 编译共享同一目录的并发覆盖与增量编译丢规则风险留给后续 Gradle 插件阶段收口。
demo 的 `verifyStyles` 任务通过读取固定产物路径与 `style(` 零残留检查守住当前回归。

**为什么这样设计**：类名必须在编译期确定并按内容哈希，跨模块合并时才能按类名去重；
排序与覆盖写是不引入额外索引的最直接的确定性来源。

## 6. 一次操作的完整链路

```mermaid
sequenceDiagram
    participant Src as Main.kt
    participant IR as Kotlin IR 生成阶段
    participant Prune as StylePruning
    participant Fold as IrFolding
    participant Gen as StyleIrGenerationExtension
    participant Out as styles.css / JS
    Src->>IR: style { padding = 4.px }
    IR->>Prune: findUnusedStyleCalls(module)
    Prune-->>Gen: unused style calls
    IR->>Gen: visitCall(style call)
    Gen->>Fold: foldStyleBlock(call, file)
    Fold-->>Gen: declarations
    Gen->>Gen: classNameFor(declarations)
    Gen->>Out: 收集规则
    Gen-->>IR: 替换为字符串常量
    IR->>Out: Kotlin/JS 产物（0 个 style 调用）
    Gen->>Out: 写 styles.css
```

**完整链路**：源码里的 `style {}` 先由插件在 IR 生成阶段判断是否被引用；被引用的块走
`foldStyleBlock` → `foldValue` / `expandHelper` → `validateCssValue` → `classNameFor`，
收集到规则表后替换调用点；最后按类名排序写 CSS。未被引用的块只替换调用点，不进入规则表。
这一切发生在 Kotlin/JS 后端与 webpack 之前，产物里不会残留 `style(`。

## 7. 设计取舍与已知限制

| 取舍 / 限制 | 表现 | 后果 |
|---|---|---|
| 依赖 Kotlin IR 非稳定 API | 插件使用 `IrTransformer`、`IrFileEntry`、`IrClass.isValue` 等 | 升级 Kotlin 必须重新验证插件与 IR 形状 |
| 只折叠块体语句形态的 helper | inline / 扩展函数体内只能是 setter 或嵌套 helper | helper 里写局部变量、条件分支会编译失败 |
| 值类只支持单构造参数同名属性 | `value class Spacing(val value: Length)` 可解包 | 多参数、属性名不匹配的值类报错 |
| 剪枝只看局部引用 | 跨声明、跨函数、跨模块不剪 | 无用顶层属性/模块仍可能产出 CSS，P4 用引用图补齐 |
| 无插件即失败 | 运行期 `style {}` 抛 `IllegalStateException` | 不存在静默降级的运行期 CSS 生成 |
| helper 定义保留在开发产物 | 调用点消失，但顶层 helper 函数体可能仍在 dev JS 中 | 运行期不会执行它们；生产 DCE 可能移除，后续由编译产物清理收口 |
| CSS 值白名单校验 | 拒绝 `;{}`、换行与注释符 | 不能用这些字符写值；CSS 颜色文本本来也不需要 |
| 产物目录靠 demo 手写登记输出 | `compileKotlinJs` 的输出包含 `build/style`，缓存可恢复 | 插件本身不带 Gradle 接线；增量/并行构建与共享目录仍依赖宿主配置 |
| 类名 32 位哈希无碰撞检测 | 碰撞时后者覆盖前者 | 概率很低但未消除；改类名算法属于契约变更 |
| 只做 P1 单模块常量 | 无条件、无层、无分桶、无动态值 | 条件与层属 P2，动态值属 P3，跨模块装配属 P4 |
