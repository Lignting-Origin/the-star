package org.lignting.thestar.styles.compile

import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.IrStatement
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrConstructorCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrFunctionExpression
import org.jetbrains.kotlin.ir.expressions.IrGetField
import org.jetbrains.kotlin.ir.expressions.IrGetValue
import org.jetbrains.kotlin.ir.expressions.IrTypeOperatorCall
import org.jetbrains.kotlin.ir.symbols.IrFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrValueSymbol
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.fqNameWhenAvailable
import org.jetbrains.kotlin.ir.util.fileOrNull
import org.jetbrains.kotlin.ir.util.parentAsClass

/** `style {}` 入口的完全限定名；识别规则以它为准。 */
internal const val STYLE_ENTRY_FQ: String = "org.lignting.thestar.styles.style"

/** 样式属性接收者的完全限定名；只有它的属性 setter 能成为 CSS 声明。 */
private const val STYLE_SCOPE_FQ: String = "org.lignting.thestar.styles.StyleScope"

/** `4.px` 这类单位扩展属性的 getter 完全限定名。 */
private const val PX_GETTER_FQ: String = "org.lignting.thestar.styles.<get-px>"

/** `50.percent` 这类单位扩展属性的 getter 完全限定名。 */
private const val PERCENT_GETTER_FQ: String = "org.lignting.thestar.styles.<get-percent>"

/** 颜色构造器的完全限定名。 */
private const val COLOR_CLASS_FQ: String = "org.lignting.thestar.styles.Color"

/** 长度构造器的完全限定名。 */
private const val LENGTH_CLASS_FQ: String = "org.lignting.thestar.styles.Length"

/** 会截断或伪造生成 CSS 规则的值字符。 */
private const val UNSAFE_CSS_VALUE_CHARS: String = ";{}\n\r"

/**
 * helper 函数参数在调用点的绑定：右值表达式连同它的源文件与求值环境一起保存。
 *
 * 关键设计点：参数表达式必须在调用方的环境里求值，不能拿被调函数的环境去解读，
 * 否则嵌套 helper 会把调用方的变量读错。
 *
 * @property expression 调用点传入的实参表达式
 * @property file 实参所在的源文件，用于错误定位
 * @property environment 实参求值时应使用的调用方参数环境
 * @author lignting
 * @since 0.0.1
 */
internal class FoldBinding(
    val expression: IrExpression,
    val file: IrFile?,
    val environment: FoldEnvironment?,
)

/**
 * 一层函数参数绑定表。
 *
 * @param bindings 参数符号到调用点实参的映射
 * @author lignting
 * @since 0.0.1
 */
internal class FoldEnvironment(
    private val bindings: Map<IrValueSymbol, FoldBinding>,
) {

    /**
     * 查找参数绑定。
     *
     * @param symbol 被读取的参数符号
     * @return 对应绑定；不是当前层参数时返回 null
     */
    fun resolve(symbol: IrValueSymbol): FoldBinding? = bindings[symbol]
}

/**
 * 把一个 `style {}` 调用折叠成 CSS 声明列表。
 *
 * 关键设计点：
 * - 块内只接受 `StyleScope` 属性赋值与声明封装 helper 调用；其他语句显式失败
 * - `style {}` 的 lambda 体在折叠后整体清空，调用点由扩展替换为类名常量
 *
 * @param call `style {}` 调用表达式
 * @param file 调用点所在源文件
 * @return 按源码顺序排列的声明
 * @throws IllegalStateException 块内出现不可折叠的语句或右值时
 * @author lignting
 * @since 0.0.1
 */
internal fun foldStyleBlock(call: IrCall, file: IrFile?): List<StyleDeclaration> {
    val block = call.arguments.getOrNull(0) as? IrFunctionExpression
        ?: failAt(file, call.startOffset, "style {} block must be a lambda expression")
    val statements = blockStatements(block.function, file, "style {} block")
    val declarations = foldStatements(statements, file, environment = null, activeFunctions = emptySet())
    (block.function.body as IrBlockBody).statements.clear()
    return declarations
}

