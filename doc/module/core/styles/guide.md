# core/styles 快速上手

> 目标：今天就能在 Kotlin/JS 模块里用 `style {}` 写样式，并让它编译成 CSS。
> 原理见 [architecture.md](architecture.md)，逐个 API 见 [api.md](api.md)。

## 0. 前置条件

- Kotlin/JS（IR）模块，JDK 17+，使用仓库自带 Gradle wrapper。
- 依赖 `:core:styles`（它会 `api` 暴露 `:core:reactive` 的 `Value`）。
- **必须启用编译器插件**：没有插件时 `style {}` 在运行期抛
  `IllegalStateException: style {} requires the the-star styles compiler plugin`。
  P1 还没有 Gradle 插件模块，按 [example/style-demo/build.gradle.kts](../../../../example/style-demo/build.gradle.kts)
  的方式手写接线：

```kotlin
// 你的模块 build.gradle.kts 的关键部分
evaluationDependsOn(":core:styles:compile")
val compilerPluginJar = project(":core:styles:compile").tasks.named<Jar>("jar")

dependencies {
    add("kotlinCompilerPluginClasspathJsMain", files(compilerPluginJar))
}

val styleOutputDir: String = layout.buildDirectory.get().asFile.resolve("style").absolutePath

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
    compilerOptions.freeCompilerArgs.addAll(
        "-P", "plugin:org.lignting.thestar.style:outputDir=$styleOutputDir",
    )
}
```

```kotlin
// 你的模块依赖
kotlin {
    sourceSets {
        jsMain.dependencies {
            implementation(project(":core:styles"))
        }
    }
}
```

## 1. 五分钟跑通

```kotlin
import org.lignting.thestar.styles.Color
import org.lignting.thestar.styles.percent
import org.lignting.thestar.styles.px
import org.lignting.thestar.styles.style

val card = style {
    margin = 8.px
    marginTop = 4.px
    padding = 4.px
    paddingTop = 2.px
    width = 100.percent
    height = 50.px
    color = Color("#333333")
    background = Color("#ffffff")
}
println(card.className)
```

编译后产物目录里出现 `build/style/styles.css`，包含一条规则（类名按声明内容哈希）：

```css
.c-bf48226d{margin:8px;margin-top:4px;padding:4px;padding-top:2px;width:100%;height:50px;color:#333333;background:#ffffff;}
```

当前公开属性正好 8 个：`margin`、`marginTop`、`padding`、`paddingTop`、`width`、`height`、
`color`、`background`；类名与声明顺序固定，同内容同哈希。

## 2. 常见写法

### 2.1 属性赋值

```kotlin
val box = style {
    padding = 4.px
}
println(box.className) // c-9b063268
```

### 2.2 扩展函数 helper

把一组声明收进 `StyleScope` 扩展函数，块内调用；插件会在编译期展开函数体：

```kotlin
import org.lignting.thestar.styles.StyleScope
import org.lignting.thestar.styles.px
import org.lignting.thestar.styles.style

fun StyleScope.applyCardSpacing() {
    margin = 8.px
    padding = 4.px
}

val viaExtension = style {
    applyCardSpacing()
}
```

### 2.3 inline 函数 helper

inline 函数同样在 IR 生成阶段被展开；参数可以是 `Length` 并在函数体内继续参与折叠
（`Spacing` 见下一节的单参数值类）：

```kotlin
import org.lignting.thestar.styles.Length
import org.lignting.thestar.styles.px

inline fun StyleScope.applyInlineSpacing(value: Length) {
    paddingTop = value
    height = Spacing(value).value
}

val viaInline = style {
    applyInlineSpacing(3.px)
}
```

### 2.4 值类封装

用户值类只有**单个构造参数**且属性名与参数名一致时，插件会解包：

```kotlin
import org.lignting.thestar.styles.Length
import org.lignting.thestar.styles.percent

value class Spacing(val value: Length)

val viaValueClass = style {
    width = Spacing(75.percent).value
}
```

### 2.5 未引用块剪枝

没人读取的局部 `val` 或丢弃的表达式语句不会产出 CSS：

```kotlin
@Suppress("UNUSED_VARIABLE")
fun main() {
    val pruned = style {
        margin = 99.px // 不会出现在 styles.css 里
    }
}
```

句柄被读取（例如 `println(pruned.className)`）、传参或返回时才算被引用。

## 3. 控制流 API

P1 没有 `batch` / `untrack` 之类的控制流 API；`style {}` 只接受直接属性赋值与声明 helper。
条件样式、层、动态值分别属于 P2 / P3。不可折叠的表达式会导致构建失败，而不是生成运行时代码。

## 4. 生命周期与释放

`Style` 是不可变类名句柄，没有需要释放的资源，也没有 `dispose`。
`style {}` 块里的声明在编译后不保留，因此不要在块里做副作用操作——块体在折叠后会被清空。
P3 的响应式绑定会另行引入生命周期，本阶段不涉及。

## 5. 自己写测试

值类型不依赖插件，直接写在 `jsTest`：

```kotlin
class LengthTest {
    @Test
    fun `int px keeps unit`() {
        assertEquals("4px", 4.px.raw)
    }
}
```

编译器插件的效果在 example 宿主上用构建任务验证：

```bash
./gradlew :core:styles:compileKotlinJs
./gradlew :core:styles:jsBrowserTest
./gradlew :example:style-demo:check
```

`example/style-demo` 的 `verifyStyles` 任务会断言 `styles.css` 内容与 JS 产物中 `style(` 零残留；
WSL 下浏览器测试需要把 `CHROME_BIN` 指向带 `--no-sandbox` 的 Chrome wrapper。

## 6. 常见坑

1. **没接插件就调用**：编译能过，运行时 `style {}` 直接抛异常；先按上面的接线代码启用插件。
2. **右值写成变量或函数调用**：`padding = dynamicLength` / `padding = dyn()` 会在构建期失败，
   错误带 `file:line` 与「变量 / 函数返回值 / 非白名单类型」分类；P1 只接受常量表达式。
3. **helper 函数体里写局部变量或 `if`**：helper 函数体必须是块体，且语句只能是属性赋值或嵌套 helper 调用。
4. **值类不符合形态**：多构造参数，或属性名与构造参数名不一致，都无法解包。
5. **以为没读的块还会产出 CSS**：`val unused = style {}` 与裸 `style {}` 语句会被剪枝；
   要确保规则进入产物，得真正读取句柄（比如 `val card = style {}; println(card.className)`）。
6. **在值里塞注入字符**：颜色/长度文本里的 `;`、`{`、`}`、换行与注释符会被拒绝，构建失败。
7. **宿主项目与 `:core:styles` 同名**：示例宿主叫 `:example:style-demo`；KMP 下同名项目会产同名 klib，
   任务图可能自循环。
8. **helper 只在开发 JS 里留定义**：调用点已经消失，但 helper 定义可能仍在 dev 产物中；
   运行期不会执行它们，生产 DCE 可能进一步移除，当前不把它当作失败。
