import org.jetbrains.compose.desktop.application.dsl.AotMode
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
    alias(libs.plugins.versions)
}

kotlin {
    jvmToolchain(25)
    jvm()
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.material.adaptive)
            implementation(libs.material.adaptive.layout)
            implementation(libs.material.adaptive.navigation)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.navigation)
            implementation(libs.androidx.paging.compose)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlin.serialization)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.cio)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.exposed.core)
            implementation(libs.exposed.jdbc)
            implementation(libs.exposed.json)
            implementation(libs.exposed.kotlin.datetime)
            implementation(libs.exposed.migration.core)
            implementation(libs.exposed.migration.jdbc)
            implementation(libs.sqlite)
            implementation(libs.charts)
//            implementation(libs.compose.colorpicker)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutinesSwing)
            implementation(libs.kotlin.logging)
            implementation(libs.logback)
        }
    }
}


compose.desktop {
    application {
        mainClass = "es.cristcd.taskcompanion.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Dmg)
            //suggestRuntimeModules task
            modules("java.instrument", "java.management", "java.sql", "java.naming", "jdk.unsupported")
            packageName = "es.cristcd.taskcompanion"
            packageVersion = "0.6.2"

            windows {
                shortcut = true
                menuGroup = "TaskCompanion"
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "7f4ce14d-1896-4550-87ed-29b333793066"
            }
            macOS {
                packageVersion = "1.6.2"
            }
        }

        buildTypes.release {
            aot {
                mode = AotMode.AotPrebuild
                logging = true
            }

            proguard {
                configurationFiles.from(project.file("compose-desktop.pro"))
                optimize.set(false)
            }
        }
    }
}

tasks.register("printVersionName") {
    description = "Print version for use in github ci"
    println(compose.desktop.application.nativeDistributions.packageVersion)
}
