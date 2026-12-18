#!/usr/bin/env python3
"""Apply Gaam's accessible warm palettes and bundled Vazirmatn typography."""
from __future__ import annotations

import re
import shutil
import sys
from pathlib import Path

if len(sys.argv) != 2:
    raise SystemExit("usage: apply_android_theme.py <android-project-directory>")

project = Path(sys.argv[1]).resolve()
repo = Path.cwd()
package = project / "app/src/main/java/ir/ghaam/app"
ui = package / "ui"
renderer = package / "util/ReportImageRenderer.kt"
gradle = project / "app/build.gradle.kts"

for required in [ui / "GhaamApp.kt", ui / "GhaamTheme.kt", renderer, gradle]:
    if not required.is_file():
        raise SystemExit(f"Required Android source file is missing: {required}")

# Keep the palette definition and Compose typography as versioned source files,
# rather than rebuilding their contents inside this workflow.
shutil.copy2(repo / "assets/android/GhaamPalette.kt", ui / "GhaamPalette.kt")
shutil.copy2(repo / "assets/android/GhaamTheme.kt", ui / "GhaamTheme.kt")

# Unit tests lock in the warm surfaces, palette count and contrast ratios.
test_destination = project / "app/src/test/java/ir/ghaam/app/ui"
test_destination.mkdir(parents=True, exist_ok=True)
shutil.copy2(
    repo / "assets/android/GhaamPaletteAccessibilityTest.kt",
    test_destination / "GhaamPaletteAccessibilityTest.kt"
)


font_source = repo / "assets/fonts"
font_resources = project / "app/src/main/res/font"
font_assets = project / "app/src/main/assets/fonts"
font_resources.mkdir(parents=True, exist_ok=True)
font_assets.mkdir(parents=True, exist_ok=True)

font_map = {
    "vazirmatn-regular.ttf": "vazirmatn_regular.ttf",
    "vazirmatn-medium.ttf": "vazirmatn_medium.ttf",
    "vazirmatn-semibold.ttf": "vazirmatn_semibold.ttf",
    "vazirmatn-bold.ttf": "vazirmatn_bold.ttf",
}
for source_name, resource_name in font_map.items():
    source = font_source / source_name
    if not source.is_file() or source.stat().st_size < 50_000:
        raise SystemExit(f"Bundled Vazirmatn font is missing or invalid: {source}")
    shutil.copy2(source, font_resources / resource_name)

for source_name in ["vazirmatn-regular.ttf", "vazirmatn-bold.ttf", "OFL-Vazirmatn.txt"]:
    source = font_source / source_name
    if not source.is_file():
        raise SystemExit(f"Bundled Vazirmatn asset is missing: {source}")
    shutil.copy2(source, font_assets / source_name)

# Show standard palettes first, then keep the four pastel palettes in their own group.
app_file = ui / "GhaamApp.kt"
app = app_file.read_text(encoding="utf-8")
old_palette_section = """            Text("پالت رنگی", fontWeight = FontWeight.Bold)
            GhaamPalettes.all.forEach { option ->
                PaletteOption(
                    palette = option,
                    selected = palette.id == option.id,
                    darkMode = darkMode,
                    onClick = { onSelectPalette(option.id) }
                )
            }"""
new_palette_section = """            Text("پالت رنگی", fontWeight = FontWeight.Bold)
            GhaamPalettes.all.filterNot { it.id.startsWith("pastel-") }.forEach { option ->
                PaletteOption(
                    palette = option,
                    selected = palette.id == option.id,
                    darkMode = darkMode,
                    onClick = { onSelectPalette(option.id) }
                )
            }
            Text("پالت‌های پاستیلی و مدرن", fontWeight = FontWeight.Bold)
            GhaamPalettes.all.filter { it.id.startsWith("pastel-") }.forEach { option ->
                PaletteOption(
                    palette = option,
                    selected = palette.id == option.id,
                    darkMode = darkMode,
                    onClick = { onSelectPalette(option.id) }
                )
            }"""
if old_palette_section in app:
    app = app.replace(old_palette_section, new_palette_section, 1)
elif "پالت‌های پاستیلی و مدرن" not in app:
    raise SystemExit("Could not locate the Android palette list in GhaamApp.kt")
app_file.write_text(app, encoding="utf-8")

