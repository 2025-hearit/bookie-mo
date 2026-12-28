# Play 업로드 권한 준비

`.github/workflows/play.yml`이 Google Play의 내부 테스트 트랙에 올릴 수 있게 하는 준비입니다. 한 번만 합니다.
서비스 계정 키 파일(JSON)은 만들지 않습니다. GitHub Actions가 WIF로 업로드 전용 계정이 됩니다.

## 1. 업로드 전용 계정 만들기

GCP 프로젝트 Owner가 [Cloud Shell](https://shell.cloud.google.com)에 그대로 붙여 넣습니다.

```bash
PROJECT_ID=project-4e645c67-481e-4dc0-a49
REPO=2025-hearit/bookie-mo
PROJECT_NUMBER=$(gcloud projects describe "$PROJECT_ID" --format='value(projectNumber)')
SA="bookie-play-publisher@${PROJECT_ID}.iam.gserviceaccount.com"
POOL="projects/${PROJECT_NUMBER}/locations/global/workloadIdentityPools/github-mobile"

gcloud services enable androidpublisher.googleapis.com iamcredentials.googleapis.com sts.googleapis.com \
  --project="$PROJECT_ID"
gcloud iam service-accounts create bookie-play-publisher \
  --project="$PROJECT_ID" --display-name="Bookie Play publisher"
gcloud iam workload-identity-pools create github-mobile \
  --project="$PROJECT_ID" --location=global --display-name="GitHub Actions bookie-mo"
gcloud iam workload-identity-pools providers create-oidc bookie-mo \
  --project="$PROJECT_ID" --location=global --workload-identity-pool=github-mobile \
  --issuer-uri="https://token.actions.githubusercontent.com" \
  --attribute-mapping="google.subject=assertion.sub,attribute.repository=assertion.repository" \
  --attribute-condition="assertion.repository == '${REPO}' && assertion.workflow_ref == '${REPO}/.github/workflows/play.yml@refs/heads/develop'"
gcloud iam service-accounts add-iam-policy-binding "$SA" --project="$PROJECT_ID" \
  --role=roles/iam.workloadIdentityUser \
  --member="principalSet://iam.googleapis.com/${POOL}/attribute.repository/${REPO}"

echo "PLAY_WIF_PROVIDER = ${POOL}/providers/bookie-mo"
```

백엔드의 `github` 풀은 같이 쓰지 않습니다. 그 풀의 로그 읽기 계정은 브랜치 이름(`refs/heads/main`)에만 묶여 있어,
앱 저장소를 넣으면 앱 저장소의 `main`에도 열릴 수 있습니다.

## 2. 공급자 값

위 명령이 마지막에 출력하는 공급자 이름은 비밀이 아니라서 `play.yml`에 적어 두었습니다. 프로젝트나 풀을 바꾸면 그 값을 고칩니다.

## 3. Play Console에서 권한 주기

앱(`read.book.bookie`)을 먼저 만들어야 앱 권한을 줄 수 있습니다.

1. Play Console → **사용자 및 권한** → 새 사용자 초대
2. 이메일: `bookie-play-publisher@project-4e645c67-481e-4dc0-a49.iam.gserviceaccount.com`
3. **앱 권한** 탭 → 앱 추가 → Bookie → 아래만 켜고 적용
   - 앱 정보 보기
   - 앱을 테스트 트랙으로 출시
   - 테스트 트랙 관리 및 테스터 목록 수정
   - 앱 정보 관리 (스토어 등록정보, 가격, 인앱 상품)
4. **사용자 초대**

계정 권한의 **관리자**와 프로덕션 출시 권한은 주지 않습니다. 메뉴 이름은 콘솔 버전에 따라 조금 다를 수 있습니다.

## 4. 첫 AAB와 확인

첫 AAB(versionCode 1)는 키가 있는 PC에서 만들어 콘솔의 내부 테스트에 직접 올립니다.
그다음 Actions → **Play** → Run workflow에서 `check`를 돌립니다. 권한만 확인하고 스토어는 바꾸지 않습니다.

## 5. 업로드

`upload`는 AAB를 업로드 키로 서명해야 하므로 저장소 **Secrets**가 필요합니다.

- `PLAY_UPLOAD_KEYSTORE_BASE64`: 키스토어 파일을 base64로 바꾼 값
- `PLAY_UPLOAD_KEYSTORE_PASSWORD`: 키스토어 비밀번호 (키 비밀번호도 같아야 함, 별칭은 `upload`)

저장소에 쓸 수 있는 사람은 워크플로를 고쳐 secret을 꺼낼 수 있습니다. 키를 소유자 PC에만 두려면 넣지 말고 AAB를 콘솔에서 직접 올립니다.

앱을 아직 정식으로 게시하지 않았으면 `release_status`는 `draft`여야 합니다. 올린 뒤 콘솔에서 출시를 누릅니다.

## 6. 스토어 문구

`store/listings/<언어>.json`을 고쳐 develop에 합친 뒤 `listing`을 돌리면 앱 이름, 짧은 설명, 자세한 설명이 등록됩니다.
콘솔에서 직접 고친 문구는 덮어씁니다. 콘솔 설문 답변 초안은 [play-console-answers.md](play-console-answers.md)에 있습니다.
