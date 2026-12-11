# the-star

> Kotlin 前端生态：只配置几行 Gradle，就能直接开始写前端。

[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Stars](https://img.shields.io/github/stars/Lignting-Origin/the-star?style=social)](https://github.com/Lignting-Origin/the-star)

> 项目处于早期阶段：core/reactive 已有可运行实现与完整文档，其余模块按
> [项目目标](doc/TARGET.md) 推进。

## 理念

- 人类使用导向：尝试在 AI 时代提供一个愉快的古法编程氛围，让前端开发不再繁琐
- 编译期魔法、性能优先：用编译期优化追平原生写法，尽量少付运行时开销
- 心智负担低：别想那么多，用就完事了，出了问题尽量帮你兜着

## 项目目标

让开发者只改几行 Gradle 配置，就能在 Kotlin 项目里直接开始写前端——响应式、样式、DOM、组件与构建链路全部开箱可用。

目标态至少包含五个模块；需要编译期能力的部分放在对应的 `core/<module>/compile` 下：

| 模块 | 定位 | 状态 |
|---|---|---|
| [core/reactive](core/reactive/README.md) | Signal / Memo / Effect 响应式内核，细粒度更新 | 可用 |
| core/styles | `style {}` 定义 CSS 类，构建期归并剪枝为 CSS 文件 | 规划中 |
| core/ui | 原生 DOM 的 Kotlin DSL，commonMain / jsMain 分层 | 规划中 |
| core/design | 类似 antd 的组件库 | 方向待定 |
| tools/start | 自动配置 KMP/Kotlin-JS 并挂载各模块的 Gradle 插件 | 初步规划 |

完整的模块职责、技术选型、验收标准与不做清单见 **[doc/TARGET.md](doc/TARGET.md)**。

## 特性

- signal 式响应式 + DOM 细粒度更新
- style-in-kotlin：编译期产出 CSS，避免运行时样式开销
- 高度 DSL 化，降低记忆成本
- 最终只需一个 Gradle 插件即可开始开发

## 简要示例

```kotlin
import org.lignting.thestar.reactive.*

var count by signal(0)
var doubled by memo { count * 2 }

effect {
    document.getElementById("app")?.textContent =
        "count = ${count}, doubled = ${doubled}"
}

count += 1 // 写入后由微任务批量刷新 DOM
```

## 快速开始

当前仓库包含一套最小可运行的 Gradle 多模块骨架：

```bash
./gradlew build                                  # 编译所有模块并产出生产包
./gradlew :example:clock:jsBrowserDevelopmentRun # 打开 http://localhost:8080
```

## 目录结构

```text
core/reactive/     响应式内核（已实现）
doc/TARGET.md      项目总目标：模块地图、验收标准、边界
doc/module/        各模块的原理、上手与 API 文档
example/clock/     最小可运行示例
```

## 文档

- **项目目标与边界**：[doc/TARGET.md](doc/TARGET.md)
- **响应式内核**：[core/reactive 代码导读](core/reactive/README.md)、[架构与关键技术点](doc/module/core/reactive/architecture.md)、[快速上手](doc/module/core/reactive/guide.md)、[API 速览](doc/module/core/reactive/api.md)
- **已废弃提案**：[core/reactive 编译期特化（Svelte 式零运行时）](doc/abandoned-proposal/reactive-compile-plugin.md)

## 贡献

欢迎提交 Issue 和 Pull Request。

PR 由 agent 在自检通过后直接创建并同步链接；合并前必须经过人类逐行 review，拒绝未经阅读的纯 AI 产出。
完整流程（分支模型、提交规范、review 要求、PR 模板）见 [CONTRIBUTING.md](CONTRIBUTING.md)。

仓库内的规范文档：

- 开发流程：[`.agents/skills/thestar-dev-workflow/SKILL.md`](.agents/skills/thestar-dev-workflow/SKILL.md)
- 代码风格：[`.agents/skills/thestar-code-style/SKILL.md`](.agents/skills/thestar-code-style/SKILL.md)
- 文档标准：[`.agents/skills/thestar-doc-style/SKILL.md`](.agents/skills/thestar-doc-style/SKILL.md)

## 许可证

[MIT](LICENSE) © lignting-origin
