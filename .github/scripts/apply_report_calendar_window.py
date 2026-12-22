#!/usr/bin/env python3
"""Separate the five-day selectable/editable window from 30-day local retention."""
from __future__ import annotations

import re
import sys
from pathlib import Path


def replace_once(source: str, old: str, new: str, label: str) -> str:
    count = source.count(old)
    if count != 1:
        raise SystemExit(f"{label}: expected exactly one anchor, found {count}")
    return source.replace(old, new, 1)


def apply_android(project: Path) -> None:
    app_path = project / "app/src/main/java/ir/ghaam/app/ui/GhaamApp.kt"
    policy_path = project / "app/src/main/java/ir/ghaam/app/util/ReportEditPolicy.kt"
    test_path = project / "app/src/test/java/ir/ghaam/app/util/ReportEditPolicyTest.kt"

    for path in (app_path, policy_path, test_path):
        if not path.is_file():
            raise SystemExit(f"Required Android file is missing: {path}")

    app = app_path.read_text(encoding="utf-8")
    app = replace_once(
        app,
        "import ir.ghaam.app.util.canEditReportDay\n",
        "import ir.ghaam.app.util.canEditReportDay\n"
        "import ir.ghaam.app.util.reportEditCutoff\n"
        "import ir.ghaam.app.util.reportRetentionCutoff\n",
        "Android policy imports",
    )
    app = replace_once(
        app,
        "    val cutoff = today - 29\n",
        "    val cutoff = reportEditCutoff(today)\n"
        "    val retentionCutoff = reportRetentionCutoff(today)\n",
        "Android calendar cutoff",
    )
    app = replace_once(
        app,
        "        dao.deleteOldStudies(cutoff)\n",
        "            dao.deleteOldStudies(retentionCutoff)\n",
        "Android study retention",
    )
    app = replace_once(
        app,
        "        dao.deleteOldClasses(cutoff)\n",
        "            dao.deleteOldClasses(retentionCutoff)\n",
        "Android class retention",
    )
    if "val cutoff = reportEditCutoff(today)" not in app:
        raise SystemExit("Android calendar is not using the five-day cutoff")
    if "dao.deleteOldStudies(cutoff)" in app or "dao.deleteOldClasses(cutoff)" in app:
        raise SystemExit("Android cleanup must use the separate 30-day retention cutoff")
    app_path.write_text(app, encoding="utf-8")

    policy_path.write_text(
        """package ir.ghaam.app.util

const val REPORT_EDIT_WINDOW_DAYS = 5L
const val REPORT_RETENTION_DAYS = 30L

/** First selectable and editable local calendar day (today minus five days). */
fun reportEditCutoff(today: Long): Long = today - REPORT_EDIT_WINDOW_DAYS

/** Old records remain stored for 30 days; this is deliberately not the UI cutoff. */
fun reportRetentionCutoff(today: Long): Long = today - (REPORT_RETENTION_DAYS - 1L)

/** Returns true for today and the five preceding local calendar days. */
fun canEditReportDay(selectedDay: Long, today: Long): Boolean =
    selectedDay in reportEditCutoff(today)..today
""",
        encoding="utf-8",
    )

    test_path.write_text(
        """package ir.ghaam.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportEditPolicyTest {
    private val today = 20_000L

    @Test fun todayIsEditable() = assertTrue(canEditReportDay(today, today))
    @Test fun fiveDaysAgoIsEditable() = assertTrue(canEditReportDay(today - 5L, today))
    @Test fun sixDaysAgoIsReadOnly() = assertFalse(canEditReportDay(today - 6L, today))
    @Test fun futureDatesAreNotEditable() = assertFalse(canEditReportDay(today + 1L, today))

    @Test fun calendarCutoffIsExactlyFiveDaysBeforeToday() =
        assertEquals(today - 5L, reportEditCutoff(today))

    @Test fun localDataRetentionRemainsThirtyDays() =
        assertEquals(today - 29L, reportRetentionCutoff(today))

    @Test fun editAndRetentionWindowsAreIndependent() {
        assertTrue(reportEditCutoff(today) > reportRetentionCutoff(today))
    }
}
""",
        encoding="utf-8",
    )

    gradle_path = project / "app/build.gradle.kts"
    if not gradle_path.is_file():
        raise SystemExit(f"Android Gradle file is missing: {gradle_path}")
    gradle = gradle_path.read_text(encoding="utf-8")
    if "versionCode = 7" in gradle and 'versionName = "1.0.6"' in gradle:
        gradle = replace_once(gradle, "versionCode = 7", "versionCode = 8", "Android versionCode")
        gradle = replace_once(gradle, 'versionName = "1.0.6"', 'versionName = "1.0.7"', "Android versionName")
    elif "versionCode = 8" not in gradle or 'versionName = "1.0.7"' not in gradle:
        raise SystemExit("Unexpected Android release version; refusing unsafe version overwrite")
    gradle_path.write_text(gradle, encoding="utf-8")
    print("Android release version bumped to 1.0.7 (versionCode 8); package ID and signing are unchanged.")
    print("Android calendar selection is limited to 6 days; local cleanup retains 30 days.")
