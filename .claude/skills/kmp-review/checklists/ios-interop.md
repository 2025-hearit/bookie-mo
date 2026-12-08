# ios-interop — iosApp/**/*.swift (공유 코드 호출 경계만)

일반 SwiftUI 스타일은 보지 않는다. Swift에서 `Shared` 프레임워크를 호출하는 부분만 본다.

| 항목 | 왜 문제인가 | 심각도 |
|---|---|---|
| 공유 `suspend` 함수를 completion handler로 호출하며 취소를 처리하지 않음 | 화면을 떠나도 작업이 계속됨 | High |
| 공유 `Flow`를 Swift에서 수집하는 코드에 해제 처리가 없음 | 누수. 브리지(SKIE / KMP-NativeCoroutines) 도입 여부를 REVIEW.md에서 확인 | High |
| Kotlin 쪽 `@Throws` 없는 함수가 Swift에서 예외를 던질 수 있음 | Swift에서 잡지 못하고 크래시 | High |
| `as!` 강제 캐스팅 | 크래시 | High |
| 공유 코드 콜백에서 UI 갱신을 메인 스레드 보장 없이 함 | UI 깨짐 | High |
