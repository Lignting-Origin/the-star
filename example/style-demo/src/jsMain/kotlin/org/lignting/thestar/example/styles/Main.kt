package org.lignting.thestar.example.styles

import org.lignting.thestar.styles.Color
import org.lignting.thestar.styles.Length
import org.lignting.thestar.styles.StyleScope
import org.lignting.thestar.styles.percent
import org.lignting.thestar.styles.px
import org.lignting.thestar.styles.style

/**
 * 最小验证宿主：覆盖属性赋值、inline 函数、扩展函数、值类四种写法与未引用块剪枝。
 *
 * 声明覆盖 shorthand / longhand、px / percent、颜色三类，用来验证
 * 编译器插件的属性名换算与值序列化。页面渲染留给后续阶段。
 */
@Suppress("UNUSED_VARIABLE", "UNUSED_EXPRESSION")
fun main() {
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
    val viaExtension = style {
        applyCardSpacing()
    }
    val viaInline = style {
        applyInlineSpacing(3.px)
    }
    val viaValueClass = style {
        width = Spacing(75.percent).value
        color = Color("#abcdef")
    }
    val pruned = style {
        margin = 99.px
    }
    style {
        margin = 77.px
    }
    println(card.className)
    println(viaExtension.className)
    println(viaInline.className)
    println(viaValueClass.className)
}

/** 扩展函数封装：声明来自 helper 的函数体。 */
fun StyleScope.applyCardSpacing() {
    margin = 8.px
    padding = 4.px
}

/** inline 函数封装：参数在调用点按常量展开，并与值类解包嵌套。 */
inline fun StyleScope.applyInlineSpacing(value: Length) {
    paddingTop = value
    height = Spacing(value).value
}

/** 值类封装：单构造参数 `value` 在编译期解包为底层长度。 */
value class Spacing(val value: Length)
