import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsRootPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootEnvSpec

plugins {
    // 只把 KGP 放到构建脚本 classpath，真正应用到各子模块
    kotlin("multiplatform") apply false
    // 编译器插件与 Gradle 插件模块是 JVM 工程
    kotlin("jvm") apply false
}

allprojects {
    group = providers.gradleProperty("group").get()
    version = providers.gradleProperty("version").get()
}

// Kotlin/JS 工具链：Node 走 npmmirror 二进制镜像，避免直连 nodejs.org 超时
plugins.withType<NodeJsRootPlugin> {
    the<NodeJsEnvSpec>().apply {
        version.set(providers.gradleProperty("node.version").get())
        downloadBaseUrl.set("https://registry.npmmirror.com/-/binary/node")
    }
}

plugins.withType<YarnPlugin> {
    the<YarnRootEnvSpec>().apply {
        version.set(providers.gradleProperty("yarn.version").get())
        downloadBaseUrl.set("https://mirrors.huaweicloud.com/yarn")
    }
}