/**
 * 取出函数体的语句列表。
 *
 * @param function 待读取函数
 * @param file 错误定位使用的源文件
 * @param label 错误信息里的函数称呼
 * @return 函数体语句
 * @throws IllegalStateException 函数体不是块体时
 */
private fun blockStatements(function: IrFunction, file: IrFile?, label: String): List<IrStatement> =
    when (val body = function.body) {
        is IrBlockBody -> body.statements
        else -> failAt(
            file,
            function.startOffset,
            "$label must have a block body, got ${body?.let { it::class.simpleName } ?: "no body"}",
        )
    }

/**
 * 按顺序折叠一组语句。
 *
 * @param statements 待折叠语句
 * @param file 这些语句所在的源文件
 * @param environment 当前参数环境
 * @param activeFunctions 正在展开的 helper 链，用于检测递归
 * @return 折叠出的声明
 */
private fun foldStatements(
    statements: List<IrStatement>,
    file: IrFile?,
    environment: FoldEnvironment?,
    activeFunctions: Set<IrFunctionSymbol>,
): List<StyleDeclaration> = buildList {
    statements.forEach { statement ->
        addAll(foldStatement(statement, file, environment, activeFunctions))
    }
}

/**
 * 折叠单条语句：StyleScope 属性赋值产出声明，helper 调用递归展开函数体。
 *
 * 关键设计点：
 * - setter 的真实名字是 `<set-padding>`，属性名必须从 `correspondingPropertySymbol` 取
 * - 只认 `StyleScope` 的属性，避免把其他类型的 setter 误当 CSS 声明
 *
 * @param statement `style {}` 或 helper 体内的一条语句
 * @param file 语句所在的源文件
 * @param environment 当前参数环境
 * @param activeFunctions 正在展开的 helper 链
 * @return 折叠出的声明
 * @throws IllegalStateException 语句不是可折叠的属性赋值或 helper 调用时
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun foldStatement(
    statement: IrStatement,
    file: IrFile?,
    environment: FoldEnvironment?,
    activeFunctions: Set<IrFunctionSymbol>,
): List<StyleDeclaration> {
    val call = statement as? IrCall
        ?: failAt(
            file,
            statement.startOffset,
            "style declaration must be a property assignment or a helper call, got ${statement::class.simpleName}",
        )
    val property = call.symbol.owner.correspondingPropertySymbol?.owner
    if (property != null) {
        if (!property.isStyleScopeProperty()) {
            failAt(
                file,
                call.startOffset,
                "style declaration '${property.name}' is not a property of StyleScope",
            )
        }
        val propertyName = property.name.asString()
        val value = call.valueArgument()
            ?: failAt(file, call.startOffset, "style declaration '$propertyName' has no value argument")
        val cssValue = foldValue(value, file, environment, propertyName)
        validateCssValue(cssValue, propertyName, call, file)
        return listOf(StyleDeclaration(propertyName.toCssPropertyName(), cssValue))
    }
    return expandHelper(call, file, environment, activeFunctions)
}

/**
 * 判断属性是否声明在 `StyleScope` 上。
 *
 * @return 属性所属类是 `StyleScope` 时为 true
 */
private fun IrProperty.isStyleScopeProperty(): Boolean =
    (parent as? IrClass)?.fqNameWhenAvailable?.asString() == STYLE_SCOPE_FQ

