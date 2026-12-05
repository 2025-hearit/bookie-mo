# manifest-plist — AndroidManifest.xml, Info.plist, *.entitlements

| 항목 | 왜 문제인가 | 심각도 |
|---|---|---|
| 위험 권한 추가에 런타임 요청 코드·사유가 없음 | 기능 동작 안 함, 스토어 심사 리젝 | High |
| `android:exported` 미명시, 과도한 intent-filter | 외부 앱 접근 | High |
| `debuggable`, `usesCleartextTraffic="true"`, `allowBackup` | 보안 | High |
| Info.plist 개인정보 권한 키에 사유 문자열 없음 | iOS 크래시·심사 리젝 | Critical |
| `NSAllowsArbitraryLoads` = true | ATS 해제, 보안 | High |
