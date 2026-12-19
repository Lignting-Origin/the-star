package org.lignting.thestar.styles

import org.lignting.thestar.reactive.Value

/**
 * `style {}` 块内的声明接收者。
 *
 * 每个属性对应一条 CSS 声明。属性只负责让声明写起来像 CSS，
 * 真正的读取与序列化发生在编译期，构造器因此是 `internal`。
 *
 * 关键设计点：
 * - 属性 setter 是编译器插件的识别入口，不要改成普通函数
 * - 无插件时 getter / setter 都直接失败，避免误用后静默消失
 *
 * @author lignting
 * @since 0.0.1
 */
class StyleScope internal constructor() {

    /** 外边距；对应 CSS 简写属性 `margin`。 */
    var margin: Value<Length>
        get() = unsupported()
        set(value) = unsupported()

    /** 上外边距；对应 CSS 属性 `margin-top`。 */
    var marginTop: Value<Length>
        get() = unsupported()
        set(value) = unsupported()

    /** 内边距；对应 CSS 简写属性 `padding`。 */
    var padding: Value<Length>
        get() = unsupported()
        set(value) = unsupported()

    /** 上内边距；对应 CSS 属性 `padding-top`。 */
    var paddingTop: Value<Length>
        get() = unsupported()
        set(value) = unsupported()

    /** 宽度；对应 CSS 属性 `width`。 */
    var width: Value<Length>
        get() = unsupported()
        set(value) = unsupported()

    /** 高度；对应 CSS 属性 `height`。 */
    var height: Value<Length>
        get() = unsupported()
        set(value) = unsupported()

    /** 文本颜色；对应 CSS 属性 `color`。 */
    var color: Value<Color>
        get() = unsupported()
        set(value) = unsupported()

    /** 背景；对应 CSS 属性 `background`。 */
    var background: Value<Color>
        get() = unsupported()
        set(value) = unsupported()
}

/**
 * 无编译器插件时的统一失败出口。
 *
 * 返回 `Nothing`，可以直接用在任何属性类型的 getter / setter 里。
 */
private fun unsupported(): Nothing =
    error("style {} requires the the-star styles compiler plugin")
