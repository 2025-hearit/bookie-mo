#!/usr/bin/env python3
"""보안 리뷰 결과를 PR 코멘트 1개로 유지한다: 이전 코멘트가 있으면 내용을 갱신하고, 없으면 새로 단다."""
import json
import os
import re
import sys
import urllib.request

MARKER = "<!-- claude-security-review -->"
repo, pr, sha = os.environ["REPO"], os.environ["PR_NUMBER"], os.environ["HEAD_SHA"]
text = open(sys.argv[1], encoding="utf-8").read()
m = re.search(r"===SECURITY_COMMENT_START===\s*(.*?)\s*===SECURITY_COMMENT_END===", text, re.S)
if not m:
    sys.exit("보안 리뷰 본문을 찾지 못함")
body = f"{MARKER}\n{m.group(1).strip()}\n\n<sub>마지막 검사 커밋: {sha[:7]}</sub>"


def api(method, path, payload=None):
    req = urllib.request.Request(
        f"https://api.github.com/repos/{repo}/{path}",
        data=json.dumps(payload).encode() if payload is not None else None,
        method=method,
        headers={"Authorization": f"Bearer {os.environ['GH_TOKEN']}", "Accept": "application/vnd.github+json",
                 "Content-Type": "application/json"},
    )
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.load(r)


existing = None
page = 1
while True:
    batch = api("GET", f"issues/{pr}/comments?per_page=100&page={page}")
    for c in batch:
        b = c.get("body") or ""
        # 마커가 없는 예전 코멘트(## Security Review로 시작)도 이어받는다
        if c["user"]["login"] == "github-actions[bot]" and (MARKER in b or b.startswith("## Security Review")):
            existing = c
    if len(batch) < 100:
        break
    page += 1

if existing:
    res = api("PATCH", f"issues/comments/{existing['id']}", {"body": body})
    print(f"보안 리뷰 코멘트 갱신: {res.get('html_url')}")
else:
    res = api("POST", f"issues/{pr}/comments", {"body": body})
    print(f"보안 리뷰 코멘트 게시: {res.get('html_url')}")