/**
 * 取属性 setter 调用的值参数。
 *
 * @return 值实参；调用缺少值参数时为 null
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun IrCall.valueArgument(): IrExpression? {
    val parameter = symbol.owner.parameters.lastOrNull { it.kind == IrParameterKind.Regular } ?: return null
    return arguments.getOrNull(parameter.indexInParameters)
}

/**
 * 展开 helper 调用：把被调函数体按调用点参数绑定重新折叠。
 *
 * 关键设计点：
 * - 被调函数体可来自同模块任意文件，错误定位使用函数所在文件
 * - 值参数绑定到调用点实参表达式，实参保留调用方环境
 * - 递归 helper 显式失败，不无限展开
 *
 * @param call helper 调用表达式
 * @param file 调用点所在源文件
 * @param environment 调用方参数环境
 * @param activeFunctions 正在展开的 helper 链
 * @return helper 体内折叠出的声明
 * @throws IllegalStateException helper 无函数体、缺实参、递归或函数体形态不支持时
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun expandHelper(
    call: IrCall,
    file: IrFile?,
    environment: FoldEnvironment?,
    activeFunctions: Set<IrFunctionSymbol>,
): List<StyleDeclaration> {
    val helper = call.symbol.owner
    val helperName = helper.name.asString()
    if (helper.symbol in activeFunctions) {
        failAt(file, call.startOffset, "style helper '$helperName' is recursive and cannot be folded")
    }
    val body = helper.body
        ?: failAt(file, call.startOffset, "style helper '$helperName' has no available body")
    val bindings = mutableMapOf<IrValueSymbol, FoldBinding>()
    helper.parameters.filter { it.kind == IrParameterKind.Regular }.forEach { parameter ->
        val argument = call.arguments.getOrNull(parameter.indexInParameters)
            ?: failAt(
                file,
                call.startOffset,
                "style helper '$helperName' is missing argument '${parameter.name}'",
            )
        bindings[parameter.symbol] = FoldBinding(argument, file, environment)
    }
    val helperFile = helper.fileOrNull
    val statements = when (body) {
        is IrBlockBody -> body.statements
        else -> failAt(helperFile, helper.startOffset, "style helper '$helperName' must have a block body")
    }
    return foldStatements(
        statements,
        helperFile,
        FoldEnvironment(bindings),
        activeFunctions + helper.symbol,
    )
}

/**
 * 把右值折叠成 CSS 文本。
 *
 * 关键设计点：失败按「变量 / 函数返回值 / 非白名单类型」给出不同原因，
 * 每条错误都带声明名与源位置。
 *
 * @param expression 属性赋值的右值或 helper 参数实参
 * @param file 表达式所在源文件
 * @param environment 当前参数环境
 * @param property 当前正在折叠的声明名，仅用于错误信息
 * @return CSS 值文本
 * @throws IllegalStateException 右值不是已知的可折叠形态时
 */
internal fun foldValue(
    expression: IrExpression,
    file: IrFile?,
    environment: FoldEnvironment?,
    property: String,
): String = when (expression) {
    is IrConst -> expression.value.toString()
    is IrGetValue -> {
        val binding = environment?.resolve(expression.symbol)
        if (binding != null) {
            foldValue(binding.expression, binding.file, binding.environment, property)
        } else {
            val name = expression.symbol.owner.name.asString()
            failAt(file, expression.startOffset, "style declaration '$property' cannot fold variable '$name'")
        }
    }
    is IrGetField -> {
        val name = expression.symbol.owner.name.asString()
        failAt(file, expression.startOffset, "style declaration '$property' cannot fold variable '$name'")
    }
    is IrConstructorCall -> foldConstructor(expression, file, environment, property)
    is IrCall -> foldCall(expression, file, environment, property)
    is IrTypeOperatorCall -> foldValue(expression.argument, file, environment, property)
    else -> failAt(
        file,
        expression.startOffset,
        "style declaration '$property' is not foldable: ${expression::class.simpleName}",
    )
}

