#!/usr/bin/env python3
"""Generate tightly framed, transparent PWA assets from the canonical logo."""
from __future__ import annotations

import sys
from pathlib import Path
from PIL import Image


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit("usage: prepare_pwa_assets.py <web-root>")
    web = Path(sys.argv[1]).resolve()
    assets = web / "assets"
    source = Path("assets/ghaam-logo.webp")
    if not source.is_file():
        raise SystemExit("Canonical transparent logo assets/ghaam-logo.webp is missing.")
    assets.mkdir(parents=True, exist_ok=True)

    with Image.open(source) as opened:
        image = opened.convert("RGBA")
        visible = image.getchannel("A").point(lambda value: 255 if value > 8 else 0)
        bounds = visible.getbbox()
        if not bounds:
            raise SystemExit("The canonical logo contains no visible pixels.")
        image = image.crop(bounds)
        if image.getchannel("A").getextrema()[0] != 0:
            raise SystemExit("The canonical logo must retain transparent pixels.")

        scale = 820 / max(image.width, image.height)
        size = (max(1, round(image.width * scale)), max(1, round(image.height * scale)))
        image = image.resize(size, Image.Resampling.LANCZOS)
        canvas = Image.new("RGBA", (1024, 1024), (0, 0, 0, 0))
        canvas.alpha_composite(image, ((1024 - image.width) // 2, (1024 - image.height) // 2))
        canvas.save(assets / "ghaam-logo.webp", "WEBP", quality=96, method=6)

        icon_specs = [
            (192, "ghaam-icon-192.png"),
            (512, "ghaam-icon-512.png"),
            (180, "ghaam-apple-touch-icon-180.png"),
        ]
        for px, name in icon_specs:
            icon = canvas.resize((px, px), Image.Resampling.LANCZOS)
            icon.save(assets / name, "PNG", optimize=True)
            with Image.open(assets / name) as check:
                if check.mode != "RGBA" or check.size != (px, px):
                    raise SystemExit(f"Invalid generated asset: {name}")
                alpha = check.getchannel("A").point(lambda value: 255 if value > 8 else 0)
                bbox = alpha.getbbox()
                if not bbox:
                    raise SystemExit(f"Generated icon is blank: {name}")
                ratio = max(bbox[2] - bbox[0], bbox[3] - bbox[1]) / px
                if ratio < 0.65:
                    raise SystemExit(f"Generated mark is too small in {name}: {ratio:.2f}")

    manifest = (web / "manifest.webmanifest").read_text(encoding="utf-8")
    if "ghaam-icon-192.png" not in manifest or "ghaam-icon-512.png" not in manifest:
        raise SystemExit("PWA manifest is not configured to use generated PNG icons.")
    app = (web / "app.js").read_text(encoding="utf-8")
    if "ghaam-icon-512.png" not in app:
        raise SystemExit("In-app branding does not use the generated PNG icon.")
    sw = (web / "sw.js").read_text(encoding="utf-8")
    for name in ["ghaam-logo.webp", "ghaam-icon-192.png", "ghaam-icon-512.png", "ghaam-apple-touch-icon-180.png"]:
        if name not in sw or not (assets / name).is_file():
            raise SystemExit(f"Missing PWA asset or service-worker entry: {name}")
    print("PWA branding generated, tightly framed, and transparent; visible mark occupies at least 65% of icons.")


if __name__ == "__main__":
    main()
