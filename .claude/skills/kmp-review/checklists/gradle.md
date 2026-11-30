# gradle — *.gradle.kts, libs.versions.toml, gradle.properties

| 항목 | 왜 문제인가 | 심각도 |
|---|---|---|
| 버전을 build.gradle.kts에 하드코딩 | `libs.versions.toml`에서만 관리 | Medium |
| 플랫폼 전용 라이브러리를 `commonMain.dependencies`에 추가 | iOS 컴파일 실패 | Critical |
| Kotlin, Compose Multiplatform, AGP 버전 조합 변경 | 호환되지 않는 조합이면 빌드 실패. 변경 시 호환표 확인을 요청 | High |
| iOS framework `baseName`("Shared")·`isStatic` 변경 | iosApp의 import·링크 설정과 맞춰야 함 | High |
| iOS 타깃 추가·삭제 (iosX64 등) | Xcode 빌드 설정, CI와 함께 바뀌어야 함 | Medium |
| deprecated DSL 사용 | 다음 AGP·Kotlin 업데이트에서 깨짐 | Low |
