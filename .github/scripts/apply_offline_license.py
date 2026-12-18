#!/usr/bin/env python3
"""Install the offline 90-day Ghaam license gate into the CI-extracted Android source."""
from __future__ import annotations

import re
import shutil
import sys
from pathlib import Path


def fail(message: str) -> None:
    raise SystemExit(f"OFFLINE LICENSE PATCH FAILED: {message}")


def main() -> None:
    if len(sys.argv) != 2:
        fail("usage: apply_offline_license.py <android-project-directory>")

    project = Path(sys.argv[1]).resolve()
    if not (project / "app/src/main/AndroidManifest.xml").is_file():
        fail(f"Android project not found at {project}")

    repo_root = Path(__file__).resolve().parents[2]
    source_files = {
        repo_root / "licensing/android/GhaamLicenseManager.kt":
            project / "app/src/main/java/ir/ghaam/app/license/GhaamLicenseManager.kt",
        repo_root / "licensing/android/GhaamLicenseGate.kt":
            project / "app/src/main/java/ir/ghaam/app/ui/GhaamLicenseGate.kt",
        repo_root / "licensing/tests/GhaamLicenseVerifierTest.kt":
            project / "app/src/test/java/ir/ghaam/app/license/GhaamLicenseVerifierTest.kt",
    }

    for source, destination in source_files.items():
        if not source.is_file():
            fail(f"required license source is missing: {source.relative_to(repo_root)}")
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source, destination)

    activity_file = project / "app/src/main/java/ir/ghaam/app/MainActivity.kt"
    activity = activity_file.read_text(encoding="utf-8")
    old_import = "import ir.ghaam.app.ui.GhaamRoot"
    new_import = "import ir.ghaam.app.ui.GhaamLicenseGate"
    old_call = "GhaamRoot(database = database)"
    new_call = "GhaamLicenseGate(database = database)"

    if old_import in activity and new_import not in activity:
        if activity.count(old_import) != 1 or activity.count(old_call) != 1:
            fail("MainActivity does not match the expected original entry-point structure")
        activity = activity.replace(old_import, new_import, 1)
        activity = activity.replace(old_call, new_call, 1)
    elif new_import in activity and new_call in activity:
        if old_import in activity or old_call in activity:
            fail("MainActivity contains mixed old and new license entry points")
    else:
        fail("MainActivity entry point was not recognized; refusing to overwrite it")
    activity_file.write_text(activity, encoding="utf-8")

    gradle_file = project / "app/build.gradle.kts"
    gradle = gradle_file.read_text(encoding="utf-8")
    code_matches = list(re.finditer(r"(?m)^\s*versionCode\s*=\s*(\d+)\s*$", gradle))
    name_matches = list(re.finditer(r'(?m)^\s*versionName\s*=\s*"([^"]+)"\s*$', gradle))
    if len(code_matches) != 1 or len(name_matches) != 1:
        fail("Could not identify one versionCode and one versionName in app/build.gradle.kts")

    current_code = int(code_matches[0].group(1))
    current_name = name_matches[0].group(1)
    if current_code in {3, 4, 5} and current_name in {"1.0.2", "1.0.3", "1.0.4"}:
        gradle = gradle[:code_matches[0].start(1)] + "6" + gradle[code_matches[0].end(1):]
        name_matches = list(re.finditer(r'(?m)^\s*versionName\s*=\s*"([^"]+)"\s*$', gradle))
        gradle = gradle[:name_matches[0].start(1)] + "1.0.5" + gradle[name_matches[0].end(1):]
    elif current_code == 6 and current_name == "1.0.5":
        pass
    else:
        fail(f"Unexpected app version {current_name} ({current_code}); review before applying the license release")
    gradle_file.write_text(gradle, encoding="utf-8")

    checked_activity = activity_file.read_text(encoding="utf-8")
    if checked_activity.count(new_call) != 1 or old_call in checked_activity:
        fail("MainActivity license gate verification failed")
    for destination in source_files.values():
        if not destination.is_file() or destination.stat().st_size == 0:
            fail(f"license file was not installed: {destination}")

    checked_gradle = gradle_file.read_text(encoding="utf-8")
    if 'versionCode = 6' not in checked_gradle or 'versionName = "1.0.5"' not in checked_gradle:
        fail("version bump verification failed")

    print("Offline Ghaam license gate installed.")
    print("Activation: signed shared code, offline verification, 90 days from first activation.")
    print("Source version: 1.0.5 (versionCode 6). Existing Room data is not touched.")


if __name__ == "__main__":
    main()
