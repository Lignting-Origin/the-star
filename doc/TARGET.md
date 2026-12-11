# Target — the-star

> 本文档定义 the-star 的**目标状态**与**边界**：最终要做成什么样、模块怎么切、什么算做完。
> 它不描述当前实现细节——模块怎么用看各模块 README 与 `doc/module/<module>/`。
> 当模块设计与本文档冲突时，先改本文档，再改代码。

## 1. 一句话目标

让开发者只改几行 Gradle 配置，就能在 Kotlin 项目里直接开始写前端——响应式状态、样式、DOM、组件与构建链路全部由 the-star 提供并开箱可用。

“几行”是硬约束：新建一个可运行页面，不应该要求用户理解 Kotlin/JS 工具链、手工配置 CSS 产物，或自己对齐多个模块的版本。

最终交付物不是某个单一库，而是一套可被其他 Kotlin 项目直接消费的前端生态：模块可以单独使用，也可以由 `tools/start` 一次性装配。

## 2. 项目定位

| 维度 | 内容 |
|---|---|
| 框架类型 | Kotlin Multiplatform 前端生态 / 元框架 |
| 核心问题 | 前端开发要素被拆散在多套工具链、多种语言里；Kotlin 项目接入前端需要大量配置，运行时开销也难以控制 |
| 目标使用者 | 用 Kotlin 写后端或全栈、希望前端也留在同一语言与构建体系里的开发者 |
| 关键差异 | 编译期优先：样式在构建期变成 CSS；响应式用 signal 式运行时做细粒度更新；DSL 分层，为 SSR 与其他宿主留出空间 |

## 3. 模块地图

目标态至少包含以下五个模块，后续模块沿用同一套命名与分层规则扩展。运行时代码与构建期代码分开发布，避免用户被迫感知编译器插件的存在。

| 模块 | 角色 | 依赖 | 编译期插件 | 当前状态 |
|---|---|---|---|---|
| core/reactive | 响应式内核：值源、派生、副作用、批量刷新 | — | 无 | 已有可运行实现与文档 |
| core/styles | css-in-kotlin：`style {}` 定义 CSS 类，构建期产出 CSS | core/reactive | core/styles/compile（规划中） | 未开始 |
| core/ui | 原生 DOM 的 Kotlin DSL | core/reactive | 暂无，待评估 | 未开始 |
| core/design | 组件库：统一设计语言 + 可主题化组件 | core/ui、core/styles、core/reactive | 无 | 方向待定 |
| tools/start | Gradle 约定插件：配置 KMP/Kotlin-JS 并挂载各模块 | 构建期依赖全部模块 | — | 初步规划 |

命名规则：

- 编译器插件统一放在 `core/<module>/compile`，与对应的运行时模块分开发布。
- 插件承担该模块的编译期职责：`core/styles/compile` 做样式提取与 CSS 产出，是构建链路的一部分。`core/reactive` 不设编译插件，原因见 [废弃提案记录](abandoned-proposal/reactive-compile-plugin.md)。
- `tools/start` 是构建期入口，不属于 `core/*` 命名空间。

依赖关系：

```mermaid
graph BT
    RX["core/reactive"] --> UI["core/ui"]
    RX --> ST["core/styles"]
    UI --> DS["core/design"]
    ST --> DS
    RX --> DS
    ST -. 构建期插件 .-> STC["core/styles/compile"]
    TS["tools/start"] -. 装配 .-> RX
    TS -. 装配 .-> ST
    TS -. 装配 .-> UI
```

## 4. 各模块目标

### 4.1 core/reactive —— 响应式内核

目标状态：

- 提供 Signal（可写值源）、Memo（派生值）、Effect（副作用）与 batch / untrack 等控制流能力。
- 细粒度更新：一次写入只影响真正依赖它的计算与副作用，不重建整棵视图。
- 微任务批量刷新：同一事件循环内的多次写入合并成一次 flush。

实现路线是 signal 式运行时：“写 signal → 标记脏 → 调度 flush → 遍历依赖执行 effect”。曾评估用 IR 期插件把这条链路折叠成直接执行 effect 的代码（产物不含通用运行时），已于 2026-12-11 判定废弃——成立条件过窄、与合并刷新冲突、维护成本高于收益。评估过程、实测数据与六类不可特化的场景见 [废弃提案记录](abandoned-proposal/reactive-compile-plugin.md)。

约束：

- 不接受“看起来更快”：任何性能改动都必须有基准与回归测试支撑。
- 语义以现有 signal 式实现为准，不为性能改变更新时序或合并行为。

### 4.2 core/styles —— css-in-kotlin

目标状态：

