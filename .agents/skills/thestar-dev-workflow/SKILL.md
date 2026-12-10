---
name: thestar-dev-workflow
description: >-
  the-star 仓库开发流程规范：按开发阶段从上游 dev / patch / main 拉取基线，签出需求分支，
  提交、推送、自检，直接创建 PR 并把链接同步给维护者。开始任何代码改动、准备提交或推送前加载。
---

# the-star 开发流程

## 1. 适用范围

本规范适用于 the-star 仓库的每一次改动：新功能、bug 修复、重构、文档与工具链调整。
它管「从哪拉、怎么提交、怎么推送、怎么进 PR」；源码怎么写见
[thestar-code-style](../thestar-code-style/SKILL.md)，文档怎么产出见
[thestar-doc-style](../thestar-doc-style/SKILL.md)。

三条不可跳过的前提：

1. 基线分支由开发阶段决定，不能随手从本地当前分支开始改。
2. 任何改动都先签出需求分支，禁止直接提交到 `dev` / `patch` / `main`。
3. PR 由 agent 在推送并通过自检后直接创建，创建后把链接同步给用户；人工 review 在 PR 上进行。

## 2. 分支模型

| 开发阶段 | 基线分支 | 典型场景 | 需求分支示例 |
|---|---|---|---|
| 新功能 / 常规迭代 | `dev` | 新模块、新 API、文档与工具链 | `feat/dom-binding`、`docs/dev-workflow` |
| alpha 版修 bug | `patch` | 预发布版本反馈的问题 | `fix/alpha-scheduler-leak` |
| 正式版紧急修复 | `main` | 已发布版本的用户可见问题 | `fix/release-crash` |

规则：

- 基线只能是上表列出的三个分支之一，不能是别人的需求分支，也不能是某个历史提交。
- 基线分支不存在时（例如 `patch` / `main` 尚未建立），先报告现状并询问用户，不要自行创建上游分支。
- 上游仓库是 `https://github.com/Lignting-Origin/the-star`。本地可能配置多个 remote，
  先 `git remote -v` 找到指向该地址的那个（下文记作 `<upstream>`），不要硬编码 remote 名。

## 3. 开工：同步基线并签出需求分支

```bash
git remote -v                                  # 找到指向 Lignting-Origin/the-star 的 remote
git fetch <upstream> --prune                   # 拉取最新基线与其他分支
git switch <基线分支>                           # dev / patch / main
git merge --ff-only <upstream>/<基线分支>       # 只允许快进
git switch -c <type>/<topic> <upstream>/<基线分支>
```

- 开工前工作区必须干净；有未提交改动时先在自己分支上提交或 stash，不要带着改动切分支。
- `--ff-only` 失败说明本地基线与上游分叉：用
  `git log --oneline <upstream>/<基线分支>..<基线分支>` 查有无自己的提交，向用户报告后再决定重建分支，
  禁止对共享分支 force push。
- 不要在一个未合并的需求分支上叠加第二个需求；新需求另开分支。

## 4. 分支命名

格式：`<type>/<topic>`。

| 部分 | 规则 |
|---|---|
| `type` | `feat` / `fix` / `docs` / `chore` / `refactor` / `test`，与本次改动的性质一致 |
| `topic` | 2~4 个英文小写单词，连字符分隔，概括「这个分支最终交付什么」 |

- 例：`feat/signal-dsl`、`fix/memo-circular-detection`、`docs/dev-workflow`。
- 不用中文、空格、下划线；不以人名、日期或 issue 号代替语义。

需求在开发中扩展时，先判断旧名字是否还准确；不准确就在推送前改名：

```bash
git branch -m <新分支名>
```

已推送过的分支改名要新增远端同名分支并告知用户，不要用 `push --force` 覆盖旧名字。

## 5. 提交

格式遵循 Conventional Commits，type 与分支 type 对齐：

```text
<type>(<scope>): <一句话摘要>

<为什么这样改、边界条件、被否掉的方案>
```

- 摘要与正文用中文；type、scope、代码标识符保持英文。
- 一个提交只做一件事：按逻辑单元切分（例如「新增实现」「补测试」「补 KDoc」），不要把全部改动塞进一个提交。
- 允许一个需求包含多个提交；推送前每个提交都应能独立解释，不留 `WIP`、`tmp`、`fix typo` 这类提交。
- 不提交本地产物与密钥：`.dsh/`、`.codegraph/`、`.tmp/`、`local.properties`、IDE 配置均已在 `.gitignore` 中，
  提交前仍要用 `git status` 复核。
- 不要为了「看起来干净」而改写已推送、正在 review 的历史。

## 6. 推送前检查（硬性）

