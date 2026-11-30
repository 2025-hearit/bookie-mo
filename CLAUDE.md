# bookie-mo

Kotlin Multiplatform + Compose Multiplatform 앱. 타깃은 Android, iOS(iosArm64, iosSimulatorArm64).

## 모듈
- `shared/` — 공유 코드와 공유 UI (Compose Multiplatform)
  - `commonMain` 공통 코드, `androidMain` / `iosMain` 플랫폼 구현
  - `commonTest`, `androidHostTest`, `androidDeviceTest` 테스트
  - 리소스는 `commonMain/composeResources` (`Res.*`로 접근)
- `androidApp/` — Android 진입점 (MainActivity)
- `iosApp/` — iOS 진입점 (SwiftUI, `Shared` 프레임워크를 static으로 링크)

## 규칙
- 버전은 `gradle/libs.versions.toml`에서만 관리한다
- 공통 로직은 `commonMain`에 두고, 플랫폼 API는 `androidMain` / `iosMain`에만 둔다
- 코드 스타일은 `.editorconfig`(ktlint)를 따른다

## 빌드·테스트
- Android: `./gradlew :androidApp:assembleDebug`
- 테스트: `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test`

## 리뷰
- 리뷰 기준: `REVIEW.md` (이 레포만의 규칙), `.claude/skills/kmp-review/` (KMP 일반 기준)
- 로컬에서 리뷰: Claude Code에서 `/kmp-review`
- 리뷰가 필요 없는 PR: 제목이나 본문에 `/skip-review`, 또는 `skip-review` 라벨
- CI 리뷰는 GitHub 서버에서 Claude 구독 토큰(`CLAUDE_CODE_OAUTH_TOKEN` secret)으로 실행된다
