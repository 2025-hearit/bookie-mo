# kmp-review

Kotlin Multiplatform / Compose Multiplatform PR을 Claude Code로 리뷰하는 Skill과, 이를 PR마다 자동 실행하는 GitHub Actions 구성 문서.

> 이 파일은 사람이 읽는 문서다. Claude가 따르는 절차는 `SKILL.md`에 있다.

## 한눈에 보기

- PR이 열리거나 푸시되면 GitHub Actions가 **self-hosted runner(러너 주인의 Mac)** 에서 `claude -p "/kmp-review"`를 실행한다
- API 키를 쓰지 않는다. 러너 Mac에 로그인된 Claude Code 계정으로 실행된다
- Claude는 변경 경로에 맞는 체크리스트만 읽고, PR에 인라인 코멘트(최대 10개)와 요약을 PR 리뷰 1건으로 묶어 남긴다 (알림 1개)
- 코드 리뷰는 코멘트만 남기고 머지를 막지 않는다. 보안 리뷰는 별도 job이며 취약점이 나오면 실패한다
- 같은 지적이 반복되면 코멘트 대신 `REVIEW.md`에 규칙으로 추가한다

## 구성 파일

| 파일 | 역할 |
|---|---|
| `CLAUDE.md` (레포 루트) | 모듈 구조, 빌드·테스트 명령, 공통 규칙 |
| `REVIEW.md` (레포 루트) | 이 레포만의 리뷰 기준. 체크리스트보다 우선 |
| `SKILL.md` | 리뷰 절차, 심각도, 출력 형식 |
| `checklists/*.md` | 경로별 KMP 체크리스트 8종 |
| `scripts/classify_diff.sh` | 변경 파일 → 적용할 체크리스트 (빌드 산출물 등 제외) |
| `templates/summary.md` | 요약 코멘트 형식 |
| `.github/workflows/claude-kmp-review.yml` | 코드 리뷰 워크플로우 |
| `.github/workflows/claude-security-review.yml` | 보안 리뷰 워크플로우 |

## 경로 → 체크리스트

| 변경 경로 | 체크리스트 |
|---|---|
| 모든 `*.kt` | kotlin-base |
| `**/commonMain/**/*.kt` | common-main |
| `androidMain`, `iosMain` 등 플랫폼 소스셋 | platform-actual |
| `@Composable` 포함 파일, `composeResources/` | compose-mp |
| `commonTest`, `androidHostTest`, `androidDeviceTest`, `*Test.kt` | testing |
| `*.gradle.kts`, `libs.versions.toml`, `gradle.properties` | gradle |
| `iosApp/**/*.swift` | ios-interop |
| `AndroidManifest.xml`, `Info.plist`, `*.entitlements` | manifest-plist |

제외: `build/`, `.gradle/`, `generated/`, `.kotlin/`, `ksp/`, `kapt/`, `*.klib`, `DerivedData/`, `Pods/`, `*.xcodeproj/`, `*.xcworkspace/`, `gradle-wrapper.properties`

## 언제 실행되나

| 상황 | 코드 리뷰 | 보안 리뷰 |
|---|---|---|
| develop/main 대상 PR 열림, 푸시, ready for review | O (Kotlin·Gradle·Swift·Manifest·plist·리소스가 바뀐 경우만) | O |
| draft PR | X | X |
| 포크에서 온 PR | X | X |
| dependabot / renovate PR | X | X |
| PR 제목이나 본문에 `/skip-review` | X | X |
| `skip-review` 라벨 | X | X |
| `skip-review` 라벨을 뗌 | O | O |
| PR에 `@claude review` 코멘트 (OWNER·MEMBER·COLLABORATOR) | O (건너뛰기 표시 무시) | - |
| 커밋 메시지에 `[skip ci]` | X (GitHub 기본 기능) | X |

같은 PR에서 새 실행이 시작되면 이전 실행은 취소된다.

## Discord 알림

리뷰 job이 끝나면(성공·실패·취소 모두) Discord 채널에 결과를 보낸다. 코드 리뷰는 `Critical n · High n · Medium n`, 보안 리뷰는 발견 건수가 함께 온다.

