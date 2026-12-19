package org.lignting.thestar.styles.compile

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.impl.IrConstImpl
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.fqNameWhenAvailable
import org.jetbrains.kotlin.ir.visitors.IrTransformer
import java.io.File

/**
 * 样式提取的 IR 扩展。
 *
 * 做四件事：
 * 1. 找到会被运行时使用的 `style {}` 调用，取出 lambda 体；
 * 2. 递归展开声明 helper、折叠每条属性赋值并校验值；
 * 3. 由声明内容算类名，按类名稳定排序写到 `styles.css`；
 * 4. 把 `style {}` 调用整体替换成 `Style` 类型的类名常量，并清空 lambda 体，
 *    让产物里不再有 setter 调用。
 *
 * 关键设计点：
 * - 用 [IrTransformer] 而不是只读 visitor：Kotlin 2.2 的 IR 没有 `replaceWith` 扩展，
 *   替换必须由 transformer 的返回值完成
 * - `Style` 是 value class，IR 类型就是 `Style`、底层值是 `String`，
 *   所以直接用字符串常量替换调用点，不需要再建构造调用
 * - 识别失败一律抛异常中断编译，不静默跳过
 * - 未被引用的 `style {}` 调用同样被替换成常量，但不写 CSS 规则
 * - 每次编译覆盖写 `styles.css`，规则按类名排序、声明保持源码顺序，
 *   同一源码两次构建产物逐字节一致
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
        val unusedStyleCalls = findUnusedStyleCalls(moduleFragment)

        val rules = sortedMapOf<String, List<StyleDeclaration>>()
        var currentFile: IrFile? = null
        val transformer = object : IrTransformer<Unit>() {
            /**
             * 识别 `style {}` 调用并完成替换。
             *
             * 关键设计点：未被引用的调用也替换成常量，只是不进入规则表。
             */
            @OptIn(UnsafeDuringIrConstructionAPI::class)
            override fun visitCall(expression: IrCall, data: Unit): IrExpression {
                expression.transformChildren(this, data)
                if (expression.symbol.owner.fqNameWhenAvailable?.asString() != STYLE_ENTRY_FQ) {
                    return expression
                }
                if (expression in unusedStyleCalls) {
                    return styleConstant(expression, classNameFor(emptyList()))
                }
                val declarations = foldStyleBlock(expression, currentFile)
                val className = classNameFor(declarations)
                rules[className] = declarations
                return styleConstant(expression, className)
            }
        }
        moduleFragment.files.forEach { file ->
            currentFile = file
            file.accept(transformer, Unit)
        }

        outputDir.mkdirs()
        outputDir.resolve("styles.css").writeText(renderCss(rules))
    }

    /**
     * 生成类名常量，类型沿用原调用的 `Style`。
     *
     * 关键设计点：`Style` 是 value class，IR 里类型不变、底层值就是字符串，
     * 因此字符串常量可以合法占据该位置，并让 JS 后端内联成字面量。
     *
     * @param original 原始 `style {}` 调用
     * @param className 折叠得到的类名
     * @return 替换后的字符串常量表达式
     */
    private fun styleConstant(original: IrCall, className: String): IrExpression =
        IrConstImpl.string(original.startOffset, original.endOffset, original.type, className)

    /**
     * 渲染 CSS；规则按类名排序，声明保持源码顺序，保证产物逐字节稳定。
     *
     * @param rules 类名到声明的映射
     * @return CSS 文本；没有规则时为空串
     */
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