/**
 * 折叠 `Color("#333")` / `Length("4px")` 这类白名单构造器。
 *
 * @param call 构造调用
 * @param file 表达式所在源文件
 * @param environment 当前参数环境
 * @param property 声明名，仅用于错误信息
 * @return CSS 值文本
 * @throws IllegalStateException 构造器不属于白名单或参数不可折叠时
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun foldConstructor(
    call: IrConstructorCall,
    file: IrFile?,
    environment: FoldEnvironment?,
    property: String,
): String {
    val className = call.symbol.owner.parentAsClass.fqNameWhenAvailable?.asString()
        ?: failAt(file, call.startOffset, "style declaration '$property' constructs an unknown class")
    if (className != COLOR_CLASS_FQ && className != LENGTH_CLASS_FQ) {
        failAt(
            file,
            call.startOffset,
            "style declaration '$property' uses a non-whitelisted value type '$className'",
        )
    }
    val argument = call.arguments.getOrNull(0)
        ?: failAt(file, call.startOffset, "style declaration '$property' constructor '$className' has no value argument")
    val value = foldValue(argument, file, environment, property)
    validateCssValue(value, property, call, file)
    return value
}

/**
 * 折叠单位 getter 与值类属性读取。
 *
 * 关键设计点：
 * - `4.px` / `50.percent` 的接收者先按统一规则折叠，再拼单位
 * - 用户值类 `Spacing(4.px).value` 通过构造器与其单属性解包，不产生运行时构造
 *
 * @param call getter 调用
 * @param file 表达式所在源文件
 * @param environment 当前参数环境
 * @param property 声明名，仅用于错误信息
 * @return CSS 值文本
 * @throws IllegalStateException getter 不受支持或接收者不可折叠时
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun foldCall(
    call: IrCall,
    file: IrFile?,
    environment: FoldEnvironment?,
    property: String,
): String {
    val owner = call.symbol.owner
    return when (owner.fqNameWhenAvailable?.asString()) {
        PX_GETTER_FQ -> foldUnitValue(call, file, environment, property, "px")
        PERCENT_GETTER_FQ -> foldUnitValue(call, file, environment, property, "%")
        else -> foldPropertyGetter(call, file, environment, property)
    }
}

/**
 * 取调用表达式的接收者实参：优先扩展接收者，其次成员派发接收者。
 *
 * 关键设计点：Kotlin 2.2 已废弃旧的 `dispatchReceiver` / `extensionReceiver` 属性，
 * 改为通过函数参数表里的参数种类找到对应实参槽位。
 *
 * @return 接收者表达式；调用没有接收者时为 null
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun IrCall.receiverExpression(): IrExpression? {
    val parameters = symbol.owner.parameters
    val receiver = parameters.firstOrNull { it.kind == IrParameterKind.ExtensionReceiver }
        ?: parameters.firstOrNull { it.kind == IrParameterKind.DispatchReceiver }
        ?: return null
    return arguments.getOrNull(receiver.indexInParameters)
}

/**
 * 折叠 `4.px` / `50.percent` 这类单位 getter。
 *
 * @param call 单位 getter 调用
 * @param file 表达式所在源文件
 * @param environment 当前参数环境
 * @param property 声明名，仅用于错误信息
 * @param unit 追加的 CSS 单位
 * @return 形如 `4px` / `50%` 的文本
 * @throws IllegalStateException getter 没有接收者或接收者不可折叠时
 */
private fun foldUnitValue(
    call: IrCall,
    file: IrFile?,
    environment: FoldEnvironment?,
    property: String,
    unit: String,
): String {
    val receiver = call.receiverExpression()
        ?: failAt(file, call.startOffset, "style declaration '$property' unit getter has no receiver")
    return foldValue(receiver, file, environment, property) + unit
}

