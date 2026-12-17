#!/usr/bin/env python3
"""Install the user-selected transparent logo into the Ghaam Android project."""
from __future__ import annotations

import hashlib
import re
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit("usage: apply_user_logo.py <android-project-directory>")

    root = Path(sys.argv[1]).resolve()
    source = Path("assets/ghaam-logo.webp")
    if not source.is_file():
        raise SystemExit("Selected Ghaam logo asset is missing.")

    data = source.read_bytes()
    if len(data) < 1000 or data[:4] != b"RIFF" or data[8:12] != b"WEBP":
        raise SystemExit("Selected Ghaam logo is not a valid WebP image.")

    resources = root / "app/src/main/res"
    app_logo = resources / "drawable-nodpi/ghaam_logo.webp"
    launcher_logo = resources / "mipmap-xxxhdpi/ic_launcher.webp"
    app_logo.parent.mkdir(parents=True, exist_ok=True)
    launcher_logo.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(source, app_logo)
    shutil.copyfile(source, launcher_logo)

    foreground = resources / "drawable/launcher_foreground.xml"
    foreground.parent.mkdir(parents=True, exist_ok=True)
    foreground.write_text(
        """<?xml version="1.0" encoding="utf-8"?>
<inset xmlns:android="http://schemas.android.com/apk/res/android"
    android:drawable="@drawable/ghaam_logo"
    android:inset="8%" />
""",
        encoding="utf-8",
    )

    adaptive_dir = resources / "mipmap-anydpi-v26"
    adaptive_dir.mkdir(parents=True, exist_ok=True)
    (adaptive_dir / "ic_launcher.xml").write_text(
        """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@android:color/transparent" />
    <foreground android:drawable="@drawable/launcher_foreground" />
</adaptive-icon>
""",
        encoding="utf-8",
    )

    manifest_file = root / "app/src/main/AndroidManifest.xml"
    manifest = manifest_file.read_text(encoding="utf-8")
    application = re.search(r"<application\b[^>]*>", manifest, re.DOTALL)
    if application is None:
        raise SystemExit("AndroidManifest.xml has no application element.")

    app_tag = application.group(0)
    if re.search(r"android:icon\s*=", app_tag):
        app_tag = re.sub(
            r'android:icon\s*=\s*"[^"]+"',
            'android:icon="@mipmap/ic_launcher"',
            app_tag,
            count=1,
        )
    else:
        app_tag = app_tag[:-1] + ' android:icon="@mipmap/ic_launcher">'

    if re.search(r"android:roundIcon\s*=", app_tag):
        app_tag = re.sub(
            r'android:roundIcon\s*=\s*"[^"]+"',
            'android:roundIcon="@mipmap/ic_launcher"',
            app_tag,
            count=1,
        )
    manifest = manifest[:application.start()] + app_tag + manifest[application.end():]
    manifest_file.write_text(manifest, encoding="utf-8")

    ET.parse(manifest_file)
    ET.parse(foreground)
    ET.parse(adaptive_dir / "ic_launcher.xml")
    if app_logo.read_bytes() != data or launcher_logo.read_bytes() != data:
        raise SystemExit("Logo resource copy verification failed.")

    print("Selected logo installed for in-app branding and Android launcher.")
    print("Transparent WebP SHA-256: " + hashlib.sha256(data).hexdigest())
    print("Adaptive launcher background is transparent.")


if __name__ == "__main__":
    main()
