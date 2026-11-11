plugins {
    java
    jacoco
    alias(libs.plugins.spotless)
    alias(libs.plugins.pitest)
    alias(libs.plugins.spring.boot)
}

val javaVersion = providers.gradleProperty("javaVersion").getOrElse("25")
val coverageThreshold = providers.gradleProperty("coverageThreshold").getOrElse("1.00")
val mockitoAgent: Configuration = configurations.create("mockitoAgent")

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(javaVersion.toInt())
    }
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

dependencies {
    implementation(libs.spring.boot.starter.web)

    mockitoAgent(libs.mockito)
    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito)
    testImplementation(libs.mockito.junit.jupiter)
    testImplementation(libs.assertj.core)
    testRuntimeOnly(libs.junit.platform.launcher)
}

spotless {
    java {
        target("src/**/*.java")
        importOrder("java", "javax", "org", "com")
        forbidWildcardImports()
        googleJavaFormat()
        formatAnnotations()
        removeUnusedImports()
        trimTrailingWhitespace()
        lineEndings = com.diffplug.spotless.LineEnding.UNIX
    }
}

val jacocoExclusionPatterns = listOf(
    "**/PaymentDemoApplication*",
    "**/model/*"
)

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
    classDirectories.setFrom(
        provider {
            sourceSets.main.get().output.classesDirs.files.map { dir ->
                fileTree(dir) {
                    exclude(jacocoExclusionPatterns)
                }
            }
        }
    )
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.jacocoTestReport)
    violationRules {
        rule {
            element = "CLASS"
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = BigDecimal.valueOf(coverageThreshold.toDouble())
            }
        }
    }
    classDirectories.setFrom(
        provider {
            sourceSets.main.get().output.classesDirs.files.map { dir ->
                fileTree(dir) {
                    exclude(jacocoExclusionPatterns)
                }
            }
        }
    )
}

tasks.test {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
    val agent = mockitoAgent.find { it.name.contains("mockito-core") }
    if (agent != null) {
        jvmArgs("-javaagent:${agent.absolutePath}")
    }
}

tasks.named("check") {
    dependsOn(tasks.jacocoTestCoverageVerification)
}

pitest {
    pitestVersion.set(libs.versions.pitest.asProvider().get())
    junit5PluginVersion.set(libs.versions.pitest.junit5.plugin.get())
    addJUnitPlatformLauncher.set(false)

    val targetClassesProp = providers.gradleProperty("pitestTargetClasses")
        .map { it.split(",").map(String::trim).filter(String::isNotEmpty).toSet() }
        .orElse(setOf("com.transurban.*"))
    val targetTestsProp = providers.gradleProperty("pitestTargetTests")
        .map { it.split(",").map(String::trim).filter(String::isNotEmpty).toSet() }
        .orElse(setOf("com.transurban.*"))

    targetClasses.set(targetClassesProp)
    targetTests.set(targetTestsProp)

    excludedClasses.set(
        listOf(
            "*.PaymentDemoApplication*",
            "*.domain.model.*"
        )
    )

    jvmArgs.set(
        provider {
            val agent = mockitoAgent.find { it.name.contains("mockito-core") }
            if (agent != null) listOf("-javaagent:${agent.absolutePath}") else emptyList()
        }
    )

    threads.set(Runtime.getRuntime().availableProcessors().coerceAtMost(4))
    outputFormats.set(setOf("XML", "HTML"))
    timestampedReports.set(false)
    failWhenNoMutations.set(false)
}
