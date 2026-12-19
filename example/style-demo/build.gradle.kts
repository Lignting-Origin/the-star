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

// 插件在编译任务里副作用写 styles.css；把目录登记为主编译任务的输出，
// 这样构建缓存命中时产物也会被恢复，verifyStyles 不会因文件缺失失败。
tasks.named("compileKotlinJs") {
    outputs.dir(styleOutputDir)
}

// 编译插件在编译期写出的样式产物；校验任务在 JS 编译后断言零残留与 CSS 内容。
tasks.register("verifyStyles") {
    group = "verification"
    description = "Verifies the styles compiler plugin output"
    dependsOn("compileProductionExecutableKotlinJs")
    val cssFile = layout.buildDirectory.file("style/styles.css")
    val jsFile = layout.buildDirectory.file(
        "compileSync/js/main/productionExecutable/kotlin/the-star-example-style-demo.js",
    )
    inputs.file(cssFile)
    inputs.file(jsFile)
    doLast {
        val css = cssFile.get().asFile.readText()
        val expected = """
            .c-639f195a{width:75%;color:#abcdef;}
            .c-b8da36a1{margin:8px;padding:4px;}
            .c-bf48226d{margin:8px;margin-top:4px;padding:4px;padding-top:2px;width:100%;height:50px;color:#333333;background:#ffffff;}
            .c-db24aa54{padding-top:3px;height:3px;}
        """.trimIndent() + "\n"
        check(css == expected) { "Unexpected styles.css:\n$css" }
        val js = jsFile.get().asFile.readText()
        check(!js.contains("style(")) { "Runtime style() call leaked into the JS output" }
    }
}

tasks.named("check") {
    dependsOn("verifyStyles")
}
