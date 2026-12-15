import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

/**
 * Google 로그인에 쓰는 **웹** OAuth 클라이언트 id (백엔드가 ID 토큰의 `aud`로 확인하는 값).
 * 공개 값이지만 소스에 넣지 않고 빌드 설정으로 받는다. 우선순위: 환경 변수 → local.properties → gradle.properties
 */
val googleServerClientId: String =
    providers
        .environmentVariable("BOOKIE_GOOGLE_SERVER_CLIENT_ID")
        .orElse(
            providers
                .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
                .asText
                .map { text ->
                    java.util
                        .Properties()
                        .apply { load(text.reader()) }
                        .getProperty("bookie.googleServerClientId")
                        .orEmpty()
                }.filter { it.isNotBlank() },
        ).orElse(providers.gradleProperty("bookie.googleServerClientId"))
        .getOrElse("")

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}
dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

android {
    namespace = "com.bookie.app"
    compileSdk =
        libs.versions.android.compileSdk
            .get()
            .toInt()

    defaultConfig {
        applicationId = "com.bookie.app"
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.android.targetSdk
                .get()
                .toInt()
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "GOOGLE_SERVER_CLIENT_ID", "\"$googleServerClientId\"")
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}