/**
 * 折叠属性 getter：只支持值类的解包与 `Color` / `Length` 的自身读取。
 *
 * @param call getter 调用
 * @param file 表达式所在源文件
 * @param environment 当前参数环境
 * @param property 声明名，仅用于错误信息
 * @return CSS 值文本
 * @throws IllegalStateException getter 不是值类读取或接收者不可解包时
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun foldPropertyGetter(
    call: IrCall,
    file: IrFile?,
    environment: FoldEnvironment?,
    property: String,
): String {
    val getter = call.symbol.owner
    val propertyOwner = getter.correspondingPropertySymbol?.owner
    val receiver = call.receiverExpression()
    val ownerClass = propertyOwner?.parent as? IrClass
    if (propertyOwner != null && receiver != null && ownerClass?.isValue == true) {
        return foldValueClassProperty(call, propertyOwner, ownerClass, receiver, file, environment, property)
    }
    if (propertyOwner != null) {
        failAt(
            file,
            call.startOffset,
            "style declaration '$property' cannot fold variable '${propertyOwner.name.asString()}'",
        )
    }
    failAt(
        file,
        call.startOffset,
        "style declaration '$property' cannot fold function return value '${getter.name.asString()}()'",
    )
}

/**
 * 解包值类构造并取出其单属性。
 *
 * 关键设计点：
 * - `Color` / `Length` 的 `value` 自身读取直接折叠构造器
 * - 其他值类只支持单构造参数且属性名与参数名一致的形态，避免猜测映射
 *
 * @param call 值类属性 getter 调用
 * @param propertyOwner 被读取的属性
 * @param ownerClass 属性所属值类
 * @param receiver getter 接收者
 * @param file getter 所在源文件
 * @param environment 当前参数环境
 * @param property 声明名，仅用于错误信息
 * @return 解包后的 CSS 值文本
 * @throws IllegalStateException 接收者不是值类构造调用或值类形态不受支持时
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun foldValueClassProperty(
    call: IrCall,
    propertyOwner: IrProperty,
    ownerClass: IrClass,
    receiver: IrExpression,
    file: IrFile?,
    environment: FoldEnvironment?,
    property: String,
): String {
    val className = ownerClass.fqNameWhenAvailable?.asString()
    if ((className == COLOR_CLASS_FQ || className == LENGTH_CLASS_FQ) && propertyOwner.name.asString() == "value") {
        return foldValue(receiver, file, environment, property)
    }
    val constructor = receiver as? IrConstructorCall
        ?: failAt(
            file,
            receiver.startOffset,
            "style declaration '$property' cannot fold value class receiver '${receiver::class.simpleName}'",
        )
    val parameters = constructor.symbol.owner.parameters.filter { it.kind == IrParameterKind.Regular }
    val propertyName = propertyOwner.name.asString()
    if (constructor.symbol.owner.parentAsClass.symbol != ownerClass.symbol ||
        parameters.size != 1 ||
        parameters[0].name.asString() != propertyName
    ) {
        failAt(
            file,
            call.startOffset,
            "style declaration '$property' reads unsupported property '$propertyName' of value class '$className'",
        )
    }
    val argument = constructor.arguments.getOrNull(0)
        ?: failAt(file, constructor.startOffset, "style declaration '$property' value class '$className' has no value argument")
    val value = foldValue(argument, file, environment, property)
    validateCssValue(value, property, call, file)
    return value
}

/**
 * 校验折叠出的 CSS 值不会截断或伪造规则。
 *
 * 关键设计点：分号、花括号与换行能结束当前声明或规则，注释符能吞掉后续规则；
 * 这些字符一律拒绝，错误信息不回显导致注入的完整值以外的额外上下文。
 *
 * @param value 折叠出的 CSS 值
 * @param property 声明名，仅用于错误信息
 * @param node 出错节点，用于定位
 * @param file 出错节点所在源文件
 * @throws IllegalStateException 值包含破坏 CSS 结构的字符或为空时
 */
private fun validateCssValue(value: String, property: String, node: IrElement, file: IrFile?) {
    val unsafe = value.isEmpty() ||
        value.any { char -> char in UNSAFE_CSS_VALUE_CHARS } ||
        "/*" in value ||
        "*/" in value
    if (unsafe) {
        failAt(
            file,
            node.startOffset,
            "style declaration '$property' has a value that would break the generated CSS rule",
        )
    }
}

/**
 * 构造带源位置的折叠错误。
 *
 * @param file 出错节点所在源文件，未知时为 null
 * @param offset 源文件内偏移
 * @param message 具体失败原因
 * @return 永不返回
 * @throws IllegalStateException 始终抛出
 */
internal fun failAt(file: IrFile?, offset: Int, message: String): Nothing {
    val location = if (file != null) {
        val entry = file.fileEntry
        "${entry.name}:${entry.getLineNumber(offset)}"
    } else {
        "<unknown>"
    }
    error("Style folding failed at $location: $message")
}
