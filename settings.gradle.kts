import org.gradle.api.initialization.resolve.RepositoriesMode

pluginManagement {
    val kotlinVersion = providers.gradleProperty("kotlin.version").get()

    repositories {
        // 国内镜像优先：阿里云代理 Maven Central / Google / Gradle Plugin Portal
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        maven("https://maven.aliyun.com/repository/public")
        maven("https://maven.aliyun.com/repository/google")
        // 兜底：官方仓库
        gradlePluginPortal()
        mavenCentral()
    }

    plugins {
        kotlin("multiplatform") version kotlinVersion
        // compiler plugin 与 Gradle 插件是 JVM 模块，与 KGP 同版本由这里统一
        kotlin("jvm") version kotlinVersion
    }
}

dependencyResolutionManagement {
    // Kotlin/JS 的 Node.js 下载任务会临时往工程里加 Ivy 仓库，所以这里不能用 FAIL_ON_PROJECT_REPOS
    repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
    repositories {
        maven("https://maven.aliyun.com/repository/public")
        maven("https://maven.aliyun.com/repository/google")
        mavenCentral()
        google()
    }
}

rootProject.name = "the-star"

include(":core:reactive")
include(":core:styles")
include(":core:styles:compile")
include(":example:clock")
include(":example:style-demo")
