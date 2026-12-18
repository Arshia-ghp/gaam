#!/usr/bin/env python3
"""Generate transparent PWA icon assets from the canonical Ghaam logo."""
from __future__ import annotations

import shutil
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
    with Image.open(source) as image:
        image = image.convert("RGBA")
        if image.getchannel("A").getextrema()[0] != 0:
            raise SystemExit("Canonical logo no longer has transparent pixels.")
        # Keep the entire feather/cap mark visible with calm margins; no crop or backdrop.
        image.thumbnail((820, 820), Image.Resampling.LANCZOS)
        canvas = Image.new("RGBA", (1024, 1024), (0, 0, 0, 0))
        canvas.alpha_composite(image, ((1024-image.width)//2, (1024-image.height)//2))
        canvas.save(assets / "ghaam-logo.webp", "WEBP", quality=96, method=6)
        for size, name in [(192, "ghaam-icon-192.png"), (512, "ghaam-icon-512.png"), (180, "ghaam-apple-touch-icon-180.png")]:
            icon = canvas.resize((size, size), Image.Resampling.LANCZOS)
            icon.save(assets / name, "PNG", optimize=True)
            with Image.open(assets / name) as check:
                if check.mode != "RGBA" or check.size != (size, size):
                    raise SystemExit(f"Invalid generated asset: {name}")
                if check.getchannel("A").getextrema()[0] != 0:
                    raise SystemExit(f"Transparency lost: {name}")
    manifest = (web / "manifest.webmanifest").read_text(encoding="utf-8")
    if "ghaam-icon-192.png" not in manifest or "ghaam-icon-512.png" not in manifest:
        raise SystemExit("PWA manifest is not configured to use the generated PNG icons.")
    app = (web / "app.js").read_text(encoding="utf-8")
    if "ghaam-icon-512.png" not in app:
        raise SystemExit("In-app logo is not configured to use the generated transparent icon.")
    sw = (web / "sw.js").read_text(encoding="utf-8")
    for name in ["ghaam-logo.webp", "ghaam-icon-192.png", "ghaam-icon-512.png", "ghaam-apple-touch-icon-180.png"]:
        if name not in sw:
            raise SystemExit(f"Service-worker cache does not include {name}.")
        if not (assets / name).is_file():
            raise SystemExit(f"Generated PWA asset missing: {name}")
    print("PWA branding assets generated and alpha-channel verified.")
    print("Icons: 192, 512 and 180 px; source logo is the canonical Ghaam asset.")

if __name__ == "__main__":
    main()