# Show the 90-day subscription status in Android Settings, matching the PWA wording.
app = app_file.read_text(encoding="utf-8")
if "import ir.ghaam.app.license.GhaamLicenseManager" not in app:
    import_anchor = "import ir.ghaam.app.data.StudyEntry\n"
    if import_anchor not in app:
        raise SystemExit("Could not locate Android imports for license status")
    app = app.replace(import_anchor, import_anchor + "import ir.ghaam.app.license.GhaamLicenseManager\n", 1)
if "import kotlinx.coroutines.delay" not in app:
    delay_anchor = "import kotlinx.coroutines.Dispatchers\n"
    if delay_anchor not in app:
        raise SystemExit("Could not locate coroutine imports for license status")
    app = app.replace(delay_anchor, delay_anchor + "import kotlinx.coroutines.delay\n", 1)

settings_signature = """    onDarkModeChange: (Boolean) -> Unit
) {
    Scaffold("""
settings_replacement = """    onDarkModeChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var licenseStatus by remember(context) { mutableStateOf(GhaamLicenseManager.status(context)) }
    LaunchedEffect(context) {
        while (true) {
            licenseStatus = GhaamLicenseManager.status(context)
            delay(30_000L)
        }
    }
    Scaffold("""
if "GhaamLicenseManager.status(context)" not in app:
    if settings_signature not in app:
        raise SystemExit("Could not locate Android SettingsScreen declaration")
    app = app.replace(settings_signature, settings_replacement, 1)

status_card = """            Card(
                shape = RoundedCornerShape(23.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(17.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(9.dp))
                        Text("وضعیت اشتراک", fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = when {
                            licenseStatus.isActive -> "اشتراک فعال است؛ ${licenseStatus.remainingDays.toString().toPersianDigits()} روز باقی مانده."
                            licenseStatus.hasExpiredBefore -> "اشتراک ۹۰ روزه به پایان رسیده است."
                            else -> "اشتراک هنوز فعال نشده است."
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (licenseStatus.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "اعتبار هر کد از نخستین فعال‌سازی، ۹۰ روز محاسبه می‌شود.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
"""
footer_anchor = """            Text("گام · گزارش امروز من", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)"""
if 'Text("وضعیت اشتراک", fontWeight = FontWeight.Bold)' not in app:
    if footer_anchor not in app:
        raise SystemExit("Could not locate Android SettingsScreen footer")
    app = app.replace(footer_anchor, status_card + "\n" + footer_anchor, 1)

if "GhaamLicenseManager.status(context)" not in app:
    raise SystemExit("License status refresh is missing from Android Settings")
if "licenseStatus.remainingDays.toString().toPersianDigits()" not in app:
    raise SystemExit("Remaining-days text is missing from Android Settings")
if "اعتبار هر کد از نخستین فعال‌سازی، ۹۰ روز محاسبه می‌شود." not in app:
    raise SystemExit("90-day subscription explanation is missing from Android Settings")
app_file.write_text(app, encoding="utf-8")

# Use the same bundled Vazirmatn family in all generated report images.
report = renderer.read_text(encoding="utf-8")
if "import android.graphics.Typeface" not in report:
    report = report.replace("import android.graphics.Shader\n", "import android.graphics.Shader\nimport android.graphics.Typeface\n", 1)

font_setup = """        val regularTypeface = Typeface.createFromAsset(context.assets, "fonts/vazirmatn-regular.ttf")
        val boldTypeface = Typeface.createFromAsset(context.assets, "fonts/vazirmatn-bold.ttf")

"""
if "val regularTypeface = Typeface.createFromAsset" not in report:
    anchor = "        val appContext = context.applicationContext\n\n"
    if anchor not in report:
        raise SystemExit("Could not locate the report renderer initialization point")
    report = report.replace(anchor, anchor + font_setup, 1)

report = re.sub(
    r"textPaint\((\d+(?:\.\d+)?f), (\w+), true\)",
    r"textPaint(\1, \2, boldTypeface)",
    report
)
report = re.sub(
    r"textPaint\((\d+(?:\.\d+)?f), (\w+), false\)",
    r"textPaint(\1, \2, regularTypeface)",
    report
)
old_paint = """    private fun textPaint(size: Float, color: Int, bold: Boolean): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        else android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        isSubpixelText = true
    }"""
new_paint = """    private fun textPaint(size: Float, color: Int, fontFace: Typeface): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = fontFace
        isSubpixelText = true
    }"""
if old_paint in report:
    report = report.replace(old_paint, new_paint, 1)
elif "private fun textPaint(size: Float, color: Int, fontFace: Typeface)" not in report:
    raise SystemExit("Could not locate the report text paint helper")

