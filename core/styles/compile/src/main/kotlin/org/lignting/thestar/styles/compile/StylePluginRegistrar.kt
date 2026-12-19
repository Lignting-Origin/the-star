package org.lignting.thestar.styles.compile

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.compiler.plugin.AbstractCliOption
import org.jetbrains.kotlin.compiler.plugin.CliOption
import org.jetbrains.kotlin.compiler.plugin.CliOptionProcessingException
import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfigurationKey

/** 插件 id；Gradle 侧 `-P plugin:<id>:<key>=<value>` 里的 id 必须与它一致。 */
const val STYLE_PLUGIN_ID: String = "org.lignting.thestar.style"

/** 产物输出目录，由 Gradle 侧传入；约定位于模块的 `build/` 下。 */
val STYLE_OUTPUT_DIR: CompilerConfigurationKey<String> =
    CompilerConfigurationKey.create("the-star styles artifact output directory")

/**
 * 命令行选项解析器。
 *
 * 关键设计点：只暴露一个必填的 `outputDir`，产物目录是编译产物、
 * 必须由构建侧决定，编译器插件不应该自己猜。
 *
 * @author lignting
 * @since 0.0.1
 */
@OptIn(ExperimentalCompilerApi::class)
class StyleCommandLineProcessor : CommandLineProcessor {

    /** 插件 id；与 Gradle 侧 `-P plugin:<id>:...` 中的 id 一致。 */
    override val pluginId: String = STYLE_PLUGIN_ID

    /** 声明的命令行选项集合：唯一必填的 `outputDir`。 */
    override val pluginOptions: Collection<AbstractCliOption> = listOf(
        CliOption(
            optionName = "outputDir",
            valueDescription = "<path>",
            description = "directory the styles compiler plugin writes its artifacts to",
            required = true,
            allowMultipleOccurrences = false,
        ),
    )

    /**
     * 解析并保存插件选项。
     *
     * 关键设计点：只接受 `outputDir`，其余选项直接抛
     * [CliOptionProcessingException]；值写入 [STYLE_OUTPUT_DIR]。
     *
     * @param option 被解析的命令行选项
     * @param value 选项的字符串值
     * @param configuration 编译器配置，写入 [STYLE_OUTPUT_DIR]
     * @throws CliOptionProcessingException 选项名不受支持时
     */
    override fun processOption(
        option: AbstractCliOption,
        value: String,
        configuration: CompilerConfiguration,
    ) {
        when (option.optionName) {
            "outputDir" -> configuration.put(STYLE_OUTPUT_DIR, value)
            else -> throw CliOptionProcessingException("unsupported option: ${option.optionName}")
        }
    }
}

/**
 * 插件注册入口：把 IR 扩展挂到编译流程上。
 *
 * 关键设计点：支持 K2；注册阶段只做挂载，所有分析在 [StyleIrGenerationExtension] 里完成。
 *
 * @author lignting
 * @since 0.0.1
 */
@OptIn(ExperimentalCompilerApi::class)
class StylePluginRegistrar : CompilerPluginRegistrar() {

    // Kotlin 2.2 的 CompilerPluginRegistrar 没有 pluginId 属性（2.4 才加），
    // 插件 id 只由 CommandLineProcessor 暴露。
    /** 是否支持 K2；固定为 `true`。 */
    override val supportsK2: Boolean = true

    /**
     * 注册 IR 扩展。
     *
     * 关键设计点：只把 [StyleIrGenerationExtension] 挂到编译流程，所有分析在扩展内部完成。
     *
     * @param configuration 编译器配置，传给 [StyleIrGenerationExtension]
     */
    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        IrGenerationExtension.registerExtension(StyleIrGenerationExtension(configuration))
    }
}
