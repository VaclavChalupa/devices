rootProject.name = "devices"

include(
    "devices-api",
)

dependencyResolutionManagement {
    versionCatalogs {
        val kotlinVersion = "1.9.25"

        register("pluginCatalog") {
            plugin("kotlin-jvm", "org.jetbrains.kotlin.jvm").version(kotlinVersion)
            plugin("kotlin-spring", "org.jetbrains.kotlin.plugin.spring").version(kotlinVersion)

            val springBootVersion = "3.5.4"
            plugin("spring-dependency-management", "io.spring.dependency-management").version("1.1.7")
            plugin("spring-boot", "org.springframework.boot").version(springBootVersion)

            plugin("ktlint", "org.jlleitschuh.gradle.ktlint").version("12.1.1")
            plugin("jooq", "org.jooq.jooq-codegen-gradle").version("3.20.6")
            plugin("flyway", "org.flywaydb.flyway").version("10.17.3")
            plugin("docker-run", "com.palantir.docker-run").version("0.36.0")
        }

        register("libs") {
            library("kotlin-reflect", "org.jetbrains.kotlin", "kotlin-reflect").version(kotlinVersion)
            library("kotlin-jdk8", "org.jetbrains.kotlin", "kotlin-stdlib-jdk8").version(kotlinVersion)

            library("postgresql", "org.postgresql", "postgresql").version("42.7.4")
            library("flyway", "org.flywaydb", "flyway-core").withoutVersion()
            library("flyway-postgres", "org.flywaydb", "flyway-database-postgresql").withoutVersion()
        }

        register("testLibs") {
            val kotestVersion = "5.9.1"
            library("kotest-junit", "io.kotest", "kotest-runner-junit5").version(kotestVersion)
            library("kotest-json", "io.kotest", "kotest-assertions-json").version(kotestVersion)
            library("kotest-junitxml", "io.kotest", "kotest-extensions-junitxml").version(kotestVersion)
            library("kotest-htmlreporter", "io.kotest", "kotest-extensions-htmlreporter").version(kotestVersion)
            library("kotest-extension-spring", "io.kotest.extensions", "kotest-extensions-spring").version("1.3.0")

            library("mockk", "io.mockk", "mockk").version("1.13.12")
            library("faker", "io.github.serpro69", "kotlin-faker").version("1.16.0")
            library("rest-assured-kotlin", "io.rest-assured", "kotlin-extensions").version("5.5.0")

            library("spring-boot-test", "org.springframework.boot", "spring-boot-starter-test").withoutVersion()
            library("spring-security-test", "org.springframework.security", "spring-security-test").withoutVersion()
            library("spring-mockk", "com.ninja-squad", "springmockk").version("4.0.2")

            val testContainersVersion = "1.21.3"
            library("testcontainers", "org.testcontainers", "testcontainers").version(testContainersVersion)
            library("testcontainers-junit", "org.testcontainers", "junit-jupiter").version(testContainersVersion)
            library("testcontainers-postgresql", "org.testcontainers", "postgresql").version(testContainersVersion)

            bundle(
                "test-core",
                listOf(
                    "kotest-junit",
                    "kotest-junitxml",
                    "kotest-htmlreporter",
                    "kotest-extension-spring",
                    "mockk",
                    "faker",
                ),
            )

            bundle(
                "test-spring",
                listOf(
                    "spring-boot-test",
                    "spring-security-test",
                    "spring-mockk",
                    "testcontainers",
                    "testcontainers-junit",
                    "testcontainers-postgresql",
                ),
            )

            bundle(
                "test-api",
                listOf(
                    "kotest-json",
                    "rest-assured-kotlin",
                ),
            )
        }
    }
}