- 설정: Discord 채널 설정 → 연동 → 웹후크 → 새 웹후크 → URL 복사 → 레포 Secrets에 `DISCORD_WEBHOOK_URL`로 저장
- secret이 없으면 알림만 건너뛰고 리뷰는 그대로 돈다
- 알림 스크립트: `.github/scripts/notify-discord.py`

## 로컬에서 쓰기

레포에서 Claude Code를 열고 `/kmp-review`를 실행한다. `origin/develop`과의 차이를 리뷰하고, 코멘트를 게시하지 않고 터미널에 출력한다.

## Self-hosted runner 설정 (최초 1회)

러너 Mac에서:

```bash
REPO=2025-hearit/bookie-mo
V=2.338.2   # https://github.com/actions/runner/releases 최신 버전
mkdir -p ~/actions-runner-bookie-mo && cd ~/actions-runner-bookie-mo
curl -fsSL -o runner.tar.gz "https://github.com/actions/runner/releases/download/v$V/actions-runner-osx-arm64-$V.tar.gz"
tar xzf runner.tar.gz && rm runner.tar.gz
TOKEN=$(gh api -X POST "repos/$REPO/actions/runners/registration-token" --jq .token)
./config.sh --unattended --url "https://github.com/$REPO" --token "$TOKEN" \
  --name "$(scutil --get LocalHostName)-claude" --labels claude-review --work _work --replace
echo "/opt/homebrew/bin:/usr/local/bin:/usr/bin:/bin:/usr/sbin:/sbin" > .path
./svc.sh install && ./svc.sh start
```

전제: 러너 Mac에 `claude`(Claude Code, 로그인 완료)와 `gh`가 설치되어 있다.

| 작업 | 명령 (`~/actions-runner-bookie-mo`에서) |
|---|---|
| 상태 확인 | `./svc.sh status` 또는 레포 Settings → Actions → Runners |
| 중지 / 시작 | `./svc.sh stop` / `./svc.sh start` |
| 제거 | `./svc.sh uninstall` 후 `./config.sh remove --token <제거 토큰>` |

- Mac이 꺼져 있거나 잠자기 상태면 job은 대기하고, 러너가 다시 연결되면 실행된다 (GitHub 대기 한도 24시간)
- 러너는 러너 주인의 계정 권한으로 실행된다. 레포 쓰기 권한이 있는 사람이 PR에서 워크플로우를 고치면 러너 Mac에서 명령을 실행할 수 있으므로, 쓰기 권한은 신뢰하는 팀원에게만 준다
- 리뷰 사용량은 러너 주인의 Claude 구독 한도에서 차감된다

## 기준 고치기

| 하고 싶은 것 | 고칠 파일 |
|---|---|
| 이 레포에서만 적용할 규칙 추가 | `REVIEW.md` |
| KMP 일반 기준 추가·수정 | `checklists/<이름>.md` |
| 새 경로를 체크리스트에 연결 | `scripts/classify_diff.sh` + `SKILL.md` 표 |
| 코멘트 형식, 심각도 기준 | `SKILL.md`, `templates/summary.md` |
| 실행 조건, 모델, 턴 수 | `.github/workflows/*.yml` |

리뷰가 놓친 버그로 사고가 나거나, 팀원이 리뷰 코멘트를 계속 거절하면 그 사례를 `REVIEW.md`나 체크리스트에 반영한다.

## 참고

- [클로드 코드 팀이 코드 리뷰를 하는 방법 (velog)](https://velog.io/@cjkangme/TIL-%ED%81%B4%EB%A1%9C%EB%93%9C-%EC%BD%94%EB%93%9C-%ED%8C%80%EC%9D%B4-%EC%BD%94%EB%93%9C-%EB%A6%AC%EB%B7%B0%EB%A5%BC-%ED%95%98%EB%8A%94-%EB%B0%A9%EB%B2%95)
- [CodeRabbit KMP & CMP 리뷰 설정 가이드](https://www.coderabbit-users.kr/best-practices/coderabbit-kmp-cmp-guide)
