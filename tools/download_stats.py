#!/usr/bin/env python3
# -*- coding: utf-8 -*-
# 禾秝軟體開發團隊 代碼:js0935
"""
統計 GitHub Releases 各 APK 的下載次數，產生：
  docs/downloads.json          機器可讀的完整統計（README 徽章用）
  docs/downloads.md            人看的表格（總計＋各版本）
  docs/downloads_history.csv   每日總下載數快照（同一天會覆寫）

用法：
  python3 tools/download_stats.py
  GITHUB_TOKEN=... python3 tools/download_stats.py   # 建議設定，避免 API 速率限制
  REPO=owner/name python3 tools/download_stats.py    # 預設 js0935/HeliTouch
"""
import csv
import datetime
import json
import os
import sys
import urllib.request
import urllib.error

REPO = os.environ.get("REPO", "js0935/HeliTouch")
API = os.environ.get("GITHUB_API_URL", "https://api.github.com").rstrip("/")
TOKEN = os.environ.get("GITHUB_TOKEN", "").strip()
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DOCS = os.path.join(ROOT, "docs")


def api_get(url):
    req = urllib.request.Request(url)
    req.add_header("Accept", "application/vnd.github+json")
    req.add_header("User-Agent", "HeliTouch-DownloadStats")
    if TOKEN:
        req.add_header("Authorization", "Bearer " + TOKEN)
    with urllib.request.urlopen(req, timeout=30) as resp:
        data = json.loads(resp.read().decode("utf-8"))
        link = resp.headers.get("Link", "")
    return data, link


def fetch_releases():
    releases = []
    url = f"{API}/repos/{REPO}/releases?per_page=100"
    while url:
        data, link = api_get(url)
        releases.extend(data)
        next_url = None
        for part in link.split(","):
            if 'rel="next"' in part:
                next_url = part.split(";")[0].strip().strip("<>")
        url = next_url
    return releases


def main():
    os.makedirs(DOCS, exist_ok=True)
    releases = fetch_releases()
    out = []
    total = 0
    for r in releases:
        if r.get("draft"):
            continue
        assets = []
        r_total = 0
        for a in r.get("assets", []):
            if not a.get("name", "").lower().endswith(".apk"):
                continue
            cnt = int(a.get("download_count", 0) or 0)
            assets.append({
                "name": a.get("name", ""),
                "size": int(a.get("size", 0) or 0),
                "downloads": cnt,
                "url": a.get("browser_download_url", ""),
            })
            r_total += cnt
        total += r_total
        out.append({
            "tag": r.get("tag_name", ""),
            "name": r.get("name", ""),
            "published_at": r.get("published_at", ""),
            "html_url": r.get("html_url", ""),
            "prerelease": bool(r.get("prerelease", False)),
            "downloads": r_total,
            "assets": assets,
        })
    out.sort(key=lambda x: x.get("published_at") or "", reverse=True)

    now = datetime.datetime.now(datetime.timezone.utc)
    updated = now.strftime("%Y-%m-%dT%H:%M:%SZ")
    today = now.strftime("%Y-%m-%d")

    # docs/downloads.json
    payload = {
        "repo": REPO,
        "updated": updated,
        "total_downloads": total,
        "releases": out,
    }
    with open(os.path.join(DOCS, "downloads.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(payload, f, ensure_ascii=False, indent=2)
        f.write("\n")

    # docs/downloads_history.csv
    hist_path = os.path.join(DOCS, "downloads_history.csv")
    rows = []
    if os.path.exists(hist_path):
        with open(hist_path, "r", encoding="utf-8", newline="") as f:
            rows = [row for row in csv.reader(f) if row]
    if not rows or rows[0] != ["date", "total_downloads"]:
        rows = [["date", "total_downloads"]] + [r for r in rows if r and r[0] != "date"]
    if len(rows) > 1 and rows[-1][0] == today:
        rows[-1][1] = str(total)
    else:
        rows.append([today, str(total)])
    with open(hist_path, "w", encoding="utf-8", newline="\n") as f:
        w = csv.writer(f)
        w.writerows(rows)

    # docs/downloads.md
    lines = []
    lines.append("# 下載統計")
    lines.append("")
    lines.append(f"最後更新：{updated}（UTC）")
    lines.append("")
    lines.append(f"## 總下載次數：**{total}**")
    lines.append("")
    lines.append("> 由 GitHub Actions 每日自動更新（`tools/download_stats.py`）；即時數字也可看 README 徽章或各 Release 頁面。")
    lines.append("")
    lines.append("| 版本 | 發布時間 | 檔案 | 下載次數 | 大小 |")
    lines.append("|---|---|---|---:|---:|")
    for rel in out:
        if not rel["assets"]:
            lines.append(f"| [{rel['tag']}]({rel['html_url']}) | {rel['published_at'][:10]} | （無 APK） | {rel['downloads']} | - |")
        for a in rel["assets"]:
            size_mb = a["size"] / (1024 * 1024) if a["size"] else 0
            lines.append(
                f"| [{rel['tag']}]({rel['html_url']}) | {rel['published_at'][:10]} | "
                f"[{a['name']}]({a['url']}) | {a['downloads']} | {size_mb:.2f} MB |"
            )
    lines.append("")
    lines.append("## 每日總下載數")
    lines.append("")
    lines.append("| 日期 | 總下載次數 | 當日增加 |")
    lines.append("|---|---:|---:|")
    hist = rows[1:]
    for i, (d, v) in enumerate(hist):
        try:
            cur = int(v)
        except ValueError:
            cur = 0
        if i == 0:
            delta = "-"
        else:
            try:
                prev = int(hist[i - 1][1])
                delta = f"+{cur - prev}" if cur - prev >= 0 else str(cur - prev)
            except ValueError:
                delta = "-"
        lines.append(f"| {d} | {cur} | {delta} |")
    lines.append("")
    with open(os.path.join(DOCS, "downloads.md"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines))

    print(f"total downloads: {total}")
    for rel in out:
        print(f"  {rel['tag']}: {rel['downloads']} ({len(rel['assets'])} assets)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
