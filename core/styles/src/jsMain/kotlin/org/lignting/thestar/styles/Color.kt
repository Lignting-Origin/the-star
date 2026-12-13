package org.lignting.thestar.styles

import org.lignting.thestar.reactive.Value

/**
 * 颜色值，同时是「常量颜色」与「响应式颜色」的共同类型。
 *
 * P1 只接受 CSS 颜色文本（`#333`、`#333333`、`rebeccapurple`），不做颜色空间解析。
 *
 * 关键设计点：
 * - 构造器公开，调用方直接写 `Color("#333")`
 * - 值以 CSS 文本形式保存，构建期折叠后原样写进规则
 *
 * @property raw CSS 颜色文本
 * @author lignting
 * @since 0.0.1
 */
value class Color(
    /** CSS 颜色文本，例如 `#333333`。 */
    internal val raw: String,
) : Value<Color> {

    /** 读取自身；常量颜色没有额外状态。 */
    override val value: Color
        get() = this
}
