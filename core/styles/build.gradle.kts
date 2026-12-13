plugins {
    kotlin("multiplatform")
}

kotlin {
    js(IR) {
        browser()
    }

    sourceSets {
        jsMain.dependencies {
            // 属性类型接 core/reactive 的 Value 接口，P3 的动态值直接复用
            api(project(":core:reactive"))
        }

        jsTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