def apply_pwa(web: Path) -> None:
    app_path = web / "app.js"
    policy_path = web / "edit-policy.js"
    test_path = web / "tests/edit-policy.test.js"
    sw_path = web / "sw.js"
    palette_test = web / "tests/palette-contract.test.js"
    accessibility_test = web / "tests/accessibility-font.test.js"
    browser_test = web / "tests/browser-smoke.mjs"

    for path in (app_path, policy_path, test_path, sw_path, palette_test, accessibility_test, browser_test):
        if not path.is_file():
            raise SystemExit(f"Required PWA file is missing: {path}")

    app = app_path.read_text(encoding="utf-8")
    app = replace_once(
        app,
        "import { canEditReportDay } from './edit-policy.js';",
        "import { canEditReportDay, reportEditCutoff, reportRetentionCutoff } from './edit-policy.js';",
        "PWA policy imports",
    )
    app = replace_once(
        app,
        "  cutoff: today - 29,",
        "  cutoff: reportEditCutoff(today),",
        "PWA initial calendar cutoff",
    )
    app = replace_once(
        app,
        "  state.cutoff = state.today - 29;",
        "  state.cutoff = reportEditCutoff(state.today);",
        "PWA refreshed calendar cutoff",
    )
    app = replace_once(
        app,
        "  await deleteOldEntries(state.cutoff);",
        "  await deleteOldEntries(reportRetentionCutoff(state.today));",
        "PWA data retention",
    )
    if "cutoff: today - 29" in app or "state.cutoff = state.today - 29" in app:
        raise SystemExit("PWA calendar still contains the 30-day selection cutoff")
    app_path.write_text(app, encoding="utf-8")

    policy_path.write_text(
        """export const REPORT_EDIT_WINDOW_DAYS = 5;
export const REPORT_RETENTION_DAYS = 30;

/**
 * The calendar only permits selecting today and the five preceding local days.
 * Epoch-day values keep the boundary correct across Jalali/Gregorian month/year changes.
 */
export function reportEditCutoff(todayEpochDay) {
  const today = Number(todayEpochDay);
  if (!Number.isSafeInteger(today)) throw new TypeError('todayEpochDay must be an integer');
  return today - REPORT_EDIT_WINDOW_DAYS;
}

/** Keep old local records for 30 days, independently of the shorter calendar window. */
export function reportRetentionCutoff(todayEpochDay) {
  const today = Number(todayEpochDay);
  if (!Number.isSafeInteger(today)) throw new TypeError('todayEpochDay must be an integer');
  return today - (REPORT_RETENTION_DAYS - 1);
}

export function canEditReportDay(reportEpochDay, todayEpochDay) {
  const reportDay = Number(reportEpochDay);
  const today = Number(todayEpochDay);
  if (!Number.isSafeInteger(reportDay) || !Number.isSafeInteger(today)) return false;
  return reportDay >= reportEditCutoff(today) && reportDay <= today;
}
""",
        encoding="utf-8",
    )

    test_path.write_text(
        """import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import {
  canEditReportDay,
  reportEditCutoff,
  reportRetentionCutoff,
  REPORT_EDIT_WINDOW_DAYS,
  REPORT_RETENTION_DAYS
} from '../edit-policy.js';

test('calendar selection and editing are limited to today plus five prior calendar days', () => {
  const today = 20_000;
  assert.equal(REPORT_EDIT_WINDOW_DAYS, 5);
  assert.equal(reportEditCutoff(today), today - 5);
  assert.equal(canEditReportDay(today, today), true);
  assert.equal(canEditReportDay(today - 5, today), true);
  assert.equal(canEditReportDay(today - 6, today), false);
  assert.equal(canEditReportDay(today + 1, today), false);
});

test('the five-day selection window is separate from 30-day data retention', () => {
  const today = 20_000;
  assert.equal(REPORT_RETENTION_DAYS, 30);
  assert.equal(reportRetentionCutoff(today), today - 29);
  assert.ok(reportEditCutoff(today) > reportRetentionCutoff(today));
});

test('selection cutoff remains correct across month and year boundaries', () => {
  const dayAfterBoundary = 10_000;
  for (let offset = 0; offset <= 5; offset++) {
    assert.equal(canEditReportDay(dayAfterBoundary - offset, dayAfterBoundary), true);
  }
  assert.equal(canEditReportDay(dayAfterBoundary - 6, dayAfterBoundary), false);
});

test('calendar UI uses the edit cutoff while database cleanup uses retention cutoff', async () => {
  const app = await readFile(new URL('../app.js', import.meta.url), 'utf8');
  assert.match(app, /cutoff:\s*reportEditCutoff\(today\)/);
  assert.match(app, /state\.cutoff\s*=\s*reportEditCutoff\(state\.today\)/);
  assert.match(app, /deleteOldEntries\(reportRetentionCutoff\(state\.today\)\)/);
});

test('invalid and fractional epoch days are never editable', () => {
  assert.equal(canEditReportDay(Number.NaN, 20_000), false);
  assert.equal(canEditReportDay(19_999.5, 20_000), false);
});
""",
        encoding="utf-8",
    )

    sw = sw_path.read_text(encoding="utf-8")
    cache_match = re.search(r"gaam-pwa-shell-v(\d+)", sw)
    if cache_match is None:
        raise SystemExit("Could not locate the PWA shell cache version")
    next_cache = f"gaam-pwa-shell-v{int(cache_match.group(1)) + 1}"
    sw = re.sub(r"gaam-pwa-shell-v\d+", next_cache, sw)
    sw_path.write_text(sw, encoding="utf-8")

    updated_cache_tests = 0
    for test_file in (web / "tests").glob("*.test.js"):
        test_text = test_file.read_text(encoding="utf-8")
        updated, count = re.subn(r"gaam-pwa-shell-v\d+", next_cache, test_text)
        if count:
            test_file.write_text(updated, encoding="utf-8")
            updated_cache_tests += 1
    if updated_cache_tests == 0:
        raise SystemExit("No PWA tests were updated to the new shell cache version")

    smoke = browser_test.read_text(encoding="utf-8")
    calendar_anchor = "  await page.waitForSelector('.calendar-card');\n"
    calendar_assertions = """  await page.waitForSelector('.calendar-card');
  const todayCalendarButton = page.locator('.calendar-day.is-today');
  assert.equal(await todayCalendarButton.count(), 1, 'calendar exposes exactly one today marker');
  const todayCalendarEpoch = Number(await todayCalendarButton.getAttribute('data-day'));
  const calendarButtons = page.locator('.calendar-day[data-day]');
  for (let index = 0; index < await calendarButtons.count(); index++) {
    const button = calendarButtons.nth(index);
    const day = Number(await button.getAttribute('data-day'));
    assert.equal(await button.isDisabled(), day < todayCalendarEpoch - 5 || day > todayCalendarEpoch, 'only today and the five previous dates are selectable');
  }
"""
    if "todayCalendarEpoch" not in smoke:
        if calendar_anchor not in smoke:
            raise SystemExit("Could not find the PWA browser calendar test insertion point")
        smoke = smoke.replace(calendar_anchor, calendar_assertions, 1)
        browser_test.write_text(smoke, encoding="utf-8")

    print(f"PWA calendar selection is limited to 6 days; local cleanup retains 30 days; browser test verifies selectable dates; shell cache set to {next_cache}.")


