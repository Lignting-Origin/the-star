package org.lignting.thestar.styles.compile

import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.IrStatement
import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrVariable
import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrGetValue
import org.jetbrains.kotlin.ir.expressions.IrTypeOperatorCall
import org.jetbrains.kotlin.ir.symbols.IrValueSymbol
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.util.fqNameWhenAvailable
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid

/**
 * 找出运行时不会使用的 `style {}` 调用，供插件跳过 CSS 产出。
 *
 * 引用判据（Q1）：
 * - 句柄被读取、传参、返回或作为其他表达式的一部分使用时算引用
 * - 只赋给从未读取的局部 `val`、或作为被丢弃的表达式语句时不算引用
 *
 * 关键设计点：
 * - 只做局部变量与块体语句的使用分析；跨声明、跨模块的引用图留给 P4
 * - 必须区分函数返回值是否被丢弃：Unit 函数的最后一条语句同样不进入产物
 * - 返回值交给调用方后由 P4 的引用图结算，这里保守地不剪
 *
 * @param moduleFragment 当前编译单元
 * @return 结果不会被使用的 `style {}` 调用集合
 * @author lignting
 * @since 0.0.1
 */
internal fun findUnusedStyleCalls(moduleFragment: IrModuleFragment): Set<IrCall> {
    val usedSymbols = mutableSetOf<IrValueSymbol>()
    val reader = object : IrVisitorVoid() {
        /** 递归遍历子节点；默认访问器本身不遍历。 */
        override fun visitElement(element: IrElement) {
            element.acceptChildrenVoid(this)
        }

        /** 读取局部变量或参数即算引用。 */
        override fun visitGetValue(expression: IrGetValue) {
            usedSymbols += expression.symbol
            super.visitGetValue(expression)
        }
    }
    moduleFragment.acceptVoid(reader)

    val unused = mutableSetOf<IrCall>()
    var currentFunctionReturnsUnit = true
    val detector = object : IrVisitorVoid() {
        /** 递归遍历子节点；默认访问器本身不遍历。 */
        override fun visitElement(element: IrElement) {
            element.acceptChildrenVoid(this)
        }

        /** 进入函数时记录返回值是否为 Unit，用于判断最后一条语句是否被丢弃。 */
        override fun visitFunction(declaration: IrFunction) {
            val outerReturnsUnit = currentFunctionReturnsUnit
            currentFunctionReturnsUnit = declaration.returnType.isUnit()
            declaration.acceptChildrenVoid(this)
            currentFunctionReturnsUnit = outerReturnsUnit
        }

        /** 块体里被丢弃的 `style {}` 表达式语句不产出规则。 */
        override fun visitBlockBody(body: IrBlockBody) {
            val lastIndex = body.statements.lastIndex
            body.statements.forEachIndexed { index, statement ->
                val discarded = index != lastIndex || currentFunctionReturnsUnit
                if (discarded) {
                    val styleCall = statement.asStyleCall()
                    if (styleCall != null) {
                        unused += styleCall
                    }
                }
            }
            super.visitBlockBody(body)
        }

        /** 赋给从未读取的局部 `val` 的 `style {}` 调用不产出规则。 */
        override fun visitVariable(declaration: IrVariable) {
            val styleCall = declaration.initializer?.asStyleEntryCall()
            if (styleCall != null && declaration.symbol !in usedSymbols) {
                unused += styleCall
            }
            super.visitVariable(declaration)
        }
    }
    moduleFragment.acceptVoid(detector)
    return unused
}

/**
 * 判断调用是否是 `style {}` 入口。
 *
 * @return 被调函数完全限定名等于 [STYLE_ENTRY_FQ] 时为 true
 */
private fun IrCall.isStyleEntry(): Boolean =
    symbol.owner.fqNameWhenAvailable?.asString() == STYLE_ENTRY_FQ

/**
 * 剥掉丢弃表达式时编译器包上的类型转换，取出其中的 `style {}` 调用。
 *
 * 关键设计点：`style {}` 作为语句时 IR 会包一层类型转换（如转 Unit 的强制转换），
 * 不剥掉这一层就会把被丢弃的块误判成已引用。
 *
 * @return 剥去类型转换后命中的 `style {}` 调用；不是 `style {}` 时为 null
 */
private fun IrExpression.asStyleEntryCall(): IrCall? = when (this) {
    is IrCall -> if (isStyleEntry()) this else null
    is IrTypeOperatorCall -> argument.asStyleEntryCall()
    else -> null
}

/**
 * 把语句转换成表达式后寻找被丢弃的 `style {}` 调用。
 *
 * @return 命中的 `style {}` 调用；不是 `style {}` 语句时为 null
 */
private fun IrStatement.asStyleCall(): IrCall? = (this as? IrExpression)?.asStyleEntryCall()
