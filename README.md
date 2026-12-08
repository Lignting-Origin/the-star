# the-star

> 一个kotlin前端框架仓库，如你说见，本项目仍处于早期阶段（文档 + 可运行骨架）

[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Stars](https://img.shields.io/github/stars/Lignting-Origin/the-star?style=social)](https://github.com/Lignting-Origin/the-star)

## 理念

- 人类使用导向：尝试在ai时代提供一个愉快的古法编程氛围，让前端开发变得不再繁琐
- 编译期魔法、性能优先：采用大量编译期优化，以尽量追平原生写法为目标
- 心智负担低：别想那么多，用就完事了，出了问题尽量帮你兜着

## 特性

- signal式响应式框架+dom细粒度更新
- style-in-kotlin但是框架自动优化成css类避免性能损失
- 高度dsl化减少记忆成本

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
./gradlew :example.clock:jsBrowserDevelopmentRun # 打开 http://localhost:8080
```

## 文档

- 响应式内核 [core.reactive](core.reactive/README.md)：代码导读、[架构与关键技术点](doc/module/core.reactive/architecture.md)、[快速上手](doc/module/core.reactive/guide.md)、[API 速览](doc/module/core.reactive/api.md)
- 项目目标与边界：[doc/TARGET.md](doc/TARGET.md)

## 贡献

欢迎提交 Issue 和 Pull Request。

创建Issue和PR前请确保所有改动均已通过人类阅读，拒绝纯AI贡献

1. Fork 本仓库
2. 新建分支 `git checkout -b feature/xxx`
3. 提交修改 `git commit -m "feat: xxx"`
4. 推送并创建 PR

## 许可证

[MIT](LICENSE) © lignting-origin
