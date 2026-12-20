# REVIEW.md

이 레포에서 리뷰할 때 꼭 보는 것. `kmp-review` Skill은 이 파일을 체크리스트보다 먼저 읽고, 충돌하면 이 파일을 따른다.

리뷰에서 같은 지적이 반복되면, 코멘트로 계속 남기지 말고 여기에 규칙으로 추가한다 (PR로).

## 이 레포의 전제
- 타깃: Android, iOS(iosArm64, iosSimulatorArm64). 웹/데스크톱 타깃 없음
- DI는 Koin. 모듈은 `shared/src/commonMain/.../di/` 에 두고, 앱 시작 때 `initKoin()` 으로 한 번 띄운다
- iOS에 suspend/Flow를 노출하는 브리지(SKIE, KMP-NativeCoroutines)는 아직 정하지 않음

## 중점 리뷰 영역
- `shared/src/commonMain` 에 플랫폼 API가 들어오지 않는지
- `expect` 변경 시 `androidMain`, `iosMain` 의 `actual`이 모두 맞는지
- Compose 리소스는 `Res.*` 만 사용하는지

## 리뷰하지 않는 것
- 포맷·스타일 (ktlint 담당)
- `iosApp/` 의 일반 SwiftUI 코드 (공유 코드 호출 경계만 본다)

## 팀 규칙 (반복 지적에서 옮겨 온 것)
<!-- 예: - ViewModel은 commonMain의 androidx.lifecycle ViewModel을 상속한다 -->
- 사용자에게 보이는 문자열은 `composeResources/values/strings*.xml` 의 `Res.string.*` 로 둔다. ViewModel은 문구 대신 에러·안내의 종류만 상태나 Effect에 담는다
- ViewModel은 `presentationModule` 에 `viewModel {}` 로 등록하고 화면에서 `koinViewModel()` 로 받는다. 구현체는 domain 인터페이스로 바인딩한다
