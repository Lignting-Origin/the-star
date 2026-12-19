package org.lignting.thestar.styles

import org.lignting.thestar.reactive.Value

/**
 * 长度值，同时是「常量长度」与「响应式长度」的共同类型。
 *
 * 构造器是 `internal`：调用方用 [px] / [percent] 这类扩展构造，
 * 这样单位写法只有一处来源，编译器插件也只需要识别这几个入口。
 *
 * 关键设计点：
 * - 值以 CSS 文本形式保存，序列化不需要单位换算
 * - 实现 [Value] 让属性表可以同时接受常量与信号；P1 只用到常量路径
 *
 * @property raw CSS 文本，例如 `4px` 或 `50%`
 * @author lignting
 * @since 0.0.1
 */
value class Length internal constructor(
    /** CSS 文本，例如 `4px` 或 `50%`。 */
    internal val raw: String,
) : Value<Length> {

    /** 读取自身；常量长度没有额外状态。 */
    override val value: Length
        get() = this
}

/** 整数的像素长度，例如 `4.px` 序列化为 `4px`。 */
val Int.px: Length
    get() = Length("${this}px")

/** 小数的像素长度，例如 `4.5.px` 序列化为 `4.5px`。 */
val Double.px: Length
    get() = Length("${this}px")

/** 整数的百分比长度，例如 `50.percent` 序列化为 `50%`。 */
val Int.percent: Length
    get() = Length("${this}%")