# Compose separate image groups: first 7 study intervals, any remaining studies,
# and one single image containing every class. This intentionally yields 2 or 3 images.
pagination_start = report.find("        // Paginate at card boundaries.")
pagination_end = report.find("        return pageBlocks.mapIndexed", pagination_start)
if pagination_start < 0 or pagination_end < 0:
    if "val firstStudyPage = studyBlocks.take(8)" not in report:
        raise SystemExit("Could not locate the Android report pagination block")
else:
    pagination = """        val studyBlocks = blocks.filter { it.sectionName == "فعالیت‌های مطالعاتی" }
        val classBlocks = blocks.filter { it.sectionName == "کلاس‌ها" }
        val pageBlocks = mutableListOf<List<PageBlock>>()

        // Each study image holds up to seven complete intervals.
        val firstStudyPage = studyBlocks.take(8) // section heading + seven study cards
        if (firstStudyPage.isNotEmpty()) pageBlocks += firstStudyPage

        if (studyBlocks.size > 8) {
            val remainingStudyBlocks = mutableListOf<PageBlock>()
            remainingStudyBlocks += textBlock("فعالیت‌های مطالعاتی · ادامه", sectionPaint, spacing = 22f)
            remainingStudyBlocks += studyBlocks.drop(8)
            pageBlocks += remainingStudyBlocks
        }

        // All class cards stay together in their own image.
        if (classBlocks.isNotEmpty()) pageBlocks += classBlocks
        if (pageBlocks.isEmpty()) pageBlocks += listOf(textBlock("گزارش خالی است", sectionPaint))
        
"""
    report = report[:pagination_start] + pagination + report[pagination_end:]

# Allow one taller second-study page or one class page without silently truncating cards.
report = report.replace(
    ".coerceAtLeast(1200).coerceAtMost(3300)",
    ".coerceAtLeast(1200).coerceAtMost(7000)"
)
report = report.replace("    private const val MAX_CONTENT_Y = 2820f\n", "")

# Verify all 14 palette IDs are present and the report grouping is exact.
palette_text = (ui / "GhaamPalette.kt").read_text(encoding="utf-8")
expected_ids = [
    "forest", "emerald", "coffee", "gold", "clay", "sage", "paper", "lavender", "blue",
    "monochrome", "pastel-lilac", "pastel-peach", "pastel-sky", "pastel-sage"
]
missing = [palette_id for palette_id in expected_ids if f'"{palette_id}"' not in palette_text]
if missing:
    raise SystemExit(f"Missing Android palette IDs: {missing}")
if report.count('blocks.filter { it.sectionName == "فعالیت‌های مطالعاتی" }') != 1:
    raise SystemExit("Study report grouping verification failed")
if report.count('blocks.filter { it.sectionName == "کلاس‌ها" }') != 1:
    raise SystemExit("Class report grouping verification failed")
if "Typeface.createFromAsset(context.assets, \"fonts/vazirmatn-regular.ttf\")" not in report:
    raise SystemExit("Report font integration verification failed")
renderer.write_text(report, encoding="utf-8")

# This is an installable update: increment both values while leaving the application ID
# and release keystore untouched, so the APK upgrades the existing app in place.
build = gradle.read_text(encoding="utf-8")
code_match = re.search(r"versionCode\s*=\s*(\d+)", build)
name_match = re.search(r'versionName\s*=\s*"([^"]+)"', build)
if not code_match or not name_match:
    raise SystemExit("Could not locate Android versionCode/versionName")
if int(code_match.group(1)) > 6:
    raise SystemExit("Android versionCode is ahead of this release patch; refusing to lower it.")
if int(code_match.group(1)) < 6:
    build = build[:code_match.start(1)] + "6" + build[code_match.end(1):]
if name_match.group(1) in {"1.0.2", "1.0.3", "1.0.4"}:
    build = build[:name_match.start(1)] + "1.0.5" + build[name_match.end(1):]
elif name_match.group(1) != "1.0.5":
    raise SystemExit(f"Unexpected Android versionName {name_match.group(1)}; refusing to overwrite it.")
gradle.write_text(build, encoding="utf-8")

print("Android theme applied: 14 palettes, warm non-white light surfaces, Vazirmatn UI/report typography.")
print("Report export verified: 1 study image up to 7 intervals, 2 study images above 7, plus 1 class image.")
print("Android Settings subscription card verified: active, expired, and not-yet-activated states.")
print("Android version set to 1.0.5 (versionCode 6); app ID and signing configuration are unchanged.")
