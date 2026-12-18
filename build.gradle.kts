import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeTest
import javax.xml.parsers.DocumentBuilderFactory

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.version.catalog.update)
}

detekt {
    source.setFrom("src")
}

ktlint {
    version = libs.versions.ktlintCli.get()
}

kotlin {
    listOf(macosArm64(), macosX64(), linuxX64(), linuxArm64()).forEach { target ->
        target.binaries.executable {
            entryPoint = "dev.yuyuyuyuyu.claudeghadmissionhook.main"
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kmp.process)
            implementation(libs.ktoml.core)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

tasks.withType<KotlinNativeTest>().configureEach {
    reports.junitXml.required = true
    reports.junitXml.outputLocation = layout.buildDirectory.dir("test-results/$name")
    testLogging {
        events(TestLogEvent.FAILED)
        exceptionFormat = TestExceptionFormat.FULL
    }
}

tasks.register("checkTestsRanAndPassed") {
    dependsOn("allTests")
    val resultDirectories =
        tasks.withType<KotlinNativeTest>().map {
            it.reports.junitXml.outputLocation
                .get()
                .asFile
        }
    doLast {
        val suites =
            resultDirectories
                .flatMap { it.listFiles { file -> file.extension == "xml" }.orEmpty().toList() }
                .map {
                    DocumentBuilderFactory
                        .newInstance()
                        .newDocumentBuilder()
                        .parse(it)
                        .documentElement
                }

        fun total(attribute: String) = suites.sumOf { it.getAttribute(attribute).toInt() }

        val ran = total("tests") - total("skipped")
        val failed = total("failures") + total("errors")
        logger.lifecycle("$ran tests ran and $failed of them failed.")
        if (ran < 1 || failed > 0) {
            throw GradleException("At least one test must run and every test must pass.")
        }
    }
}
