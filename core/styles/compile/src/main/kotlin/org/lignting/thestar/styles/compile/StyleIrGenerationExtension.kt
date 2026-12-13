package org.lignting.thestar.styles.compile

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrFunctionExpression
import org.jetbrains.kotlin.ir.expressions.impl.IrConstImpl
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.fqNameWhenAvailable
import org.jetbrains.kotlin.ir.visitors.IrTransformer
import java.io.File

/**
 * 样式提取的 IR 扩展。
 *
 * 做四件事：
 * 1. 找到 `style {}` 调用，取出 lambda 体；
 * 2. 把每条属性赋值折叠成 CSS 声明；
 * 3. 由声明内容算类名，写到 `styles.css`；
 * 4. 把 `style {}` 调用整体替换成 `Style` 类型的类名常量，并清空 lambda 体，
 *    让产物里不再有 setter 调用。
 *
 * 关键设计点：
 * - 用 [IrTransformer] 而不是只读 visitor：Kotlin 2.2 的 IR 没有 `replaceWith` 扩展，
 *   替换必须由 transformer 的返回值完成
 * - `Style` 是 value class，IR 类型就是 `Style`、底层值是 `String`，
 *   所以直接用字符串常量替换调用点，不需要再建构造调用
 * - 识别失败一律抛异常中断编译，不静默跳过——核心目的是证伪，不能粉饰
 * - 产物按类名排序写，为后续「两次构建逐字节一致」预留确定性
 *
 * @param configuration 编译器配置，含 [STYLE_OUTPUT_DIR]
 * @author lignting
 * @since 0.0.1
 */
class StyleIrGenerationExtension(
    private val configuration: CompilerConfiguration,
) : IrGenerationExtension {

    /**
     * 编译期入口。
     *
     * 关键设计点：输出目录不存在时直接返回，不写任何东西——
     * 让「没传参数」表现为没有产物，而不是写到当前工作目录。
     *
     * @param moduleFragment 当前编译单元的 IR 模块
     * @param pluginContext 插件上下文，用于查符号与类型
     */
    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        val outputDir = configuration.get(STYLE_OUTPUT_DIR)?.let(::File) ?: return

        val rules = linkedMapOf<String, List<StyleDeclaration>>()
        val transformer = object : IrTransformer<Unit>() {
            @OptIn(UnsafeDuringIrConstructionAPI::class)
            override fun visitCall(expression: IrCall, data: Unit): IrExpression {
                expression.transformChildren(this, data)
                if (expression.symbol.owner.fqNameWhenAvailable?.asString() != STYLE_ENTRY_FQ) {
                    return expression
                }
                val declarations = extractDeclarations(expression)
                val className = classNameFor(declarations)
                rules[className] = declarations
                return styleConstant(expression, className)
            }
        }
        moduleFragment.files.forEach { file -> file.accept(transformer, Unit) }

        outputDir.mkdirs()
        outputDir.resolve("styles.css").writeText(renderCss(rules))
    }

    /**
     * 取出 `style {}` 块的声明，并清空 lambda 体。
     *
     * 清空是零残留的一部分：即使调用点被替换成常量，lambda 函数体也不该留下 setter 调用。
     */
    private fun extractDeclarations(call: IrCall): List<StyleDeclaration> {
        val block = call.arguments.getOrNull(0) as? IrFunctionExpression
            ?: error("style {} block must be a lambda expression")
        val body = block.function.body as? IrBlockBody
            ?: error("style {} block must have a block body")
        val declarations = body.statements.map { statement -> foldDeclaration(statement) }
        body.statements.clear()
        return declarations
    }

    /**
     * 生成类名常量，类型沿用原调用的 `Style`。
     *
     * 关键设计点：`Style` 是 value class，IR 里类型不变、底层值就是字符串，
     * 因此字符串常量可以合法占据该位置，并让 JS 后端内联成字面量。
     */
    private fun styleConstant(original: IrCall, className: String): IrExpression =
        IrConstImpl.string(original.startOffset, original.endOffset, original.type, className)

    /** 渲染 CSS；规则按类名排序，保证同一批声明得到逐字节稳定的产物。 */
    private fun renderCss(rules: Map<String, List<StyleDeclaration>>): String = buildString {
        rules.entries.sortedBy { it.key }.forEach { (className, declarations) ->
            append('.').append(className).append('{')
            declarations.forEach { declaration ->
                append(declaration.property).append(':').append(declaration.value).append(';')
            }
            append('}').append('\n')
        }
    }
}
