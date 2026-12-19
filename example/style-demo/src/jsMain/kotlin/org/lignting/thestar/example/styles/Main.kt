package org.lignting.thestar.example.styles

import org.lignting.thestar.styles.Color
import org.lignting.thestar.styles.percent
import org.lignting.thestar.styles.px
import org.lignting.thestar.styles.style

/**
 * 最小验证宿主：一个覆盖首批 8 个属性的 `style {}`。
 *
 * 声明覆盖 shorthand / longhand、px / percent、颜色三类，用来验证
 * 编译器插件的属性名换算与值序列化。页面渲染留给后续阶段。
 */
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
    println(card.className)
}
