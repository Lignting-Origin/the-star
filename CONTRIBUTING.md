# 贡献指南

感谢你愿意为 the-star 贡献代码、文档或想法。本文是仓库的**唯一流程入口**：
分支怎么开、提交怎么写、review 怎么过、PR 怎么提，都以这里为准。

## 基本原则

1. **人类 review 是合并的前置条件。** agent 在改动完成并通过自检后直接创建 PR，把链接同步给维护者；
   PR 必须经过人类逐行 review 并明确同意后才能合并。未经人类阅读的纯 AI 产出不接受。
2. **一次 PR 只解决一个问题。** 顺手的重构、格式调整另开分支。
3. **先对齐基线，再动手。** 不从别人的需求分支或历史提交开始改。
4. **规范不是可选项。** 代码、注释、文档分别遵循下文列出的三份仓库规范。

## 分支模型

| 开发阶段 | 基线分支 | 典型场景 | 需求分支示例 |
|---|---|---|---|
| 新功能 / 常规迭代 | `dev` | 新模块、新 API、文档与工具链 | `feat/dom-binding`、`docs/dev-workflow` |
| alpha 版修 bug | `patch` | 预发布版本反馈的问题 | `fix/alpha-scheduler-leak` |
| 正式版紧急修复 | `main` | 已发布版本的用户可见问题 | `fix/release-crash` |

`dev` / `patch` / `main` 都是共享分支，禁止直接提交；一切改动都通过需求分支 + PR 进入。
某个基线分支尚未建立时（例如项目早期只有 `dev`），先与维护者确认，不要自行创建上游分支。

## 标准流程

### 1. 同步基线

```bash
git remote add upstream https://github.com/Lignting-Origin/the-star.git   # 只需执行一次
git fetch upstream --prune
git switch dev
git merge --ff-only upstream/dev
```

本地已有指向上游仓库的 remote 时，把它当作 `upstream` 使用即可，按实际名字替换命令中的 `upstream`。

### 2. 签出需求分支

```bash
git switch -c <type>/<topic> upstream/<基线分支>
```

| 部分 | 规则 |
|---|---|
| `type` | `feat` / `fix` / `docs` / `chore` / `refactor` / `test` |
| `topic` | 2~4 个英文小写单词，连字符分隔，概括分支最终交付什么 |

不用中文、空格、下划线；不以人名、日期或 issue 号代替语义。
需求在开发中扩展时，先判断分支名是否还准确，不准确就在推送前 `git branch -m` 改名。

### 3. 开发与提交

提交信息遵循 Conventional Commits，type 与分支 type 对齐：

```text
<type>(<scope>): <一句话摘要>

<为什么这样改、边界条件、被否掉的方案>
```

- 摘要与正文用中文；type、scope、代码标识符保持英文。
- 一个提交只做一件事。允许一个需求包含多个提交，但不留 `WIP`、`tmp`、`fix typo`。
- 不提交本地产物与密钥：`.dsh/`、`.codegraph/`、`.tmp/`、`local.properties`、IDE 配置。
- 提交前跑通构建：`./gradlew build`；改动模块补跑对应测试，例如 `./gradlew :core:reactive:jsBrowserTest`（模块路径用 `:` 连接）。

### 4. 推送

```bash
git push -u origin <type>/<topic>
```

推送到你自己的远程仓库，禁止直接向上游仓库的 `dev` / `patch` / `main` 推送。
（首次贡献需要先把仓库 Fork 到自己的账号下，`origin` 指向 Fork 后的仓库。）

### 5. 人工 review（合并前）

PR 创建后必须完成人工 review，由维护者或明确的 reviewer 逐行检查 PR diff，并明确表示可以合并。
review 至少覆盖：

- 行为是否正确，边界与异常路径是否处理；
- 新逻辑是否有测试覆盖，用例名是否说明期望行为；
- 公开 API 是否稳定，有无不必要的破坏性变更；
- 注释与文档是否随行为同步更新；
- 有没有混入无关改动。

review 提出修改时，在同一分支继续提交并推送，PR 自动更新并重新走构建与检查；**review 通过前不要合并**。
人类 review 不能由 agent 自查、构建通过或子代理复审替代。

### 6. 创建 PR（由 agent 执行）

推送并通过构建与自检后，agent 直接创建 PR（GitHub CLI 或 GitHub REST API），并把链接同步给维护者；
不需要维护者再手动点「Create pull request」。base 固定为上游 `Lignting-Origin/the-star` 的基线分支，
head 为个人 fork 的分支。

标题格式：`<type>(<scope>): <一句话>`，与需求一致，不带 `WIP`。

描述使用模板（删掉不适用的行）：

```markdown
## 变更内容
- ...

## 为什么
...

## 影响范围
- 模块：
- 公开 API / 行为变化：
- 破坏性变更：无 / 有（说明迁移方式）

## 验证
- [x] `./gradlew build`
- [x] `./gradlew <模块路径>:jsBrowserTest`

## 关联
Closes #<issue>
```

创建失败时，agent 要报告 HTTP 状态码与原因，修正后重试，不得声称已创建。

## 代码与文档规范

- 代码风格（注释、命名、测试）：[`.agents/skills/thestar-code-style/SKILL.md`](.agents/skills/thestar-code-style/SKILL.md)
- 文档标准（README / 原理 / 上手 / API）：[`.agents/skills/thestar-doc-style/SKILL.md`](.agents/skills/thestar-doc-style/SKILL.md)
- 开发流程（分支、提交、推送、PR）：[`.agents/skills/thestar-dev-workflow/SKILL.md`](.agents/skills/thestar-dev-workflow/SKILL.md)

## 报告问题

提交 Issue 时请说明：复现步骤、期望行为、实际行为、运行环境（浏览器 / Kotlin 版本 / 操作系统）。
能附上最小复现仓库或失败用例的 Issue 会被优先处理。
