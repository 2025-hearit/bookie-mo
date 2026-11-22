# testing — commonTest, androidHostTest, androidDeviceTest

| 항목 | 왜 문제인가 | 심각도 |
|---|---|---|
| commonMain 로직 변경에 commonTest가 없음 | 회귀 위험. 테스트 추가 요청 | Medium |
| 코루틴 테스트에 `runTest`(kotlinx-coroutines-test) 미사용 | 비결정적·느린 테스트 | Medium |
| commonTest에서 플랫폼 API 사용 | 모든 타깃에서 실행돼야 함 | High |
| 실제 네트워크·디스크 접근 | 불안정한 테스트. fake 주입 | Medium |
| 공통 로직 테스트가 androidHostTest에만 있음 | iOS에서 검증 안 됨. commonTest로 이동 | Low |
