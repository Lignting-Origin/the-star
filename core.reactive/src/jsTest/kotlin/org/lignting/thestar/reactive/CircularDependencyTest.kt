package org.lignting.thestar.reactive

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * 循环依赖检测测试。
 *
 * 覆盖 [MemoNode] 的 computing 守卫：
 * - 直接或间接读取回自身时抛 [CircularDependencyException]
 * - eager 节点在脏标记传播与同步重算路径上同样能检测
 * - 异常后依赖关系回滚、节点仍可恢复
 * - 菱形共享等正常依赖不会被误报
 */
class CircularDependencyTest {

    // ========================================================================
    // 直接与间接自引用
    // ========================================================================

    @Test
    fun `memo that reads itself throws`() {
        var self: Memo<Int>? = null
        val m = memo { (self?.value ?: 0) + 1 }
        self = m

        val ex = assertFailsWith<CircularDependencyException> { m.value }
        assertTrue(ex.message?.contains("Circular dependency") == true)
        assertTrue(ex.message?.contains("MemoNode") == true)
    }

    @Test
    fun `two memos that depend on each other throw`() {
        var b: Memo<Int>? = null
        val a = memo { (b?.value ?: 0) + 1 }
        b = memo { a.value + 1 }

        assertFailsWith<CircularDependencyException> { a.value }
    }

    @Test
    fun `three memos in a cycle throw`() {
        var c: Memo<Int>? = null
        val a = memo { (c?.value ?: 0) + 1 }
        val b = memo { a.value + 1 }
        c = memo { b.value + 1 }

        assertFailsWith<CircularDependencyException> { a.value }
    }

    @Test
    fun `cycle through untrack still throws`() {
        var self: Memo<Int>? = null
        val m = memo { untrack { (self?.value ?: 0) } + 1 }
        self = m

        // untrack 只是不登记依赖，读取本身仍会触发重算
        assertFailsWith<CircularDependencyException> { m.value }
    }

    // ========================================================================
    // eager 路径
    // ========================================================================

    @Test
    fun `eager memo detects cycle when recomputing on upstream change`() {
        val trigger = signal(0)
        var self: Memo<Int>? = null
        val m = memo(eager = true) { trigger.value + (self?.value ?: 0) }
        self = m
        assertEquals(0, m.value)

        // eager 的同步重算发生在 trigger 写入路径上，异常直接从 write 抛出
        val ex = assertFailsWith<CircularDependencyException> { trigger.value = 1 }
        assertTrue(ex.message?.contains("Circular dependency") == true)

        // 解除循环后，脏节点可以正常重算
        self = null
        assertEquals(1, m.value)
    }

    @Test
    fun `lazy dirty propagation into eager memo throws`() {
        val source = signal(0)
        var bRef: Memo<Int>? = null
        val a = memo { source.value + (bRef?.value ?: 0) + 1 }

        // 先让 a 完成首次计算，确保 source 的 observer 顺序是 a -> b
        assertEquals(1, a.value)

        bRef = memo(eager = true) { source.value + a.value + 1 }
        assertEquals(2, bRef.value)

        // source 变脏 a，a 的脏标记传播给 eager 的 b，b 同步重算时读回 a -> 成环
        assertFailsWith<CircularDependencyException> { source.value = 1 }
    }

    // ========================================================================
    // 异常后的回滚与恢复
    // ========================================================================

    @Test
    fun `failed computation rolls back dependency registration`() {
        val source = signal(1)
        var self: Memo<Int>? = null
        val m = memo { source.value + (self?.value ?: 0) }
        self = m

        assertFailsWith<CircularDependencyException> { m.value }
        // 首次计算失败，已登记的 upstream 关系必须回滚
        assertTrue(source.node.observers.isEmpty())
    }

    @Test
    fun `memo recovers after cycle is broken`() {
        var self: Memo<Int>? = null
        var cyclic = true
        val m = memo { if (cyclic) (self?.value ?: 0) + 1 else 42 }
        self = m

        assertFailsWith<CircularDependencyException> { m.value }

        cyclic = false
        assertEquals(42, m.value)
    }

    @Test
    fun `cycle does not corrupt unrelated graph`() {
        val source = signal(1)
        var self: Memo<Int>? = null
        val bad = memo { source.value + (self?.value ?: 0) }
        self = bad

        assertFailsWith<CircularDependencyException> { bad.value }

        val good = memo { source.value * 2 }
        assertEquals(2, good.value)

        var effectValue = 0
        val e = effect { effectValue = source.value + good.value }
        assertEquals(3, effectValue)
        e.dispose()
    }

    // ========================================================================
    // 不应误报的正常共享依赖
    // ========================================================================

    @Test
    fun `diamond dependency is not a cycle`() {
        val a = signal(2)
        val b = memo { a.value * 2 }
        val c = memo { a.value + 10 }
        val d = memo { b.value + c.value }

        assertEquals(16, d.value)
        a.value = 3
        assertEquals(19, d.value)
    }

    @Test
    fun `repeated read of the same dependency is not a cycle`() {
        val inner = memo { 21 }
        val outer = memo { inner.value + inner.value }
        assertEquals(42, outer.value)
    }
}
