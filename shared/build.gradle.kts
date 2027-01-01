import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

val xcodeConfiguration = providers.environmentVariable("CONFIGURATION").orNull
val iosMockNetwork =
    if (xcodeConfiguration == null) {
        providers.gradleProperty("bookie.iosMockNetwork").orNull == "true"
    } else {
        val swiftConditions =
            providers.environmentVariable("SWIFT_ACTIVE_COMPILATION_CONDITIONS").orNull.orEmpty()
        xcodeConfiguration == "Debug" && "BOOKIE_MOCK_NETWORK" in swiftConditions.split(Regex("\\s+"))
    }
val iosFrameworkBuildTypes =
    if (iosMockNetwork) listOf(NativeBuildType.DEBUG) else NativeBuildType.entries

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework(buildTypes = iosFrameworkBuildTypes) {
            baseName = "Shared"
            isStatic = true
        }
    }
    android {
        namespace = "read.book.bookie.shared"
        compileSdk =
            libs.versions.android.compileSdk
                .get()
                .toInt()
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        androidMain.dependencies {
            // 시스템 바 제어와 Android HTTP 엔진
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.androidx.credentials.core)
            implementation(libs.androidx.credentials.playServices)
            implementation(libs.google.id)
        }
        commonMain.dependencies {
            implementation(project(":designsystem"))

            // 공용 화면, 리소스, 프리뷰
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.navigation3.ui)

            // 화면 상태와 의존성 주입
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.kotlinx.collections.immutable)
            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)

            // HTTP 클라이언트와 JSON 직렬화
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.kotlinx.serialization.json)

            // 로컬 설정과 파일 캐시
            implementation(libs.multiplatformSettings.noArg)
            implementation(libs.okio)
        }
        iosMain {
            if (iosMockNetwork) {
                kotlin.srcDir("src/iosMock/kotlin")
            }
            dependencies {
                // iOS HTTP 엔진
                implementation(libs.ktor.client.darwin)
                if (iosMockNetwork) {
                    implementation(project(":mockNetwork"))
                }
            }
        }
        commonTest.dependencies {
            // 공용 단위 테스트와 네트워크·저장소 테스트 대역
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.okio.fakefilesystem)
            implementation(libs.multiplatformSettings.test)
            implementation(project(":mockNetwork"))
        }
        getByName("androidDeviceTest").dependencies {
            // commonTest를 기기에서 실행하는 계측 러너
            implementation(libs.androidx.testRunner)
        }
    }
}

dependencies {
    // Android Studio에서 shared 모듈의 Compose 프리뷰 렌더링
    androidRuntimeClasspath(libs.compose.uiTooling)
}
