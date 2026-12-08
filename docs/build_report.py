#!/usr/bin/env python3
"""Render the local report HTML into an A4 PDF with the real application captures."""
from pathlib import Path
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
import os
import shutil
from threading import Thread

from playwright.sync_api import sync_playwright


def main() -> None:
    docs = Path(__file__).resolve().parent
    required = [
        docs / "erd.svg",
        docs / "screenshots/01_equipment.png",
        docs / "screenshots/02_members.png",
        docs / "screenshots/03_rentals.png",
        docs / "screenshots/05_sql_export.png",
    ]
    missing = [str(path.relative_to(docs)) for path in required if not path.is_file()]
    if missing:
        raise SystemExit("보고서에 필요한 파일이 없습니다: " + ", ".join(missing))
    requested = os.environ.get("CHROMIUM_PATH")
    browser_path = requested or shutil.which("chromium") or shutil.which("google-chrome")
    options = {"headless": True, "args": ["--no-sandbox", "--disable-dev-shm-usage"]}
    if browser_path:
        options["executable_path"] = browser_path
    output = docs / "NCS_JAVA_기초_2601110282김동현_기말고사과제.pdf"
    class QuietHandler(SimpleHTTPRequestHandler):
        def log_message(self, format, *args):
            pass

    # Local HTTP also works with managed browsers that intentionally block file://.
    server = ThreadingHTTPServer(("127.0.0.1", 0), partial(QuietHandler, directory=str(docs)))
    thread = Thread(target=server.serve_forever, daemon=True)
    thread.start()
    try:
        with sync_playwright() as p:
            browser = p.chromium.launch(**options)
            page = browser.new_page(viewport={"width": 1000, "height": 1400})
            page.emulate_media(media="print")
            page.goto(f"http://127.0.0.1:{server.server_port}/report.html", wait_until="networkidle")
            page.evaluate("document.fonts.ready")
            broken = page.locator("img").evaluate_all(
                "images => images.filter(i => !i.complete || i.naturalWidth === 0).map(i => i.src)"
            )
            if broken:
                raise SystemExit("이미지를 불러오지 못했습니다: " + ", ".join(broken))
            overflow = page.locator(".page").evaluate_all("""pages => pages.map((p,i) => {
                const footer = p.querySelector('.footer').getBoundingClientRect();
                const bottom = Math.max(...[...p.children].filter(c => !c.classList.contains('footer'))
                    .map(c => c.getBoundingClientRect().bottom));
                return {page:i+1, overflow:p.scrollHeight-p.clientHeight, footerGap:footer.top-bottom};
            }).filter(p => p.overflow > 2 || p.footerGap < 8)""")
            if overflow:
                raise SystemExit("본문이 페이지 또는 꼬리말 영역을 초과했습니다: " + str(overflow))
            page.pdf(path=str(output), print_background=True, prefer_css_page_size=True)
            browser.close()
    finally:
        server.shutdown()
        server.server_close()
    print(f"생성 완료: {output}")


if __name__ == "__main__":
    main()
