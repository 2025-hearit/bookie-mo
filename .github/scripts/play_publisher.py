"""Google Play Developer API: 권한 확인(check)과 AAB 업로드(upload). 표준 라이브러리만 쓴다.

토큰은 환경 변수 PLAY_ACCESS_TOKEN 으로만 받고 출력하지 않는다. 올리는 트랙은 내부 테스트(internal)로 고정한다.
"""

import argparse
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request

PACKAGE = "read.book.bookie"
TRACK = "internal"
HOST = os.environ.get("PLAY_API_HOST", "https://androidpublisher.googleapis.com")
APP = f"/androidpublisher/v3/applications/{PACKAGE}"


class PlayError(Exception):
    pass


def call(method, path, body=None, data=None):
    headers = {"Authorization": f"Bearer {os.environ['PLAY_ACCESS_TOKEN']}"}
    if data is not None:
        headers["Content-Type"] = "application/octet-stream"
    elif body is not None:
        data = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    elif method == "POST":
        data = b""
    request = urllib.request.Request(HOST + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=600) as response:
            raw = response.read()
    except urllib.error.HTTPError as e:
        try:
            message = json.loads(e.read())["error"]["message"]
        except (ValueError, KeyError, TypeError):
            message = "응답을 읽지 못함"
        raise PlayError(f"{method} {path.split('?')[0]} -> HTTP {e.code}: {message}") from None
    except urllib.error.URLError as e:
        raise PlayError(f"{method} {path.split('?')[0]} -> 연결 실패: {e.reason}") from None
    return json.loads(raw) if raw else {}


def discard(edit):
    try:
        call("DELETE", f"{APP}/edits/{edit}")
    except PlayError as e:
        print(f"::warning::임시 편집을 지우지 못함 (자동으로 만료됨): {e}")


def check():
    """편집을 열어 트랙을 읽고 버린다. 스토어에는 아무것도 바뀌지 않는다."""
    edit = call("POST", f"{APP}/edits")["id"]
    try:
        tracks = call("GET", f"{APP}/edits/{edit}/tracks").get("tracks", [])
    finally:
        discard(edit)
    print(f"{PACKAGE}: Play API 접근 확인")
    for track in tracks:
        for release in track.get("releases", []):
            print(f"- {track['track']}: {release.get('status')} versionCodes={release.get('versionCodes', [])}")


def upload(aab, status):
    with open(aab, "rb") as f:
        data = f.read()
    edit = call("POST", f"{APP}/edits")["id"]
    try:
        bundle = call("POST", f"/upload{APP}/edits/{edit}/bundles?uploadType=media", data=data)
        code = str(bundle["versionCode"])
        release = {"status": status, "versionCodes": [code]}
        call("PUT", f"{APP}/edits/{edit}/tracks/{TRACK}", body={"track": TRACK, "releases": [release]})
        call("POST", f"{APP}/edits/{edit}:commit")
    except PlayError:
        discard(edit)
        raise
    print(f"{PACKAGE}: versionCode {code} 을(를) {TRACK} 트랙에 {status} 상태로 올림")


def main():
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("check")
    up = commands.add_parser("upload")
    up.add_argument("aab")
    up.add_argument("--status", choices=["draft", "completed"], default="draft")
    args = parser.parse_args()
    try:
        check() if args.command == "check" else upload(args.aab, args.status)
    except PlayError as e:
        print(f"::error::{e}")
        sys.exit(1)


if __name__ == "__main__":
    main()
