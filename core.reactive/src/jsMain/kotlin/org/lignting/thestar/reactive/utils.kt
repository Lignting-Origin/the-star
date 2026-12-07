package org.lignting.thestar.reactive

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.reflect.KClass

/**
 * 未初始化异常。
 *
 * 当节点在完成首次计算前被读取时抛出。
 *
 * @param message 报错信息
 * @author lignting
 * @since 0.0.1
 */
class UninitializedException(message: String) : RuntimeException(message)

/**
 * 循环依赖异常。
 *
 * 当[ObservedNode]的计算过程直接或间接读取回自身时抛出，
 * 避免无限递归最终以 StackOverflowError 收场。
 *
 * @param message 报错信息
 * @author lignting
 * @since 0.0.1
 */
class CircularDependencyException(message: String) : RuntimeException(message)

/**
 * 根据当前类返回一个未初始化异常。
 *
 * @receiver 当前类的 KClass 对象
 * @return 异常对象
 * @author lignting
 * @since 0.0.1
 */
fun <T : Any> KClass<T>.uninitializedException() =
    UninitializedException("${this.simpleName} is not initialized")

/**
 * 根据当前类返回一个循环依赖异常。
 *
 * @receiver 当前类的 KClass 对象
 * @return 异常对象
 * @author lignting
 * @since 0.0.1
 */
internal fun <T : Any> KClass<T>.circularDependencyException() =
    CircularDependencyException("Circular dependency detected: ${this.simpleName} cannot depend on itself directly or indirectly")

/**
 * [KotlinLogging]提供的统一logger接口，让用户自己去选择要打印什么层级的日志去吧
 *
 * @author lignting
 * @since 0.0.1
 */
internal val logger by lazy {
    KotlinLogging.logger {}
}
