package org.lignting.thestar.styles.compile

import org.jetbrains.kotlin.ir.IrStatement
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrConstructorCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.util.fqNameWhenAvailable
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.parentAsClass

/** `style {}` 入口的完全限定名；识别规则以它为准。 */
internal const val STYLE_ENTRY_FQ: String = "org.lignting.thestar.styles.style"

/** `4.px` 这类单位扩展属性的 getter 完全限定名。 */
private const val PX_GETTER_FQ: String = "org.lignting.thestar.styles.<get-px>"

/** `50.percent` 这类单位扩展属性的 getter 完全限定名。 */
private const val PERCENT_GETTER_FQ: String = "org.lignting.thestar.styles.<get-percent>"

/** 颜色构造器的完全限定名。 */
private const val COLOR_CLASS_FQ: String = "org.lignting.thestar.styles.Color"

/** 长度构造器的完全限定名。 */
private const val LENGTH_CLASS_FQ: String = "org.lignting.thestar.styles.Length"

/**
 * 从一条属性赋值语句里折叠出 CSS 声明。
 *
 * 关键设计点：
 * - 只接受属性 setter 调用；普通语句、嵌套块一律报错，不静默跳过
 * - setter 的真实名字是 `<set-padding>`，属性名必须从
 *   `correspondingPropertySymbol` 取，不能从函数名截字符串
 *
 * @param statement `style {}` 块内的一条语句
 * @return 折叠后的声明
 * @throws IllegalStateException 语句不是可折叠的属性赋值时
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
internal fun foldDeclaration(statement: IrStatement): StyleDeclaration {
    val setter = statement as? IrCall
        ?: error("style declaration must be a property assignment, got ${statement::class.simpleName}")
    val property = setter.symbol.owner.correspondingPropertySymbol?.owner?.name?.asString()
        ?: error("style declaration is not a property setter: ${setter.symbol.owner.name}")
    val value = setter.arguments.getOrNull(1)
        ?: error("style declaration '$property' has no value argument")
    return StyleDeclaration(property.toCssPropertyName(), foldValue(value, property))
}

/**
 * 把右值折叠成 CSS 文本。
 *
 * @param expression 属性赋值的右值
 * @param property 属性名，仅用于错误信息
 * @return CSS 值文本
 * @throws IllegalStateException 右值不是已知的可折叠形态时
 */
internal fun foldValue(expression: IrExpression, property: String): String = when (expression) {
    is IrConst -> expression.value.toString()
    is IrConstructorCall -> foldConstructor(expression, property)
    is IrCall -> foldGetter(expression, property)
    else -> error("style declaration '$property' is not foldable: ${expression::class.simpleName}")
}

/** 折叠 `4.px` / `50.percent` 这类单位扩展属性的 getter。 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun foldGetter(call: IrCall, property: String): String {
    val fqName = call.symbol.owner.fqNameWhenAvailable?.asString()
        ?: error("style declaration '$property' calls an unknown getter")
    val receiver = call.arguments.getOrNull(0) as? IrConst
        ?: error("style declaration '$property' has a non-constant receiver")
    return when (fqName) {
        PX_GETTER_FQ -> "${receiver.value}px"
        PERCENT_GETTER_FQ -> "${receiver.value}%"
        else -> error("style declaration '$property' uses an unsupported unit getter: $fqName")
    }
}

/** 折叠 `Color("#333")` / `Length("4px")` 这类构造器。 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun foldConstructor(call: IrConstructorCall, property: String): String {
    val className = call.symbol.owner.parentAsClass.fqNameWhenAvailable?.asString()
        ?: error("style declaration '$property' constructs an unknown class")
    val argument = call.arguments.getOrNull(0) as? IrConst
        ?: error("style declaration '$property' has a non-constant constructor argument")
    return when (className) {
        COLOR_CLASS_FQ, LENGTH_CLASS_FQ -> argument.value.toString()
        else -> error("style declaration '$property' uses an unsupported value type: $className")
    }
}
