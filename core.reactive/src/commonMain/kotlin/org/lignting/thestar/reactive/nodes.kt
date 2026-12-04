package org.lignting.thestar.reactive

/**
 * 基础节点类型
 * @author lignting
 * @since 0.0.1-SNAPSHOT
 */
interface Node {
    fun dirty()
}

/**
 * 消费者节点类型
 * @author lignting
 * @since 0.0.1-SNAPSHOT
 */
interface ConsumerNode : Node {
}

interface ProducerNode<T> : Node {
    val next: Set<Node>
    override fun dirty() {}
}

interface WritableNode<T> : ProducerNode<T> {
    override fun dirty() {}
}

class SignalNode<T>(initialValue: T) {
    var value: T = initialValue
        private set

    fun set(newValue: T) {
        value = newValue
    }
}