- 用 `style { }` 定义一个 CSS 类，返回类型安全的类名句柄，供 core/ui 使用；写的是 Kotlin，不是字符串拼接。
- 构建结束时对全项目样式做归并（等价规则合并）与剪枝（未被引用的类与变量不进入产物），直接生成 `.css` 文件，不依赖运行时插入 `<style>`。
- 与响应式同步：取值可枚举的样式（枚举、常量）在编译期展开为固定规则；运行时才确定的非枚举值编译为 CSS 自定义属性，状态变化时只更新变量值，不重建规则。
- 依赖 core/reactive：动态值绑定到 signal，由响应式系统驱动变量更新。

可行性参考：[Kairos-test](https://github.com/loster12520/Kairos-test/)。它是验证过的最小 demo，不是最终 API 契约。

约束：

- 动态拼接类名会让静态剪枝失效，需要显式的保留标记（safelist），这条规则必须写进文档。
- 归并剪枝需要全项目视角，跨模块样式必须一起参与，不能各自为战。
- 开发模式下要能增量更新 CSS 产物，不能每次全量重扫。

### 4.3 core/ui —— DOM DSL

目标状态：

- 把原生 DOM API 封装成 Kotlin DSL：声明节点、属性、事件、子节点，而不是 `document.createElement`。
- 强制两层拆分：
  - `commonMain`：节点模型与 DSL，只依赖 core/reactive，不出现 `org.w3c.dom`、`kotlinx.browser` 等平台 API。
  - `jsMain`：把 commonMain 的节点树对接真实 DOM，负责创建、更新、销毁与事件绑定。
- 这样以后可以增加别的宿主实现——例如在 JVM 端把同一棵节点树渲染成 HTML 字符串做 SSR——commonMain 不需要改。
- 更新复用 core/reactive 的细粒度能力：节点属性绑定 signal 时只改变化的属性，不引入虚拟 DOM diff。
- 节点销毁时解绑依赖与事件，避免泄漏。

封装方式参考：[Kairos-test Node.kt](https://github.com/loster12520/Kairos-test/blob/dev/kairos-core/src/commonMain/kotlin/dev/kairos/render/Node.kt)。

### 4.4 core/design —— 组件库

定位：类似 antd 的组件层，建立在 core/ui、core/styles、core/reactive 之上，提供开箱即用的组件、统一设计语言与主题能力。

目前只立目标，不立方案：

- 默认主题可通过 CSS 变量整体替换，组件不写死颜色与间距。
- 组件可组合、可局部覆写样式，不鼓励 fork。
- 无障碍与键盘交互是默认要求，不是加分项。
- 只打包实际用到的组件，与 core/styles 的剪枝策略一致。

启动条件：core/ui 与 core/styles 的公开 API 稳定后再开始，在此之前不冻结组件 API。视觉语言、首批组件清单、是否提供 headless 层都待定。

### 4.5 tools/start —— 工程入口

定位：Gradle 插件。用户添加插件后自动完成：

- 应用 Kotlin Multiplatform 与 Kotlin/JS browser 目标；
- 对齐并添加 core/reactive / core/styles / core/ui / core/design 的依赖与版本；
- 挂载对应的编译器插件与 CSS 产出任务；
- 提供开发运行入口。

目标体验：新建项目 → 添加插件与少量依赖 → 一条命令跑起页面。

边界：

- 不隐藏 Gradle。约定只覆盖默认路径，生成的配置可读、可覆盖；复杂需求回到标准 Gradle 写法。
- 插件版本与核心模块版本一一对应，不做跨版本猜测。
- 目前仅初步规划：插件 ID、扩展 DSL、是否附带脚手架任务都未设计。

## 5. 技术选型与架构约束

| 维度 | 目标选择 | 说明 |
|---|---|---|
| 语言与平台 | Kotlin Multiplatform → Kotlin/JS (IR)，浏览器优先 | 复用 Kotlin 类型系统与工具链 |
| 渲染模式 | CSR 起步，为 SSR 预留 | commonMain / jsMain 分层是硬约束 |
| 状态管理 | 内置 core/reactive | 不把第三方状态库作为核心依赖 |
| 样式 | core/styles 编译期产出 CSS + CSS 变量承载动态值 | 不做运行时 CSS-in-JS |
| 组件 | core/design | 依赖 ui / styles / reactive |
| 构建 | Gradle + tools/start | 复用 Kotlin 工具链，不自研打包器与开发服务器 |
| 路由 | 未定 | 不属于首版五个模块 |
| 浏览器基线 | 现代浏览器，具体版本待定 | 不做旧浏览器兼容包袱 |

## 6. 功能边界

### In Scope（目标范围内）

- 五个模块，以及 `core/<module>/compile` 形式的构建期插件（当前仅 `core/styles/compile`）。
- 一套约定式 Gradle 配置，新项目只需少量声明即可运行。
- 构建期 CSS 归并/剪枝产物。
- 每个模块的完整文档（README、原理、上手、API）。
- example/* 示例工程，作为行为回归基线。

### Out of Scope（明确不做）

| 不做 | 原因 |
|---|---|
| 自研打包器、开发服务器、包管理器 | 复用 Gradle / Kotlin / Node 生态，避免重复造轮子 |
| 后端、数据库、鉴权、部署等全栈能力 | 交给 Kotlin 生态，框架只做前端 |
| 首版的 SSR 运行时与多宿主实现 | 只保留分层空间，不在这一版交付 |
| 运行时 CSS-in-JS 引擎 | 与“构建期产出 CSS”的目标冲突 |
| 与 React / Vue 组件的互操作层 | 首版不做，避免背上别人的运行时 |
| 低版本浏览器兼容与 polyfill | 目标用户使用现代浏览器 |

## 7. 验收标准

目标达成时，以下条件应同时满足：

- [ ] 新建 KMP 项目只应用 tools/start 并添加依赖，即可构建并运行页面，无需手写 Gradle 细节。
- [ ] 只用五个模块的公开 API 完成至少 3 个典型页面（计数器、表单、列表/异步数据），不手写 HTML / CSS / JS。
- [ ] core/styles 的产物是独立 CSS 文件；重复规则被归并，未引用的类与变量被剪枝；动态值变化只更新 CSS 变量。
- [ ] core/reactive 的典型 signal→effect 路径只在依赖变化时执行，同一 tick 内的多次写入合并为一次 flush。
- [ ] core/ui 的 commonMain 不引用任何浏览器/JS 平台 API（可自动检查），jsMain 完成真实 DOM 绑定。
- [ ] 每个模块的五份文档齐全且链接可跳转，符合 thestar-doc-style。
- [ ] `./gradlew build` 与 example 回归测试通过。
- [ ] Kotlin / Gradle / Node 升级有明确清单，编译器插件与 Kotlin 版本对应关系写清。

## 8. 非目标（Non-goals）

- 不追求成为全栈框架。
- 不追求“零配置覆盖所有场景”：约定只覆盖默认路径，复杂场景回到 Gradle。
- 不追求与 JS 生态的深度运行时互操作（首版）。
- 不追求用隐藏约定换上手速度：可读、可调试优先于魔法。
- **不追求静默降级**：编译器做不到特化的代码，必须在构建期报告里给出位置与原因，不允许“看着特化了、其实走了通用运行时”。
- 不追求组件数量领先：core/design 以一致性与质量为先。

## 9. 已知约束

- 版本基线：Kotlin 2.2.20、Gradle 9.0.0、Node 22.14、Yarn 1.22，统一在 `gradle.properties` 与 wrapper 中管理。
- 样式提取插件依赖 Kotlin IR API，属非稳定接口；升级 Kotlin 必须同步验证该插件。
- 构建耗时：全项目样式扫描与 IR 变换会增加构建时间，需要设预算并持续监控。
- 网络环境：国内访问 Maven / Node 需要镜像，现有构建脚本已配置阿里云与 npmmirror。
- 维护规模：小规模维护，模块边界与文档优先于功能数量。
- 运行时依赖：核心模块尽量少依赖 npm 生态，避免把工具链问题带进运行时。

## 10. 阶段性目标

里程碑按依赖与可演示性排列，M1 / M2 可并行或调换。

| 阶段 | 目标状态 | 达成标志 |
|---|---|---|
| M0（已完成） | core/reactive 可用 | Signal / Memo / Effect + 测试 + 文档 |
| M1 | core/ui 可用（CSR） | example 用 DSL 完成页面，无手写 DOM |
| M2 | core/styles 链路可用 | `style {}` 产出单个 CSS 文件，归并剪枝生效 |
| M3 | 样式提取插件 | `core/styles/compile` 可用、可关闭 |
| M4 | tools/start | 新项目按约定配置即可跑通 |
| M5 | core/design | 首批组件 + 主题能力 |
| v1.0 | 验收标准全部满足 | API 冻结，文档齐全 |

## 11. 变更记录

| 日期 | 变更内容 | 原因 |
|---|---|---|
| 2026-12-10 | 首版：五个模块地图、编译插件分层、验收标准与边界 | 项目从骨架进入模块化建设 |
| 2026-12-11 | 新增“不追求静默降级”原则 | 编译期能力失败时必须显式报告，不允许静默回落；该原则不依赖任何插件 |
| 2026-12-11 | 移除 core/reactive/compile：响应式模块不设编译插件 | 该方向已废弃，全面采用 signal 式运行时；详见 doc/abandoned-proposal |
