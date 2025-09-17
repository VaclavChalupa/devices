plugins {
    id("idea")

    alias(pluginCatalog.plugins.kotlin.jvm)
    alias(pluginCatalog.plugins.ktlint)

    alias(pluginCatalog.plugins.spring.dependency.management)
    alias(pluginCatalog.plugins.spring.boot) apply false
}

allprojects {
    group = "cz.chalupa.test.devices"

    repositories {
        mavenCentral()
    }
}

subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "io.spring.dependency-management")

    java {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlin {
        compilerOptions {
            apiVersion = org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_1_9
            freeCompilerArgs.add("-Xjsr305=strict")
            freeCompilerArgs.add("-Xemit-jvm-type-annotations")
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
            javaParameters = true
        }
    }

    dependencyLocking {
        unlockAllConfigurations()

        configurations {
            compileClasspath { resolutionStrategy.activateDependencyLocking() }
            runtimeClasspath { resolutionStrategy.activateDependencyLocking() }
        }
    }

    configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        enableExperimentalRules.set(true)
        filter {
            exclude("**/build.gradle.kts")
        }
    }
}
