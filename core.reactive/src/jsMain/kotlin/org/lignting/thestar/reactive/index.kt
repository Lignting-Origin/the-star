package org.lignting.thestar.reactive

/**
 * 创建一个可写信号。
 *
 * 关键设计点：[Signal] 只做门面委托，值的存储与依赖追踪由 [SignalNode] 承担。
 *
 * @param data 信号初始值
 * @return 可写信号门面
 * @see Signal
 * @author lignting
 * @since 0.0.1
 */
fun <T : Any> signal(data: T): Signal<T> =
    Signal(SignalNode(data))

/**
 * 创建一个派生值。
 *
 * 关键设计点：
 * - 默认惰性求值，只有被读取且依赖已过期时才执行 [callback]
 * - `eager = true` 时在构造和上游变更时立即重算
 *
 * @param eager 是否在上游变更时立即重算
 * @param callback 纯计算函数，内部读取的响应式值会被自动追踪
 * @return 派生值门面
 * @see Memo
 * @author lignting
 * @since 0.0.1
 */
fun <T : Any> memo(
    eager: Boolean = false,
    callback: () -> T
): Memo<T> =
    Memo(MemoNode(eager, callback))

/**
 * 创建副作用。
 *
 * 关键设计点：
 * - 创建时同步执行一次 [callback]，完成首轮依赖收集
 * - 初次执行异常会记录日志后吞掉，保证调用方仍能拿到 [Effect] 句柄
 * - 后续执行由调度器在微任务中批量触发
 *
 * @param callback 副作用逻辑，内部读取的响应式值会被自动追踪
 * @return 用于停止监听的副作用句柄
 * @see Effect
 * @author lignting
 * @since 0.0.1
 */
fun effect(callback: () -> Unit): Effect {
    val node = EffectNode(callback)
    try {
        node.execute()
    } catch (e: Throwable) {
        logger.error(e) { "Error during initial effect execution" }
    }
    return Effect(node)
}

/**
 * 在不建立依赖的前提下执行一次读取。
 *
 * 关键设计点：执行期间把当前观察者切换为 [emptyObserver]，
 * 内部对信号/Memo 的读取不会登记到外层观察者上。
 *
 * @param callback 需要跳过依赖追踪的逻辑
 * @return [callback] 的返回值
 * @author lignting
 * @since 0.0.1
 */
fun <T : Any> untrack(callback: () -> T): T =
    emptyObserver.changeCurrentObserver(callback)

/**
 * 在同一个批次中执行多次写入。
 *
 * 关键设计点：
 * - 用 [TrackingContext.batchDepth] 记录嵌套层级
 * - 批次内只标记脏，不调度 effect；只有最外层结束时才触发一次 [scheduleFlush]
 * - 使用 finally 保证异常路径也能正确回退计数器
 *
 * @param callback 需要合并写入的代码块
 * @author lignting
 * @since 0.0.1
 */
fun batch(callback: () -> Unit) {
    TrackingContext.batchDepth++
    try {
        callback()
    } finally {
        TrackingContext.batchDepth--
        if (TrackingContext.batchDepth == 0) {
            // 最外层 batch 结束，调度所有积压的 effect
            scheduleFlush()
        }
    }
}
