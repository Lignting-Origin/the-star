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

    override val pluginId: String = STYLE_PLUGIN_ID

    override val pluginOptions: Collection<AbstractCliOption> = listOf(
        CliOption(
            optionName = "outputDir",
            valueDescription = "<path>",
            description = "directory the styles compiler plugin writes its artifacts to",
            required = true,
            allowMultipleOccurrences = false,
        ),
    )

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
    override val supportsK2: Boolean = true

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        IrGenerationExtension.registerExtension(StyleIrGenerationExtension(configuration))
    }
}
