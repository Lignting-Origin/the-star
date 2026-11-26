package org.lignting.thestar.reactive

/**
 * 订阅句柄。调用 [dispose] 取消订阅，可重复调用。
 */
class Disposable(private val onDispose: () -> Unit = {}) {

    private var disposed = false

    val isDisposed: Boolean get() = disposed

    fun dispose() {
        if (disposed) return
        disposed = true
        onDispose()
    }

    companion object {
        /** 把多个订阅打包成一个，方便一次性释放。 */
        fun composite(vararg disposables: Disposable): Disposable =
            Disposable { disposables.forEach { it.dispose() } }
    }
}

/**
 * 只读响应式值。
 *
 * 订阅约定：[subscribe] 会立即回调一次当前值，之后每次值变化再回调。
 * 构造器为 internal，库外不能自行实现。
 */
abstract class ReadonlySignal<T> internal constructor() {

    /** 当前值。在 [computed] / [effect] 的计算过程中读取会自动建立依赖。 */
    abstract val value: T

    /** 订阅值变化；订阅时立即收到一次当前值。 */
    abstract fun subscribe(observer: (T) -> Unit): Disposable
}

/**
 * 可读写的信号，是响应式图中的唯一可变源。
 */
class Signal<T>(initial: T) : ReadonlySignal<T>() {

    private val observers = LinkedHashSet<(T) -> Unit>()
    private var current: T = initial

    override var value: T
        get() {
            trackRead(this)
            return current
        }
        set(newValue) {
            if (current == newValue) return
            current = newValue
            // 先复制快照，允许回调里取消订阅
            observers.toList().forEach { it(newValue) }
        }

    /** 用函数更新值，等价于 `value = transform(value)`。 */
    fun update(transform: (T) -> T) {
        value = transform(value)
    }

    override fun subscribe(observer: (T) -> Unit): Disposable {
        observers += observer
        observer(current)
        return Disposable { observers -= observer }
    }
}

/**
 * 由其他信号推导出来的值：惰性计算、带缓存，依赖变化时自动重算。
 */
internal class Computed<T>(private val compute: () -> T) : ReadonlySignal<T>() {

    private val observers = LinkedHashSet<(T) -> Unit>()
    private val dependencies = mutableListOf<Disposable>()
    private val collected = LinkedHashSet<ReadonlySignal<*>>()

    private var cached: T? = null
    private var hasValue = false
    private var evaluating = false
    private var disposed = false

    override val value: T
        get() {
            trackRead(this)
            if (!hasValue) {
                check(!evaluating) { "检测到循环依赖：computed 不能直接或间接依赖自身" }
                evaluate()
            }
            return cachedValue()
        }

    override fun subscribe(observer: (T) -> Unit): Disposable {
        val currentValue = value
        observers += observer
        observer(currentValue)
        return Disposable { observers -= observer }
    }

    /** 由 [trackRead] 调用，记录本次计算读取到的依赖。 */
    internal fun collect(source: ReadonlySignal<*>) {
        if (evaluating) collected += source
    }

    private fun invalidate() {
        if (disposed || evaluating || !hasValue) return
        if (evaluate()) notifyObservers()
    }

    /** 重算并返回值是否真的发生变化。 */
    private fun evaluate(): Boolean {
        // 先断开旧依赖，避免重算过程被自己触发
        dependencies.forEach { it.dispose() }
        dependencies.clear()
        collected.clear()

        evaluating = true
        evaluationStack.addLast(this)
        val next = try {
            compute()
        } finally {
            evaluationStack.removeLast()
            evaluating = false
        }

        val changed = !hasValue || cached != next
        cached = next
        hasValue = true

        // 订阅新依赖。subscribe 会立即回调一次，第一次回调用于跳过这次推送。
        collected.forEach { source ->
            var initial = true
            dependencies += source.subscribe {
                if (initial) initial = false else invalidate()
            }
        }
        return changed
    }

    private fun notifyObservers() {
        val currentValue = cachedValue()
        observers.toList().forEach { it(currentValue) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun cachedValue(): T = cached as T

    internal fun dispose() {
        if (disposed) return
        disposed = true
        dependencies.forEach { it.dispose() }
        dependencies.clear()
        observers.clear()
    }
}

private val evaluationStack = ArrayDeque<Computed<*>>()

/** 记录一次读取：若当前正在计算某个 [Computed]，就把 [source] 记成它的依赖。 */
internal fun trackRead(source: ReadonlySignal<*>) {
    evaluationStack.lastOrNull()?.collect(source)
}

/** 创建一个由 [compute] 推导的只读信号。 */
fun <T> computed(compute: () -> T): ReadonlySignal<T> = Computed(compute)

/**
 * 副作用：立即执行一次 [block]，之后 block 读取过的信号变化时自动重跑。
 * 返回的 [Disposable] 用于停止监听。
 */
fun effect(block: () -> Unit): Disposable {
    val computation = Computed(block)
    computation.value
    return Disposable { computation.dispose() }
}
