import org.gradle.api.DefaultTask
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

val keystoreProperties =
    rootProject.file("keystore.properties").takeIf { it.isFile }?.let { file ->
        Properties().apply {
            file.inputStream().use { load(it) }
        }
    }

val googleWebClientIdProperty = providers.gradleProperty("bookie.googleWebClientId").orElse("")
val googleWebClientId = googleWebClientIdProperty.get()
require(googleWebClientId.isEmpty() || googleWebClientId.matches(Regex("[A-Za-z0-9_-]+\\.apps\\.googleusercontent\\.com"))) {
    "bookie.googleWebClientId must be a Google OAuth Web Client ID."
}

android {
    namespace = "read.book.bookie"
    compileSdk =
        libs.versions.android.compileSdk
            .get()
            .toInt()

    defaultConfig {
        applicationId = "read.book.bookie"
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
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
        manifestPlaceholders["bookieApplication"] = ".BookieApplication"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    signingConfigs {
        if (keystoreProperties != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        create("mock") {
            initWith(getByName("debug"))
            manifestPlaceholders["bookieApplication"] = ".BookieMockApplication"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

abstract class ValidateReleaseGoogleWebClientId : DefaultTask() {
    @get:Input
    abstract val clientId: Property<String>

    @TaskAction
    fun validate() {
        check(
            clientId.get().isNotBlank(),
        ) { "Set bookie.googleWebClientId before building the Android release." }
    }
}

val validateReleaseGoogleWebClientId =
    tasks.register<ValidateReleaseGoogleWebClientId>("validateReleaseGoogleWebClientId") {
        description = "Android Release 빌드에 필요한 Google Web Client ID가 설정되어 있는지 확인합니다."
        clientId.set(googleWebClientIdProperty)
    }

// Debug와 Mock에서는 OAuth 설정 없이도 빌드할 수 있도록 Release에만 검증을 연결한다.
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(validateReleaseGoogleWebClientId)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    // 공용 화면과 Android Activity 진입점
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    add("mockImplementation", project(":mockNetwork"))

    // 디버그 앱에서 Compose 프리뷰 실행
    debugImplementation(libs.compose.uiTooling)
}
