"""Google Play Developer API: 권한 확인(check), AAB 업로드(upload), 스토어 문구·이미지 등록(listing). 표준 라이브러리만 쓴다.

토큰은 환경 변수 PLAY_ACCESS_TOKEN 으로만 받고 출력하지 않는다. 올리는 트랙은 내부 테스트(internal)로 고정한다.
"""

import argparse
import json
import os
import pathlib
import sys
import urllib.error
import urllib.parse
import urllib.request

PACKAGE = "read.book.bookie"
TRACK = "internal"
LISTINGS = pathlib.Path(__file__).parents[2] / "store" / "play"
LISTING_LIMITS = {"title": 30, "shortDescription": 80, "fullDescription": 4000}
IMAGE_SIZES = {"icon": (512, 512), "featureGraphic": (1024, 500)}
HOST = os.environ.get("PLAY_API_HOST", "https://androidpublisher.googleapis.com")
APP = f"/androidpublisher/v3/applications/{PACKAGE}"


class PlayError(Exception):
    pass


def call(method, path, body=None, data=None, content_type="application/octet-stream"):
    headers = {"Authorization": f"Bearer {os.environ['PLAY_ACCESS_TOKEN']}"}
    if data is not None:
        headers["Content-Type"] = content_type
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


def png_size(path):
    data = path.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise PlayError(f"{path}: PNG 파일이 아님")
    return int.from_bytes(data[16:20], "big"), int.from_bytes(data[20:24], "big")


def read_images(folder):
    """있는 이미지만 돌려준다. 없는 종류는 스토어에 있는 것을 그대로 둔다."""
    images = {}
    for kind, name in (("icon", "icon.png"), ("featureGraphic", "feature.png")):
        path = folder / name
        if path.exists():
            if png_size(path) != IMAGE_SIZES[kind]:
                raise PlayError(f"{path}: {'x'.join(map(str, IMAGE_SIZES[kind]))} 이어야 함")
            images[kind] = [path]
    phone = sorted((folder / "phone").glob("*.png"))
    if phone:
        if not 2 <= len(phone) <= 8:
            raise PlayError(f"{folder / 'phone'}: 스크린샷은 2~8장이어야 함 (지금 {len(phone)}장)")
        for path in phone:
            png_size(path)
        images["phoneScreenshots"] = phone
    return images


def read_listings():
    listings = {}
    for path in sorted(LISTINGS.glob("*/listing.json")):
        language = path.parent.name
        listing = json.loads(path.read_text(encoding="utf-8"))
        if listing.keys() != LISTING_LIMITS.keys():
            raise PlayError(f"{language}: 항목은 {', '.join(LISTING_LIMITS)} 이어야 함")
        for field, limit in LISTING_LIMITS.items():
            if not 0 < len(listing[field]) <= limit:
                raise PlayError(f"{language}: {field} 은(는) 1~{limit}자여야 함 (지금 {len(listing[field])}자)")
        listings[language] = listing, read_images(path.parent)
    if not listings:
        raise PlayError("store/play/<언어>/listing.json 이 없음")
    return listings


def commit(edit):
    path = f"{APP}/edits/{edit}:commit"
    try:
        call("POST", path)
    except PlayError as e:
        if "changesNotSentForReview" not in str(e):
            raise
        call("POST", f"{path}?changesNotSentForReview=true")
        print("::notice::저장함. 심사 제출은 Play Console 에서 직접 눌러야 함")


def update_listings():
    listings = read_listings()
    edit = call("POST", f"{APP}/edits")["id"]
    try:
        for language, (listing, images) in listings.items():
            at = f"{APP}/edits/{edit}/listings/{language}"
            call("PUT", at, body={"language": language, **listing})
            for kind, paths in images.items():
                call("DELETE", f"{at}/{kind}")
                for path in paths:
                    call("POST", f"/upload{at}/{kind}?uploadType=media", data=path.read_bytes(), content_type="image/png")
        commit(edit)
    except PlayError:
        discard(edit)
        raise
    verify_listings(listings)


def verify_listings(listings):
    """새 편집으로 다시 읽어 저장됐는지 확인하고 버린다."""
    edit = call("POST", f"{APP}/edits")["id"]
    try:
        for language, (listing, images) in listings.items():
            at = f"{APP}/edits/{edit}/listings/{language}"
            saved = call("GET", at)
            for field in LISTING_LIMITS:
                if saved.get(field, "").strip() != listing[field].strip():
                    raise PlayError(f"{language}: {field} 이(가) 저장되지 않음")
            for kind, paths in images.items():
                count = len(call("GET", f"{at}/{kind}").get("images", []))
                if count != len(paths):
                    raise PlayError(f"{language}: {kind} {len(paths)}장 중 {count}장만 저장됨")
            counts = ", ".join(f"{kind} {len(paths)}장" for kind, paths in images.items()) or "이미지 없음"
            print(f"{PACKAGE}: {language} 문구 저장 확인 ({counts})")
    finally:
        discard(edit)


def main():
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("check")
    commands.add_parser("listing")
    up = commands.add_parser("upload")
    up.add_argument("aab")
    up.add_argument("--status", choices=["draft", "completed"], default="draft")
    args = parser.parse_args()
    try:
        if args.command == "upload":
            upload(args.aab, args.status)
        elif args.command == "listing":
            update_listings()
        else:
            check()
    except PlayError as e:
        print(f"::error::{e}")
        sys.exit(1)


if __name__ == "__main__":
    main()
