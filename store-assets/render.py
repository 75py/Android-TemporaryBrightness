#!/usr/bin/env python3
"""Draws the screenshots for Google Play into metadata/<language>/images/phoneScreenshots/. See README.md."""
import os
import pathlib

from playwright.sync_api import sync_playwright

ROOT = pathlib.Path(__file__).resolve().parent
# Where the ring goes: left, top, width and height, in pixels of the capture
TILE = (39, 202, 236, 175)
# Headline, then either two phones (capture in screens/<language>/, state of the screen, label) or the tile
PICTURES = {
    "ja-JP": [
        ("写真を見せるときに\n画面を明るく", [("photo", "dim", "いつもの明るさ"), ("bar", "", "上書き中")]),
        ("クイック設定から\nオン・オフ", TILE),
        ("画面を消すと\n元の明るさに戻る", [("photo", "off", "画面オフ"), ("photo", "dim", "いつもの明るさ")]),
    ],
    "en-US": [
        ("Brighten the screen\nto show a photo", [("photo", "dim", "Usual brightness"), ("bar", "", "Overridden")]),
        ("On and off\nfrom Quick Settings", TILE),
        ("Ends when the\nscreen turns off", [("photo", "off", "Screen off"), ("photo", "dim", "Usual brightness")]),
    ],
}


def main():
    with sync_playwright() as playwright:
        # CHROMIUM: a browser that is already there, instead of the one from "playwright install"
        browser = playwright.chromium.launch(executable_path=os.environ.get("CHROMIUM"))
        page = browser.new_page(viewport={"width": 1080, "height": 1920})
        for language, pictures in PICTURES.items():
            output = ROOT.parent / "metadata" / language / "images/phoneScreenshots"
            output.mkdir(parents=True, exist_ok=True)
            screens = ROOT / "screens" / language
            for number, (title, content) in enumerate(pictures, 1):
                if content is TILE:
                    parts = {"card": (screens / "tile.png").as_uri(), "ring": TILE}
                else:
                    parts = {"phones": [
                        {"source": (screens / f"{name}.png").as_uri(), "state": state, "label": label}
                        for name, state, label in content
                    ]}
                page.goto((ROOT / "template.html").as_uri())
                page.evaluate("show", {"lang": language, "title": title, **parts})
                page.screenshot(path=output / f"{number}.png")
        browser.close()


main()
