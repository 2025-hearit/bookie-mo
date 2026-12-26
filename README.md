This is a Kotlin Multiplatform project targeting Android, iOS.

* [/iosApp](./iosApp/iosApp) contains an iOS application. Even if you’re sharing your UI with
  Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for
  your project.

* [/shared](./shared/src) is for code that will be shared across your Compose Multiplatform
  applications.
  It contains several subfolders:
    - [commonMain](./shared/src/commonMain/kotlin) is for code that’s common for all targets.
    - Other folders are for Kotlin code that will be compiled for only the platform indicated in the
      folder name.
      For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
      the [iosMain](./shared/src/iosMain/kotlin) folder would be the right place for such calls.
      Similarly, if you want to edit the Desktop (JVM) specific part,
      the [jvmMain](./shared/src/jvmMain/kotlin)
      folder is the appropriate location.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these
commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.

### Mock 네트워크

- Android Mock: Android Studio의 **Build Variants**에서 `mock`을 선택하거나
  `./gradlew :androidApp:assembleMock`을 실행합니다.
- iOS Debug: Xcode의 프로젝트 **Build Settings → Active Compilation Conditions**에서 Debug 값에
  `BOOKIE_MOCK_NETWORK`를 추가합니다.

Mock 네트워크에서 **대화** 탭을 열면 `GET /v1/conversations`의 예시 대화 두 건을 볼 수 있습니다.
Android Mock에서는 Logcat의 `BookieMockHttp` 태그로 요청 경로와 응답 상태·본문을 확인할 수 있습니다.
`:mockNetwork`에 등록하지 않은 요청은 `404 Not Found`를 반환합니다. Android는 `mock` variant에서,
iOS는 Mock 조건을 켠 Debug 프레임워크에서 이 모듈을 사용합니다.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- Android tests: `./gradlew :shared:testAndroidHostTest`
- iOS tests: `./gradlew :shared:iosSimulatorArm64Test`

### 코드 리뷰 (Claude)

- develop/main 대상 PR을 열거나 푸시하면 자동으로 리뷰가 달립니다 (Kotlin·Gradle·Swift 등 변경 시)
- 다시 받기: PR에 `@claude review` 코멘트
- 건너뛰기: PR 제목이나 본문에 `/skip-review`, 또는 `skip-review` 라벨 (본문에 설명으로 적어도 건너뜁니다)
- 로컬: Claude Code에서 `/kmp-review`
- 자세한 내용: [kmp-review README](./.claude/skills/kmp-review/README.md)

---

Learn more
about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…