import org.jetbrains.kotlin.gradle.dsl.ExplicitApiMode
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.plugin.serialization)
    alias(libs.plugins.spotless)
    alias(libs.plugins.jib)
    alias(libs.plugins.kover)
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(platform(libs.kotlin.bom))
    implementation(platform(libs.kotlinx.coroutines.bom))
    implementation(platform(libs.kotlinx.serialization.bom))
    implementation(platform(libs.ktor.bom))
    implementation(platform(libs.slf4j.bom))
    implementation(platform(libs.arrow.bom))
    components.all<VirtualPlatformAlignmentRule> {
        val virtualPlatform = libs.bouncycastle.bom.get()
        params(virtualPlatform.group, virtualPlatform.name)
    }
    components.all<VirtualPlatformAlignmentRule> {
        val virtualPlatform = libs.hoplite.bom.get()
        params(virtualPlatform.group, virtualPlatform.name)
    }
    implementation(platform(libs.exposed.bom))
    implementation(platform(libs.reactor.bom))
    testImplementation(platform(libs.testcontainers.bom))

    implementation(libs.kotlin.stdlib)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.datetime)

    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.server.caching.headers)
    implementation(libs.ktor.server.forwarded.header)
    implementation(libs.ktor.server.cors)
    implementation(libs.ktor.server.swagger)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.content.negotiation)

    implementation(libs.slf4j.api)
    runtimeOnly(libs.logback.classic)

    implementation(libs.arrow.core)
    implementation(libs.arrow.core.serialization)
    implementation(libs.arrow.suspendapp)
    implementation(libs.arrow.suspendapp.ktor)

    implementation(libs.warden.makoto)
    implementation(libs.indispensable.josef)
    implementation(libs.supreme)

    implementation(libs.hoplite.core)

    implementation(libs.exposed.core)
    implementation(libs.exposed.r2dbc)
    implementation(libs.exposed.migration.core)
    implementation(libs.exposed.migration.r2dbc)
    implementation(libs.exposed.kotlin.datetime)
    runtimeOnly(libs.r2dbc.h2)
    runtimeOnly(libs.r2dbc.mariadb)
    runtimeOnly(libs.r2dbc.mysql)
    runtimeOnly(libs.r2dbc.oracle)
    runtimeOnly(libs.r2dbc.postgresql)
    runtimeOnly(libs.r2dbc.mssql)
    runtimeOnly(libs.r2dbc.pool)

    implementation(libs.uri.kmp)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.testcontainers.mysql)
    testRuntimeOnly(libs.jdbc.mysql)
    testImplementation(libs.ktor.client.mock)
}

abstract class VirtualPlatformAlignmentRule
@Inject
constructor(
    private val group: String,
    private val artifact: String,
) : ComponentMetadataRule {
    override fun execute(context: ComponentMetadataContext) {
        context.details.run {
            if (group == id.group) {
                belongsTo("$group:$artifact:${id.version}", true)
            }
        }
    }
}

kotlin {
    jvmToolchain {
        languageVersion = JavaLanguageVersion.of(libs.versions.java.get())
        vendor = JvmVendorSpec.ADOPTIUM
        implementation = JvmImplementation.VENDOR_SPECIFIC
    }

    explicitApi = ExplicitApiMode.Strict

    target {
        compilerOptions {
            jvmTarget = JvmTarget.fromTarget(libs.versions.java.get())
            optIn.addAll(
                "at.asitplus.attestation.DisabledAttestation",
                "com.sksamuel.hoplite.ExperimentalHoplite",
            )
            freeCompilerArgs.addAll(
                "-Xjsr305=strict",
                "-Xconsistent-data-class-copy-visibility",
                "-Xcollection-literals",
                "-Xcompanion-blocks-and-extensions",
                "-Xexplicit-context-arguments",
                "-Xfull-value-classes",
                "-Xname-based-destructuring=complete",
                "-Xreturn-value-checker=full",
                "-Xstrict-equality-for-structural-classes",
            )
        }
    }
}

spotless {
    kotlin {
        ktfmt(libs.versions.ktfmt.get()).kotlinlangStyle()
        licenseHeaderFile(rootProject.layout.projectDirectory.file("FileHeader.txt"))
    }

    kotlinGradle {
        ktfmt(libs.versions.ktfmt.get()).kotlinlangStyle()
    }
}

tasks.jar {
    manifest {
        attributes["Main-Class"] = "eu.europa.ec.eudi.walletprovider.MainKt"
    }
}

jib {
    from {
        image = "eclipse-temurin:${libs.versions.java.get()}-jre"
    }

    container {
        labels = buildMap {
            fun String.fromEnvironmentVariable(variable: String) {
                System.getenv(variable)?.let {
                    this@buildMap[this@fromEnvironmentVariable] = it
                }
            }

            "org.opencontainers.image.created".fromEnvironmentVariable("OCI_CREATED")
            "org.opencontainers.image.description".fromEnvironmentVariable("OCI_DESCRIPTION")
            "org.opencontainers.image.licenses".fromEnvironmentVariable("OCI_LICENSES")
            "org.opencontainers.image.revision".fromEnvironmentVariable("OCI_REVISION")
            "org.opencontainers.image.source".fromEnvironmentVariable("OCI_SOURCE")
            "org.opencontainers.image.title".fromEnvironmentVariable("OCI_TITLE")
            "org.opencontainers.image.url".fromEnvironmentVariable("OCI_URL")
            "org.opencontainers.image.version".fromEnvironmentVariable("OCI_VERSION")
            "org.opencontainers.image.authors".fromEnvironmentVariable("OCI_AUTHORS")
            "org.opencontainers.image.ref.name".fromEnvironmentVariable("OCI_REF_NAME")
            "org.opencontainers.image.vendor".fromEnvironmentVariable("OCI_VENDOR")
        }
    }

    extraDirectories {
        paths {
            path {
                setFrom(
                    rootProject.layout.projectDirectory.dir("openapi").asFile,
                )
                into = "/openapi"
                includes = listOf("openapi.json")
            }
        }
    }
}

tasks.test {
    useJUnitPlatform()
}
