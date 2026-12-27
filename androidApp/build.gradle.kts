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
        versionCode =
            providers
                .gradleProperty("bookie.versionCode")
                .orNull
                ?.toInt() ?: 1
        versionName = "1.0"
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
        compose = true
    }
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
