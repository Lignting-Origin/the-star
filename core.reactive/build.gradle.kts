plugins {
    kotlin("multiplatform")
}

kotlin {
    js(IR) {
        browser()
    }
}
