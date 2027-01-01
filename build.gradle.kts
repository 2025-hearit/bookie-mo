plugins {
    // 루트에서 플러그인 버전을 공유하고, 각 플러그인은 필요한 모듈에서 적용한다.
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
}

val ktlint = configurations.dependencyScope("ktlint")
val ktlintClasspath =
    configurations.resolvable("ktlintClasspath") {
        extendsFrom(ktlint.get())
        attributes {
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
            // CLI와 실행 의존성이 함께 들어 있는 ktlint JAR를 선택한다.
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.SHADOWED))
        }
    }

dependencies {
    add(ktlint.name, libs.ktlint.cli)
}

// -PktlintFiles에 쉼표로 구분한 경로를 넘기면 해당 파일만 검사하거나 정렬한다.
val ktlintFiles =
    providers
        .gradleProperty("ktlintFiles")
        .map { it.split(',') }
        .orElse(listOf("**/*.kt", "**/*.kts", "!**/build/**"))

tasks.register<JavaExec>("ktlintCheck") {
    group = "verification"
    description = "Checks Kotlin source files and Gradle scripts with ktlint."
    classpath(ktlintClasspath)
    mainClass = "com.pinterest.ktlint.Main"
    args(ktlintFiles.get())
}

tasks.register<JavaExec>("ktlintFormat") {
    group = "formatting"
    description = "Formats Kotlin source files and Gradle scripts with ktlint."
    classpath(ktlintClasspath)
    mainClass = "com.pinterest.ktlint.Main"
    args("--format")
    args(ktlintFiles.get())
}
