rootProject.name = "pitest-mutation-demo"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

include(":payment")
project(":payment").projectDir = file("packages/app/payment/app")
