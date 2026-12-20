This is a Kotlin Multiplatform project targeting Android, iOS.

* [/iosApp](./iosApp/iosApp) contains an iOS application. Even if you’re sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

* [/shared](./shared/src) is for code that will be shared across your Compose Multiplatform applications.
  It contains several subfolders:
  - [commonMain](./shared/src/commonMain/kotlin) is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./shared/src/iosMain/kotlin) folder would be the right place for such calls.
    Similarly, if you want to edit the Desktop (JVM) specific part, the [jvmMain](./shared/src/jvmMain/kotlin)
    folder is the appropriate location.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.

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

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…
---

## 출시용 빌드 (Play 내부 테스트 트랙)

Play Console 에 올리는 AAB 는 **업로드 키**로 서명해야 해요. 키 파일(`*.jks`)과 비밀번호는 저장소에 넣지 않아요(`.gitignore`).
키 파일과 비밀번호는 팀 안에서 따로 받아요.

1. 받은 키 파일을 저장소 밖(예: `~/keys/bookie-upload.jks`)에 둬요.
2. `local.properties` (커밋하지 않음)에 적어요. 환경 변수로 줘도 돼요(환경 변수가 먼저예요).

   ```properties
   bookie.upload.storeFile=/Users/me/keys/bookie-upload.jks   # 또는 BOOKIE_UPLOAD_STORE_FILE
   bookie.upload.storePassword=...                            # 또는 BOOKIE_UPLOAD_STORE_PASSWORD
   bookie.upload.keyAlias=upload                              # 또는 BOOKIE_UPLOAD_KEY_ALIAS (기본 upload)
   bookie.upload.keyPassword=...                              # 또는 BOOKIE_UPLOAD_KEY_PASSWORD
   bookie.versionCode=2                                       # 또는 BOOKIE_VERSION_CODE. 올릴 때마다 1씩 늘려요
   ```

3. `./gradlew :androidApp:bundleRelease` → `androidApp/build/outputs/bundle/release/androidApp-release.aab` 를
   Play Console → 테스트 → 내부 테스트 → 새 버전 만들기에 올려요.

값이 하나라도 없으면 release 서명을 건너뛰어요(서명 안 된 AAB 가 나오고 Play 가 거절해요). 디버그 빌드는 상관없어요.
키 저장소의 별칭을 모르면 `keytool -list -keystore <파일>` 로 확인해요.

## 책 구매 (Google Play 결제)

- 상품은 책 한 권 열기(비소모성, 예: `book_demian`)예요. 상품 id 와 가진 책은 서버(`GET /v1/store/products`)가, 가격은 Play 가 줘요.
- 구매 토큰은 서버(`POST /v1/purchases/google`)가 확인하고 acknowledge 해요. 앱은 acknowledge 하지 않아요.
- 앱을 열 때·로그인 뒤 Play 의 구매를 모두 서버에 다시 보내요(`POST /v1/purchases/restore`).
- 결제는 Play 에서 설치한 앱(내부 테스트 트랙)에서만 돼요. Android Studio 로 직접 설치한 디버그 빌드는 상품을 못 받아요.
- 자세한 계약: bookie-backend `docs/api-plan.md` 의 결제, ADR 0009.
