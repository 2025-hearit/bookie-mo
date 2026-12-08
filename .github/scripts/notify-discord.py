#!/usr/bin/env python3
"""리뷰 결과를 Discord webhook으로 보낸다. 값은 모두 환경변수로 받는다 (PR 제목 등 외부 입력을 셸에 넣지 않기 위해)."""
import json
import os
import sys
import urllib.request

url = os.environ.get("DISCORD_WEBHOOK_URL", "").strip()
if not url:
    print("DISCORD_WEBHOOK_URL 없음, 알림 생략")
    sys.exit(0)

status = os.environ.get("STATUS", "unknown")
label = {"success": "성공", "failure": "실패", "cancelled": "취소"}.get(status, status)
color = {"success": 0x2EA043, "failure": 0xD1242F}.get(status, 0x8B949E)

lines = [f"[#{os.environ.get('PR_NUMBER', '?')} {os.environ.get('PR_TITLE', '')}]({os.environ.get('PR_URL', '')})"]
detail = os.environ.get("DETAIL", "").strip()
if detail:
    lines.append(detail)
lines.append(f"작성자: {os.environ.get('ACTOR', '')}")

payload = {
    "username": "Claude Review",
    "embeds": [{
        "title": f"{os.environ.get('WORKFLOW', 'Claude Review')} · {label}",
        "url": os.environ.get("RUN_URL", ""),
        "color": color,
        "description": "\n".join(lines)[:4000],
    }],
}
req = urllib.request.Request(url, data=json.dumps(payload).encode(), headers={"Content-Type": "application/json", "User-Agent": "claude-review-notifier"})
try:
    urllib.request.urlopen(req, timeout=15)
    print("Discord 알림 전송")
except Exception as e:  # 알림 실패가 리뷰 결과를 바꾸지 않게 한다
    print(f"Discord 알림 실패: {e}")