- [ ] 改动范围与需求一致，`git diff` 里没有顺手改的无关内容。
- [ ] 构建通过：`./gradlew build`；改动模块补跑 `./gradlew <module>:jsBrowserTest`。
- [ ] 新增/修改的注释与文档符合 thestar-code-style、thestar-doc-style。
- [ ] 分支名仍准确；不准确已按 §4 重命名。
- [ ] 没有把「待办」「临时绕过」留在代码里；确实需要保留时写明原因。
- [ ] `git status` 干净，提交列表能看出改动脉络。

## 7. 推送

```bash
git remote -v                    # 确认推送目标
git push -u <推送目标> <分支名>
```

- 推送目标是本地配置的个人远程仓库，不是 `<upstream>`；禁止直接向上游仓库的分支推送。
- 推送后用 `git log --oneline <upstream>/<基线分支>..HEAD` 复核提交列表，
  记录分支名、基线分支与提交摘要，供下一步创建 PR 使用。

## 8. 人工 review（合并前的唯一闸门）

- PR 创建后，由人类逐行 review PR diff；明确同意之前不允许合并。
  agent 的自查、构建通过、子代理复审都不能替代这一步。
- agent 创建 PR 后整理一份 review 说明发给用户：改了哪些文件、为什么、行为变化与风险点、
  建议重点看的位置，并附 PR 链接。
- review 提出修改时，在同一分支继续提交并推送，PR 会自动更新；改完回到 §6 重新检查。
- 没有明确同意就不合并，也不把「已创建 PR」当成「已完成」。

## 9. 创建 PR（agent 直接执行）

推送并通过 §6 检查后，agent 直接创建 PR，不再让用户手动点「Create pull request」。

**1. 确认仓库与分支**

```bash
git remote -v                     # 找到上游 Lignting-Origin/the-star 与个人 fork
git log --oneline <upstream>/<基线分支>..HEAD
```

`head` 仓库的 owner 从个人 remote 取；base 仓库固定为 `Lignting-Origin/the-star`，
base 分支为本次基线。标题格式：`<type>(<scope>): <一句话>`，与需求一致，不带 `WIP`。

**2. 生成描述**

描述写成 UTF-8 文件，按下面模板填写，删掉不适用的行：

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

**3. 直接创建**

优先使用已登录的 GitHub CLI：

```bash
gh pr create --repo Lignting-Origin/the-star \
  --base <基线分支> --head <owner>:<分支名> \
  --title "<标题>" --body-file <描述文件>
```

`gh` 不可用或未登录时，用 GitHub REST API 创建，不要退回让用户手点（Windows 上 `curl` 若被别名占用，用 `curl.exe`）：

```bash
curl -s -X POST "https://api.github.com/repos/Lignting-Origin/the-star/pulls" \
  -H "@<临时 header 文件>" \
  --data-binary "@<payload.json>" > <响应文件>
```

- token 从 `GH_TOKEN` / `GITHUB_TOKEN` 或 `git credential fill`（host=github.com）取，
  只写进临时 header 文件；用完删除，不写进仓库、不回显、不粘进对话。
- payload 至少包含 `title`、`head`（`<owner>:<分支名>`）、`base`、`body`，编码 UTF-8。
- 失败时读 HTTP 状态码与响应体，修正后重试；创建失败不得声称成功。

**4. 校验并同步**

- 确认响应里的 `html_url` 是 `https://github.com/Lignting-Origin/the-star/pull/<n>`，
  且 `base` / `head` 与预期一致。
- 把 PR 链接、标题和 review 摘要发给用户；后续意见都在这个 PR 上跟进。

硬性禁止：

- 不创建 base / head 错误的 PR，不为同一分支重复创建 PR。
- 不代替用户 merge、close 或 approve PR，不改 base 分支保护规则。
- 不把 token 写进仓库、日志或对话。

## 10. 最终 checklist

- [ ] 基线与开发阶段匹配（新功能 `dev` / alpha bug `patch` / 正式版热修 `main`）。
- [ ] 分支名为 `<type>/<topic>`，且与最终交付内容一致。
- [ ] 每个提交可独立解释，无 `WIP`。
- [ ] `./gradlew build` 与目标模块测试通过。
- [ ] 已推送到个人远程，未污染上游分支。
- [ ] PR 已由 agent 创建，链接、标题与描述同步给用户。
- [ ] PR 的 base / head 正确；人工 review 未完成前不合并。

## 11. 常见错误

| 现象 | 原因 | 处理 |
|---|---|---|
| 分支里混进了上一个需求的提交 | 从旧需求分支直接开新分支 | 按 §3 从上游基线重新签出 |
| PR 里出现无关文件 | 开工前工作区不干净，或提交粒度太粗 | 拆提交或重建分支，保持每个提交聚焦 |
| PR diff 突然变大 | 基线落后于上游 | 同步基线后 rebase，再重走 §6 |
| PR 未经人工 review 就被合并 | 把「已创建 PR」当成 review 通过 | 创建后停在 review，未获明确同意不合并 |
| PR 创建失败却报告成功 | token / 权限 / payload 错误 | 读 HTTP 状态与响应体，修正后重试并复核链接 |
