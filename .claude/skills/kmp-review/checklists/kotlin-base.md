# kotlin-base — 모든 .kt

| 항목 | 왜 문제인가 | 심각도 |
|---|---|---|
| 불필요한 `!!` | null이면 크래시. `?.`, `?:`, `requireNotNull(msg)`로 대체 | High |
| `GlobalScope`, 취소되지 않는 `CoroutineScope(...)` | 화면·객체 수명과 무관하게 계속 돈다 (누수). `viewModelScope` 등 구조화된 스코프 사용 | High |
| 디스패처 하드코딩 (`Dispatchers.Default` 직접) | 테스트에서 교체 불가. 생성자로 주입 | Medium |
| `runBlocking` (테스트 외) | 메인 스레드 블록, iOS에서 데드락 위험 | High |
| 예외 삼키기 (`catch (e: Exception) {}`) | 실패가 조용히 사라짐. 실패는 `Result`나 sealed 타입으로 표현 | High |
| `CancellationException`까지 잡는 `catch (e: Throwable)` | 코루틴 취소가 깨진다. 다시 던지거나 제외 | High |
| 하드코딩된 secret·API 키 | 유출. 빌드 타임 주입(BuildKonfig 등) | Critical |
| `var` / `MutableList` 공개 노출 | 외부에서 상태 변경. `val` + 읽기 전용 타입 노출 | Medium |
