import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

plugins {
    kotlin("multiplatform")
}

kotlin {
    js(IR) {
        browser {
            commonWebpackConfig {
                outputFileName = "styles.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        jsMain.dependencies {
            implementation(project(":core:styles"))
        }
    }
}

// 把编译器插件挂到 JS 编译的插件类路径上。KMP/JS 的配置名是
// `kotlinCompilerPluginClasspathJsMain`，与 KGP 按 target 生成的配置一致。
// 子项目任务尚未注册时 `tasks.named` 会失败，先触发它的配置阶段。
evaluationDependsOn(":core:styles:compile")
val compilerPluginJar = project(":core:styles:compile").tasks.named<Jar>("jar")

dependencies {
    add("kotlinCompilerPluginClasspathJsMain", files(compilerPluginJar))
}

// 产物目录在配置期取好；task 闭包内不再捕获 Project，避免配置缓存序列化失败。
val styleOutputDir: String = layout.buildDirectory.get().asFile.resolve("style").absolutePath

tasks.withType<KotlinCompilationTask<*>>().configureEach {
    compilerOptions.freeCompilerArgs.addAll(
        "-P", "plugin:org.lignting.thestar.style:outputDir=$styleOutputDir",
    )
}
