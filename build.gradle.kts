plugins {
    alias(libs.plugins.spotless) apply false
    alias(libs.plugins.pitest) apply false
    alias(libs.plugins.spring.boot) apply false
}

allprojects {
    group = "com.transurban.demo"
    version = "0.1.0-SNAPSHOT"
}
