package org.lignting.thestar.styles

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 覆盖 [Style] 句柄的类名展开。
 *
 * 句柄必须是不透明的类名集合：空串展开成空列表，空格分隔的多个类按顺序展开。
 */
class StyleTest {

    @Test
    fun `empty className expands to empty list`() {
        assertEquals(emptyList(), Style("").classes())
    }

    @Test
    fun `space separated className expands in order`() {
        assertEquals(listOf("a", "b"), Style("a b").classes())
    }

    @Test
    fun `single className expands to one element`() {
        assertEquals(listOf("c-1234abcd"), Style("c-1234abcd").classes())
    }
}
