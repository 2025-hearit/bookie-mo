# common-main — shared/src/commonMain

이 레포 타깃: Android, iOS. commonMain 코드는 두 타깃 모두에서 컴파일돼야 한다.

| 항목 | 왜 문제인가 | 심각도 |
|---|---|---|
| `android.*`, 멀티플랫폼이 아닌 `androidx.*`, `java.*`, `javax.*`, `platform.*`(UIKit/Foundation) import | iOS(또는 Android) 컴파일 실패 | Critical |
| 위 의존성을 commonMain.dependencies에 추가 | 같은 이유 | Critical |
| `expect` 추가·변경 후 `androidMain` 또는 `iosMain`의 `actual` 누락·시그니처 불일치 | 컴파일 실패 | Critical |
| `expect class`로 큰 표면을 만듦 | `interface` + `expect fun` 팩토리가 테스트·교체가 쉽다 | Low |
| `System.currentTimeMillis`, `Random`, 파일 경로, 로케일을 직접 사용 | 플랫폼 의존 + 테스트 비결정성. `kotlinx-datetime` Clock 주입 등 | Medium |
| 가변 전역 상태 (`object` 안의 `var`) | Kotlin/Native에서 스레드 안전성 문제 | High |
| `Dispatchers.Main`을 commonMain에서 직접 사용 | iOS에서는 메인 디스패처 동작이 다를 수 있음. 주입 권장 | Medium |

허용되는 멀티플랫폼 라이브러리 예: kotlinx-coroutines, kotlinx-serialization, kotlinx-datetime, Ktor, SQLDelight, multiplatform-settings, `org.jetbrains.androidx.lifecycle.*`, `org.jetbrains.compose.*`. 이 목록에 없는 라이브러리를 추가하면 멀티플랫폼 지원 여부를 확인한다.
