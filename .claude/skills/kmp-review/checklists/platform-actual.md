# platform-actual — androidMain, iosMain

| 항목 | 왜 문제인가 | 심각도 |
|---|---|---|
| `actual`의 시그니처·가시성이 `expect`와 다름 | 컴파일 실패 또는 의도치 않은 공개 | Critical |
| 구현 클래스가 `public` | 공유 API 표면이 커짐. `internal`로 캡슐화 | Low |
| Android: `Activity`, `Context`를 오래 사는 객체(object, 싱글톤)에 보관 | 메모리 누수. `applicationContext`나 주입 사용 | High |
| Android: ViewModel·lifecycle 전용 API가 commonMain으로 새어 나감 | iOS 컴파일 실패 | Critical |
| iOS: UIKit 호출을 백그라운드 스레드에서 함 | 크래시·UI 깨짐. 메인 스레드 보장 | High |
| iOS: `platform.*` 타입이 공유 API 시그니처에 노출됨 | commonMain에서 쓸 수 없음 | High |
