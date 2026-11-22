# compose-mp — @Composable, composeResources

| 항목 | 왜 문제인가 | 심각도 |
|---|---|---|
| Android `R.string`, `R.drawable`, `androidx.compose.ui.res.*` 사용 | iOS에서 컴파일 실패. `Res.string.x` + `stringResource`, `Res.drawable.x` + `painterResource` (`org.jetbrains.compose.resources`) | Critical |
| 하드코딩 문자열·색상 | 다국어·테마 깨짐. 리소스와 `MaterialTheme` 사용 | Medium |
| Composable 안에서 상태 생성 후 외부 공유 (hoisting 안 함) | 재사용·테스트 어려움. 상태는 위로, 이벤트는 람다로 | Medium |
| `LaunchedEffect` / `DisposableEffect` key 누락 또는 `Unit` 남용 | 값이 바뀌어도 재실행 안 됨, 혹은 과도한 재실행 | High |
| 화면 회전·프로세스 복원에 살아야 할 상태에 `remember` 사용 | Android에서 상태 유실. `rememberSaveable` | Medium |
| 파라미터 타입이 불안정(가변 List, var 프로퍼티) | 불필요한 리컴포지션. 불변 타입이나 `@Immutable`/`@Stable` | Medium |
| `Modifier` 파라미터가 없거나 첫 번째 옵셔널 위치가 아님 | 호출부에서 레이아웃 조정 불가 | Low |
| 이미지·아이콘에 `contentDescription` 누락 | 접근성 | Medium |
| 뒤로가기·시스템 바·햅틱 등 플랫폼 UI를 commonMain에서 직접 처리 | expect/actual로 분리 | High |
