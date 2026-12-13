plugins {
    kotlin("jvm")
}

// 版本只能有一处来源：根 gradle.properties 的 kotlin.version。
// compiler plugin 与 KGP 必须同版本，否则编译期会因 IR 接口不匹配失败。
val kotlinVersion: String = providers.gradleProperty("kotlin.version").get()

dependencies {
    // 编译器插件在编译期由 kotlinc 加载，编译器自身已带这些类，因此是 compileOnly。
    compileOnly("org.jetbrains.kotlin:kotlin-compiler-embeddable:$kotlinVersion")
}
