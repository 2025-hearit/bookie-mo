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

/** local.properties (커밋하지 않음). 없으면 빈 값 */
val localProperties: java.util.Properties =
    java.util.Properties().apply {
        providers
            .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
            .asText
            .orNull
            ?.let { load(it.reader()) }
    }

/** 환경 변수 → local.properties 순서로 찾는다. 비어 있으면 null */
fun buildSetting(
    env: String,
    property: String,
): String? =
    providers.environmentVariable(env).orNull?.takeIf { it.isNotBlank() }
        ?: localProperties.getProperty(property)?.takeIf { it.isNotBlank() }

/**
 * 출시용(업로드 키) 서명. 키 파일과 비밀번호는 저장소에 넣지 않는다(.gitignore 의 *.jks, *.keystore).
 * 값이 모두 있을 때만 release 빌드에 서명하고, 없으면 건너뛴다(서명 안 된 release 가 나온다).
 *
 * - BOOKIE_UPLOAD_STORE_FILE / bookie.upload.storeFile: 키 저장소 경로 (절대 경로 또는 저장소 루트 기준)
 * - BOOKIE_UPLOAD_STORE_PASSWORD / bookie.upload.storePassword
 * - BOOKIE_UPLOAD_KEY_ALIAS / bookie.upload.keyAlias (기본 upload)
 * - BOOKIE_UPLOAD_KEY_PASSWORD / bookie.upload.keyPassword
 */
val uploadKeystore: File? =
    buildSetting("BOOKIE_UPLOAD_STORE_FILE", "bookie.upload.storeFile")
        ?.let { rootProject.file(it) }
        ?.takeIf { file ->
            file.isFile.also { found -> if (!found) logger.warn("업로드 키 저장소를 찾지 못해 release 서명을 건너뛰어요: $file") }
        }
val uploadStorePassword: String? = buildSetting("BOOKIE_UPLOAD_STORE_PASSWORD", "bookie.upload.storePassword")
val uploadKeyAlias: String = buildSetting("BOOKIE_UPLOAD_KEY_ALIAS", "bookie.upload.keyAlias") ?: "upload"
val uploadKeyPassword: String? = buildSetting("BOOKIE_UPLOAD_KEY_PASSWORD", "bookie.upload.keyPassword")
val canSignRelease = uploadKeystore != null && uploadStorePassword != null && uploadKeyPassword != null

/** Play 에 올릴 때마다 늘려야 한다. 기본 1 */
val bookieVersionCode: Int = buildSetting("BOOKIE_VERSION_CODE", "bookie.versionCode")?.toIntOrNull() ?: 1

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
        versionCode = bookieVersionCode
        versionName = "1.0"

        buildConfigField("String", "GOOGLE_SERVER_CLIENT_ID", "\"$googleServerClientId\"")
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        if (canSignRelease) {
            create("release") {
                storeFile = uploadKeystore
                storePassword = uploadStorePassword
                keyAlias = uploadKeyAlias
                keyPassword = uploadKeyPassword
            }
        }
    }
    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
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
