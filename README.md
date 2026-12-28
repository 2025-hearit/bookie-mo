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

### Android Google 로그인

로컬과 CI에서 백엔드가 Google ID 토큰 검증에 사용하는 **Web OAuth Client ID**를 사용합니다.
같은 Google Cloud 프로젝트의 Android OAuth 클라이언트에 `read.book.bookie`와 빌드 서명 인증서의 SHA-1을 등록합니다.
`./gradlew :androidApp:signingReport`로 로컬 빌드의 SHA-1을 확인할 수 있습니다. Play 배포 시에는 Play 앱 서명 인증서의 SHA-1을
등록합니다.

#### 로컬 개발

Android Studio에서 `gradle.properties`의 **Global Properties** (`~/.gradle/gradle.properties`)를 열고 아래
줄을 추가합니다.

```properties
bookie.googleWebClientId=<Web Client ID>
```

`debug` 빌드에서 스플래시의 로그인 진입점으로 Google 계정을 선택하고, 홈에서 로그아웃할 수 있습니다. Google ID 토큰은 Credential Manager가
로그인할 때 발급받습니다.
`mock` 빌드에서는 OAuth 설정 없이 같은 화면을 확인할 수 있습니다.

#### CI Release 빌드

`bookie-mo` 저장소의 **Settings → Secrets and variables → Actions → Variables**에서 Repository variable
`BOOKIE_GOOGLE_WEB_CLIENT_ID`를 만들고
같은 Web Client ID를 넣습니다. Release 빌드 스텝에서 이 값을 `-Pbookie.googleWebClientId`로 Gradle에 전달합니다.

```yaml
- name: Build Android release
  env:
    BOOKIE_GOOGLE_WEB_CLIENT_ID: ${{ vars.BOOKIE_GOOGLE_WEB_CLIENT_ID }}
  run: |
    ./gradlew :androidApp:bundleRelease \
      -Pbookie.googleWebClientId="$BOOKIE_GOOGLE_WEB_CLIENT_ID"
```

Client ID가 비어 있으면 Release 빌드의 설정 검증이 실패합니다.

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