def main() -> None:
    if len(sys.argv) != 3:
        raise SystemExit("usage: apply_report_calendar_window.py <android|pwa> <project-directory>")
    mode = sys.argv[1]
    root = Path(sys.argv[2]).resolve()
    if mode == "android":
        apply_android(root)
    elif mode == "pwa":
        apply_pwa(root)
    else:
        raise SystemExit("mode must be android or pwa")


if __name__ == "__main__":
    main()
, gradle)
    if code_match is None or name_match is None:
        raise SystemExit("Could not locate Android versionCode/versionName")
    code, name = int(code_match.group(2)), name_match.group(2)
    if (code, name) == (7, "1.0.6"):
        gradle = gradle[:code_match.start(2)] + "8" + gradle[code_match.end(2):]
        name_match = re.search(r'(?m)^(\s*versionName\s*=\s*")([^"]+)(".*)


def apply_pwa(web: Path) -> None:
    app_path = web / "app.js"
    policy_path = web / "edit-policy.js"
    test_path = web / "tests/edit-policy.test.js"
    sw_path = web / "sw.js"
    palette_test = web / "tests/palette-contract.test.js"
    accessibility_test = web / "tests/accessibility-font.test.js"
    browser_test = web / "tests/browser-smoke.mjs"

    for path in (app_path, policy_path, test_path, sw_path, palette_test, accessibility_test, browser_test):
        if not path.is_file():
            raise SystemExit(f"Required PWA file is missing: {path}")

    app = app_path.read_text(encoding="utf-8")
    app = replace_once(
        app,
        "import { canEditReportDay } from './edit-policy.js';",
        "import { canEditReportDay, reportEditCutoff, reportRetentionCutoff } from './edit-policy.js';",
        "PWA policy imports",
    )
    app = replace_once(
        app,
        "  cutoff: today - 29,",
        "  cutoff: reportEditCutoff(today),",
        "PWA initial calendar cutoff",
    )
    app = replace_once(
        app,
        "  state.cutoff = state.today - 29;",
        "  state.cutoff = reportEditCutoff(state.today);",
        "PWA refreshed calendar cutoff",
    )
    app = replace_once(
        app,
        "  await deleteOldEntries(state.cutoff);",
        "  await deleteOldEntries(reportRetentionCutoff(state.today));",
        "PWA data retention",
    )
    if "cutoff: today - 29" in app or "state.cutoff = state.today - 29" in app:
        raise SystemExit("PWA calendar still contains the 30-day selection cutoff")
    app_path.write_text(app, encoding="utf-8")

    policy_path.write_text(
        """export const REPORT_EDIT_WINDOW_DAYS = 5;
export const REPORT_RETENTION_DAYS = 30;

/**
 * The calendar only permits selecting today and the five preceding local days.
 * Epoch-day values keep the boundary correct across Jalali/Gregorian month/year changes.
 */
export function reportEditCutoff(todayEpochDay) {
  const today = Number(todayEpochDay);
  if (!Number.isSafeInteger(today)) throw new TypeError('todayEpochDay must be an integer');
  return today - REPORT_EDIT_WINDOW_DAYS;
}

/** Keep old local records for 30 days, independently of the shorter calendar window. */
export function reportRetentionCutoff(todayEpochDay) {
  const today = Number(todayEpochDay);
  if (!Number.isSafeInteger(today)) throw new TypeError('todayEpochDay must be an integer');
  return today - (REPORT_RETENTION_DAYS - 1);
}

export function canEditReportDay(reportEpochDay, todayEpochDay) {
  const reportDay = Number(reportEpochDay);
  const today = Number(todayEpochDay);
  if (!Number.isSafeInteger(reportDay) || !Number.isSafeInteger(today)) return false;
  return reportDay >= reportEditCutoff(today) && reportDay <= today;
}
""",
        encoding="utf-8",
    )

    test_path.write_text(
        """import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import {
  canEditReportDay,
  reportEditCutoff,
  reportRetentionCutoff,
  REPORT_EDIT_WINDOW_DAYS,
  REPORT_RETENTION_DAYS
} from '../edit-policy.js';

test('calendar selection and editing are limited to today plus five prior calendar days', () => {
  const today = 20_000;
  assert.equal(REPORT_EDIT_WINDOW_DAYS, 5);
  assert.equal(reportEditCutoff(today), today - 5);
  assert.equal(canEditReportDay(today, today), true);
  assert.equal(canEditReportDay(today - 5, today), true);
  assert.equal(canEditReportDay(today - 6, today), false);
  assert.equal(canEditReportDay(today + 1, today), false);
});

test('the five-day selection window is separate from 30-day data retention', () => {
  const today = 20_000;
  assert.equal(REPORT_RETENTION_DAYS, 30);
  assert.equal(reportRetentionCutoff(today), today - 29);
  assert.ok(reportEditCutoff(today) > reportRetentionCutoff(today));
});

test('selection cutoff remains correct across month and year boundaries', () => {
  const dayAfterBoundary = 10_000;
  for (let offset = 0; offset <= 5; offset++) {
    assert.equal(canEditReportDay(dayAfterBoundary - offset, dayAfterBoundary), true);
  }
  assert.equal(canEditReportDay(dayAfterBoundary - 6, dayAfterBoundary), false);
});

test('calendar UI uses the edit cutoff while database cleanup uses retention cutoff', async () => {
  const app = await readFile(new URL('../app.js', import.meta.url), 'utf8');
  assert.match(app, /cutoff:\s*reportEditCutoff\(today\)/);
  assert.match(app, /state\.cutoff\s*=\s*reportEditCutoff\(state\.today\)/);
  assert.match(app, /deleteOldEntries\(reportRetentionCutoff\(state\.today\)\)/);
});

test('invalid and fractional epoch days are never editable', () => {
  assert.equal(canEditReportDay(Number.NaN, 20_000), false);
  assert.equal(canEditReportDay(19_999.5, 20_000), false);
});
""",
        encoding="utf-8",
    )

    sw = sw_path.read_text(encoding="utf-8")
    cache_match = re.search(r"gaam-pwa-shell-v(\d+)", sw)
    if cache_match is None:
        raise SystemExit("Could not locate the PWA shell cache version")
    next_cache = f"gaam-pwa-shell-v{int(cache_match.group(1)) + 1}"
    sw = re.sub(r"gaam-pwa-shell-v\d+", next_cache, sw)
    sw_path.write_text(sw, encoding="utf-8")

    updated_cache_tests = 0
    for test_file in (web / "tests").glob("*.test.js"):
        test_text = test_file.read_text(encoding="utf-8")
        updated, count = re.subn(r"gaam-pwa-shell-v\d+", next_cache, test_text)
        if count:
            test_file.write_text(updated, encoding="utf-8")
            updated_cache_tests += 1
    if updated_cache_tests == 0:
        raise SystemExit("No PWA tests were updated to the new shell cache version")

    smoke = browser_test.read_text(encoding="utf-8")
    calendar_anchor = "  await page.waitForSelector('.calendar-card');\n"
    calendar_assertions = """  await page.waitForSelector('.calendar-card');
  const todayCalendarButton = page.locator('.calendar-day.is-today');
  assert.equal(await todayCalendarButton.count(), 1, 'calendar exposes exactly one today marker');
  const todayCalendarEpoch = Number(await todayCalendarButton.getAttribute('data-day'));
  const calendarButtons = page.locator('.calendar-day[data-day]');
  for (let index = 0; index < await calendarButtons.count(); index++) {
    const button = calendarButtons.nth(index);
    const day = Number(await button.getAttribute('data-day'));
    assert.equal(await button.isDisabled(), day < todayCalendarEpoch - 5 || day > todayCalendarEpoch, 'only today and the five previous dates are selectable');
  }
"""
    if "todayCalendarEpoch" not in smoke:
        if calendar_anchor not in smoke:
            raise SystemExit("Could not find the PWA browser calendar test insertion point")
        smoke = smoke.replace(calendar_anchor, calendar_assertions, 1)
        browser_test.write_text(smoke, encoding="utf-8")

    print(f"PWA calendar selection is limited to 6 days; local cleanup retains 30 days; browser test verifies selectable dates; shell cache set to {next_cache}.")


def main() -> None:
    if len(sys.argv) != 3:
        raise SystemExit("usage: apply_report_calendar_window.py <android|pwa> <project-directory>")
    mode = sys.argv[1]
    root = Path(sys.argv[2]).resolve()
    if mode == "android":
        apply_android(root)
    elif mode == "pwa":
        apply_pwa(root)
    else:
        raise SystemExit("mode must be android or pwa")


if __name__ == "__main__":
    main()
, gradle)
        gradle = gradle[:name_match.start(2)] + "1.0.7" + gradle[name_match.end(2):]
    elif (code, name) != (8, "1.0.7"):
        raise SystemExit(f"Unexpected Android release version ({name}, code {code}); refusing unsafe version overwrite.")
    gradle_path.write_text(gradle, encoding="utf-8")
    print("Android release version bumped to 1.0.7 (versionCode 8); package ID and signing are unchanged.")
    print("Android calendar selection is limited to 6 days; local cleanup retains 30 days.")


