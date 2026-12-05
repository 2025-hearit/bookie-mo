#!/usr/bin/env bash
# 변경 파일 목록(표준입력, 한 줄에 하나)을 받아 적용할 체크리스트를 출력한다.
# 출력: "<checklist>\t<file>" (한 파일에 여러 체크리스트가 걸리면 여러 줄)
set -euo pipefail

while IFS= read -r f; do
  [ -z "$f" ] && continue

  # 제외 경로
  case "$f" in
    */build/*|build/*|*/.gradle/*|*/generated/*|*/.kotlin/*|*/ksp/*|*/kapt/*|*.klib) continue ;;
    */DerivedData/*|*/Pods/*|*.xcodeproj/*|*.xcworkspace/*|*/kotlin-js-store/*) continue ;;
    *gradle-wrapper.properties) continue ;;
  esac

  case "$f" in
    *.kt)
      printf 'kotlin-base\t%s\n' "$f"
      case "$f" in
        */commonMain/*) printf 'common-main\t%s\n' "$f" ;;
        */androidMain/*|*/iosMain/*|*/appleMain/*|*/nativeMain/*|*/jvmMain/*) printf 'platform-actual\t%s\n' "$f" ;;
      esac
      case "$f" in
        */commonTest/*|*/androidHostTest/*|*/androidDeviceTest/*|*/androidUnitTest/*|*/iosTest/*|*/*Test.kt) printf 'testing\t%s\n' "$f" ;;
      esac
      if grep -q '@Composable' "$f" 2>/dev/null; then printf 'compose-mp\t%s\n' "$f"; fi
      ;;
    *.gradle.kts|*libs.versions.toml|*gradle.properties|build-logic/*) printf 'gradle\t%s\n' "$f" ;;
    iosApp/*.swift|*/iosApp/*.swift) printf 'ios-interop\t%s\n' "$f" ;;
    *AndroidManifest.xml|*Info.plist|*.entitlements) printf 'manifest-plist\t%s\n' "$f" ;;
    */composeResources/*) printf 'compose-mp\t%s\n' "$f" ;;
  esac
done
