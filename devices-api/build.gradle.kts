import org.jooq.meta.jaxb.ForcedType
import org.jooq.meta.jaxb.Logging
import java.util.UUID

plugins {
    alias(pluginCatalog.plugins.spring.boot)
    alias(pluginCatalog.plugins.kotlin.spring)

    alias(pluginCatalog.plugins.jooq)
    alias(pluginCatalog.plugins.flyway)
    alias(pluginCatalog.plugins.docker.run)
}

val flywayMigration: Configuration by configurations.creating

buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath("org.flywaydb:flyway-database-postgresql:10.11.1")
    }
}

tasks.bootJar {
    archiveBaseName.set("devices-api")
    mainClass.set("cz.chalupa.test.devices.api.DevicesApiApplicationKt")
}

dependencies {
    implementation(libs.kotlin.reflect)
    implementation(libs.kotlin.jdk8)

    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-jooq")

    implementation("org.jooq:jooq:3.20.6")

    implementation("io.micrometer:micrometer-registry-prometheus")

    implementation(libs.flyway)
    implementation(libs.flyway.postgres)
    runtimeOnly(libs.postgresql)

    testImplementation(testLibs.bundles.test.core)
    testImplementation(testLibs.bundles.test.spring)
    testImplementation(testLibs.bundles.test.api)

    flywayMigration(libs.postgresql)
    jooqCodegen(libs.postgresql)
}

tasks.withType<Test> {
    useJUnitPlatform()
    jvmArgs("-XX:+EnableDynamicAgentLoading")
    addTestListener(object : TestListener {
        override fun beforeSuite(suite: TestDescriptor) {}
        override fun beforeTest(suite: TestDescriptor) {}
        override fun afterTest(testDescriptor: TestDescriptor, result: TestResult) {}
        override fun afterSuite(suite: TestDescriptor, result: TestResult) {
            println("Test duration\t$suite\t${TimeUnit.MILLISECONDS.toSeconds(result.endTime - result.startTime)}s")
        }
    })
}

val jooqDb = "jooq"
val jooqSchema = "public"
val jooqDbUrl = "jdbc:postgresql://localhost:5435/$jooqDb"

flyway {
    url = jooqDbUrl
    user = jooqDb
    password = jooqDb
    defaultSchema = jooqSchema
    schemas = arrayOf(jooqSchema)
    locations = arrayOf("db/migration")
    configurations = arrayOf("flywayMigration")
}

jooq {
    configuration {
        logging = Logging.WARN
        jdbc {
            url = jooqDbUrl
            username = jooqDb
            password = jooqDb
            driver = "org.postgresql.Driver"
        }
        generator {
            name = "org.jooq.codegen.KotlinGenerator"
            database {
                name = "org.jooq.meta.postgres.PostgresDatabase"
                inputSchema = jooqSchema
                excludes = "flyway_schema_history"
                forcedTypes.addAll(
                    listOf(
                        ForcedType().apply {
                            name = "INSTANT"
                            includeExpression = ".*"
                            includeTypes = "(?i:TIMESTAMPTZ)"
                        },
                        ForcedType().apply {
                            userType = "cz.chalupa.test.devices.api.client.ClientId"
                            converter = "cz.chalupa.test.devices.api.client.ClientIdJooqConverter"
                            includeExpression = ".*\\.client[\\._]id"
                            includeTypes = "(?i:UUID)"
                        },
                        ForcedType().apply {
                            userType = "cz.chalupa.test.devices.api.client.ClientId"
                            converter = "cz.chalupa.test.devices.api.client.ClientIdJooqConverter"
                            includeExpression = ".*\\.registered_by"
                            includeTypes = "(?i:UUID)"
                        },
                        ForcedType().apply {
                            userType = "cz.chalupa.test.devices.api.device.DeviceId"
                            converter = "cz.chalupa.test.devices.api.device.DeviceIdJooqConverter"
                            includeExpression = ".*\\.(uplink_)?device[\\._]id"
                            includeTypes = "(?i:UUID)"
                        },
                    )
                )
            }
            generate {
                isTables = true
                isRecords = true
                isPojos = true
                isImmutablePojos = true
                isPojosEqualsAndHashCode = false
                isKotlinNotNullPojoAttributes = true

                isIndexes = false
                isKeys = false
                isSequences = false
                isGlobalCatalogReferences = false
                isGlobalTableReferences = false
            }
            target {
                packageName = "$group.db"
                directory = "src/main-generated/kotlin"
            }
        }
    }
}

tasks.getByName("flywayMigrate") {
    dependsOn.add(tasks.getByName("dockerRun"))
    dependsOn.add(tasks.getByName("classes"))
}

tasks.getByName("jooqCodegen") {
    outputs.upToDateWhen { false } // no cache
    dependsOn.add(tasks.getByName("flywayMigrate"))
    finalizedBy("dockerStop")
}

dockerRun {
    name = "postgres_jooq_${UUID.randomUUID().toString().subSequence(0, 7)}"
    image = "postgres:16.2"
    ports("5435:5432")
    daemonize = true
    clean = true
    env(mapOf(
        "POSTGRES_DB" to jooqDb,
        "POSTGRES_USER" to jooqDb,
        "POSTGRES_PASSWORD" to jooqDb,
    ))
}

tasks.getByName("dockerRun").doLast {
    TimeUnit.SECONDS.sleep(10) // wait for docker to start before flywayMigrate & jooqGenerate
}

configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
    enableExperimentalRules.set(false)
    debug.set(true)
    verbose.set(true)
    filter {
        exclude { entry ->
            entry.file.toString().contains("main-generated")
        }
    }
}
