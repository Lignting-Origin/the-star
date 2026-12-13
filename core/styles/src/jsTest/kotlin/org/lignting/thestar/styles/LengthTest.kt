package org.lignting.thestar.styles

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 覆盖 [Length] 与 [Color] 的 CSS 文本序列化。
 *
 * 值类型只保存 CSS 文本，构建期折叠时原样写进规则，不做单位换算。
 */
class LengthTest {

    @Test
    fun `int px keeps unit`() {
        assertEquals("4px", 4.px.raw)
    }

    @Test
    fun `double px keeps decimal`() {
        assertEquals("4.5px", 4.5.px.raw)
    }

    @Test
    fun `int percent keeps percent sign`() {
        assertEquals("50%", 50.percent.raw)
    }

    @Test
    fun `color keeps css text`() {
        assertEquals("#333333", Color("#333333").raw)
    }
}