def apply_pwa(web: Path) -> None:
    app_path = web / "app.js"
    policy_path = web / "edit-policy.js"
    test_path = web / "tests/edit-policy.test.js"
    sw_path = web / "sw.js"
    palette_test = web / "tests/palette-contract.test.js"
    accessibility_test = web / "tests/accessibility-font.test.js"
    browser_test = web / "tests/browser-smoke.mjs"

    for path in (app_path, policy_path, test_path, sw_path, palette_test, accessibility_test, browser_test):
        if not path.is_file():
            raise SystemExit(f"Required PWA file is missing: {path}")

    app = app_path.read_text(encoding="utf-8")
    app = replace_once(
        app,
        "import { canEditReportDay } from './edit-policy.js';",
        "import { canEditReportDay, reportEditCutoff, reportRetentionCutoff } from './edit-policy.js';",
        "PWA policy imports",
    )
    app = replace_once(
        app,
        "  cutoff: today - 29,",
        "  cutoff: reportEditCutoff(today),",
        "PWA initial calendar cutoff",
    )
    app = replace_once(
        app,
        "  state.cutoff = state.today - 29;",
        "  state.cutoff = reportEditCutoff(state.today);",
        "PWA refreshed calendar cutoff",
    )
    app = replace_once(
        app,
        "  await deleteOldEntries(state.cutoff);",
        "  await deleteOldEntries(reportRetentionCutoff(state.today));",
        "PWA data retention",
    )
    if "cutoff: today - 29" in app or "state.cutoff = state.today - 29" in app:
        raise SystemExit("PWA calendar still contains the 30-day selection cutoff")
    app_path.write_text(app, encoding="utf-8")

    policy_path.write_text(
        """export const REPORT_EDIT_WINDOW_DAYS = 5;
export const REPORT_RETENTION_DAYS = 30;

/**
 * The calendar only permits selecting today and the five preceding local days.
 * Epoch-day values keep the boundary correct across Jalali/Gregorian month/year changes.
 */
export function reportEditCutoff(todayEpochDay) {
  const today = Number(todayEpochDay);
  if (!Number.isSafeInteger(today)) throw new TypeError('todayEpochDay must be an integer');
  return today - REPORT_EDIT_WINDOW_DAYS;
}

/** Keep old local records for 30 days, independently of the shorter calendar window. */
export function reportRetentionCutoff(todayEpochDay) {
  const today = Number(todayEpochDay);
  if (!Number.isSafeInteger(today)) throw new TypeError('todayEpochDay must be an integer');
  return today - (REPORT_RETENTION_DAYS - 1);
}

export function canEditReportDay(reportEpochDay, todayEpochDay) {
  const reportDay = Number(reportEpochDay);
  const today = Number(todayEpochDay);
  if (!Number.isSafeInteger(reportDay) || !Number.isSafeInteger(today)) return false;
  return reportDay >= reportEditCutoff(today) && reportDay <= today;
}
""",
        encoding="utf-8",
    )

    test_path.write_text(
        """import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import {
  canEditReportDay,
  reportEditCutoff,
  reportRetentionCutoff,
  REPORT_EDIT_WINDOW_DAYS,
  REPORT_RETENTION_DAYS
} from '../edit-policy.js';

test('calendar selection and editing are limited to today plus five prior calendar days', () => {
  const today = 20_000;
  assert.equal(REPORT_EDIT_WINDOW_DAYS, 5);
  assert.equal(reportEditCutoff(today), today - 5);
  assert.equal(canEditReportDay(today, today), true);
  assert.equal(canEditReportDay(today - 5, today), true);
  assert.equal(canEditReportDay(today - 6, today), false);
  assert.equal(canEditReportDay(today + 1, today), false);
});

test('the five-day selection window is separate from 30-day data retention', () => {
  const today = 20_000;
  assert.equal(REPORT_RETENTION_DAYS, 30);
  assert.equal(reportRetentionCutoff(today), today - 29);
  assert.ok(reportEditCutoff(today) > reportRetentionCutoff(today));
});

test('selection cutoff remains correct across month and year boundaries', () => {
  const dayAfterBoundary = 10_000;
  for (let offset = 0; offset <= 5; offset++) {
    assert.equal(canEditReportDay(dayAfterBoundary - offset, dayAfterBoundary), true);
  }
  assert.equal(canEditReportDay(dayAfterBoundary - 6, dayAfterBoundary), false);
});

test('calendar UI uses the edit cutoff while database cleanup uses retention cutoff', async () => {
  const app = await readFile(new URL('../app.js', import.meta.url), 'utf8');
  assert.match(app, /cutoff:\s*reportEditCutoff\(today\)/);
  assert.match(app, /state\.cutoff\s*=\s*reportEditCutoff\(state\.today\)/);
  assert.match(app, /deleteOldEntries\(reportRetentionCutoff\(state\.today\)\)/);
});

test('invalid and fractional epoch days are never editable', () => {
  assert.equal(canEditReportDay(Number.NaN, 20_000), false);
  assert.equal(canEditReportDay(19_999.5, 20_000), false);
});
""",
        encoding="utf-8",
    )

    sw = sw_path.read_text(encoding="utf-8")
    cache_match = re.search(r"gaam-pwa-shell-v(\d+)", sw)
    if cache_match is None:
        raise SystemExit("Could not locate the PWA shell cache version")
    next_cache = f"gaam-pwa-shell-v{int(cache_match.group(1)) + 1}"
    sw = re.sub(r"gaam-pwa-shell-v\d+", next_cache, sw)
    sw_path.write_text(sw, encoding="utf-8")

    updated_cache_tests = 0
    for test_file in (web / "tests").glob("*.test.js"):
        test_text = test_file.read_text(encoding="utf-8")
        updated, count = re.subn(r"gaam-pwa-shell-v\d+", next_cache, test_text)
        if count:
            test_file.write_text(updated, encoding="utf-8")
            updated_cache_tests += 1
    if updated_cache_tests == 0:
        raise SystemExit("No PWA tests were updated to the new shell cache version")

    smoke = browser_test.read_text(encoding="utf-8")
    calendar_anchor = "  await page.waitForSelector('.calendar-card');\n"
    calendar_assertions = """  await page.waitForSelector('.calendar-card');
  const todayCalendarButton = page.locator('.calendar-day.is-today');
  assert.equal(await todayCalendarButton.count(), 1, 'calendar exposes exactly one today marker');
  const todayCalendarEpoch = Number(await todayCalendarButton.getAttribute('data-day'));
  const calendarButtons = page.locator('.calendar-day[data-day]');
  for (let index = 0; index < await calendarButtons.count(); index++) {
    const button = calendarButtons.nth(index);
    const day = Number(await button.getAttribute('data-day'));
    assert.equal(await button.isDisabled(), day < todayCalendarEpoch - 5 || day > todayCalendarEpoch, 'only today and the five previous dates are selectable');
  }
"""
    if "todayCalendarEpoch" not in smoke:
        if calendar_anchor not in smoke:
            raise SystemExit("Could not find the PWA browser calendar test insertion point")
        smoke = smoke.replace(calendar_anchor, calendar_assertions, 1)
        browser_test.write_text(smoke, encoding="utf-8")

    print(f"PWA calendar selection is limited to 6 days; local cleanup retains 30 days; browser test verifies selectable dates; shell cache set to {next_cache}.")


def main() -> None:
    if len(sys.argv) != 3:
        raise SystemExit("usage: apply_report_calendar_window.py <android|pwa> <project-directory>")
    mode = sys.argv[1]
    root = Path(sys.argv[2]).resolve()
    if mode == "android":
        apply_android(root)
    elif mode == "pwa":
        apply_pwa(root)
    else:
        raise SystemExit("mode must be android or pwa")


if __name__ == "__main__":
    main()
