#!/usr/bin/env python3
"""Claude 출력에서 리뷰 JSON을 꺼내 PR 리뷰 1건으로 게시한다 (Claude에게 GitHub 쓰기 권한을 주지 않기 위해)."""
import json
import os
import re
import sys
import urllib.error
import urllib.request

repo, pr, sha = os.environ["REPO"], os.environ["PR_NUMBER"], os.environ["HEAD_SHA"]
text = open(sys.argv[1], encoding="utf-8").read()
m = re.search(r"===REVIEW_JSON_START===\s*(\{.*?\})\s*===REVIEW_JSON_END===", text, re.S)
if not m:
    sys.exit("리뷰 JSON을 찾지 못함")
review = json.loads(m.group(1))
body = review.get("body", "").strip() or "KMP Review"
comments = [
    {"path": c["path"], "line": int(c["line"]), "side": "RIGHT", "body": c["body"]}
    for c in (review.get("comments") or [])[:10]
    if c.get("path") and c.get("line") and c.get("body")
]


def post(payload):
    req = urllib.request.Request(
        f"https://api.github.com/repos/{repo}/pulls/{pr}/reviews",
        data=json.dumps(payload).encode(),
        headers={"Authorization": f"Bearer {os.environ['GH_TOKEN']}", "Accept": "application/vnd.github+json",
                 "Content-Type": "application/json"},
    )
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.load(r)


try:
    res = post({"commit_id": sha, "event": "COMMENT", "body": body, "comments": comments})
except urllib.error.HTTPError as e:
    # 줄 번호가 diff 밖이면 422. 인라인 없이 본문에 합쳐서 다시 게시한다
    print(f"인라인 게시 실패({e.code}): {e.read().decode()[:300]}")
    extra = "\n\n### 인라인으로 달지 못한 코멘트\n" + "\n\n".join(
        f"**{c['path']}:{c['line']}**\n{c['body']}" for c in comments)
    res = post({"commit_id": sha, "event": "COMMENT", "body": body + (extra if comments else "")})
print(f"리뷰 게시: {res.get('html_url')} (인라인 {len(comments)}개)")
