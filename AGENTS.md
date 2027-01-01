# 기능 구현 규칙

- Compose 화면과 ViewModel에서 노출하는 UI 상태의 목록은 `ImmutableList`로 모델링합니다. API 응답을 도메인이나 UI 상태로 매핑할 때 불변 컬렉션으로 변환합니다.
- Compose가 사용하는 값 객체의 공개 프로퍼티가 모두 불변이면 `@Immutable`을 적용합니다. 상태 인터페이스는 모든 구현이 Compose 안정성 계약을 지킬 때 `@Stable`을 적용합니다.
- API 연동 기능을 추가하거나 변경할 때 `mockNetwork`에 해당 요청과 응답을 추가합니다. Android `mock` 빌드에서도 UI에서 같은 기능을 확인할 수 있도록 기존 Mock 네트워크와 DI 경로를 사용합니다.
