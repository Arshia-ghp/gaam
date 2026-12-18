#!/usr/bin/env python3
"""Apply warm light surfaces and bundled Vazirmatn typography to the Gaam PWA."""
from pathlib import Path
import re
import shutil
import sys

web = Path(sys.argv[1] if len(sys.argv) > 1 else "web").resolve()
repo = Path.cwd()
app_file = web / "app.js"
css_file = web / "styles.css"
sw_file = web / "sw.js"
tests_dir = web / "tests"
tests_dir.mkdir(exist_ok=True)

# Match the 14 Android palettes so the web and native clients stay visually consistent.
light_palettes = {
    "forest": ["#EDE8DD","#F5F1E7","#E3DCCC","#4B607D","#987344","#332F28","#615C54"],
    "emerald": ["#E9EFE8","#F3F6EF","#DBE6DD","#39705E","#927443","#28382F","#4F5D52"],
    "coffee": ["#EFE6DA","#F6F0E7","#E7DACB","#735038","#A77E4D","#34281F","#64564B"],
    "gold": ["#E9EDE1","#F2F4EA","#DCE4D4","#355F4B","#96713B","#29382F","#4F5D52"],
    "clay": ["#F1E7E5","#F8F0ED","#E8D8D8","#965B6B","#9A754E","#3A2B2B","#6A575B"],
    "sage": ["#E9E9DD","#F2F1E5","#DBE0D0","#526C5C","#94774D","#2D382F","#586458"],
    "paper": ["#E9E6DC","#F2EFE5","#DEDCD2","#526779","#94764D","#2B333A","#5A626A"],
    "lavender": ["#ECE5EE","#F4EFF5","#E3D9E9","#765F90","#956C78","#342A3C","#655B6C"],
    "blue": ["#E7EEF0","#F1F4F3","#D9E4E6","#3F7185","#826FA3","#293640","#4D6571"],
    "monochrome": ["#EAE9E4","#F1F0EA","#D9D8D1","#45484E","#77736B","#292A2D","#575960"],
    "pastel-lilac": ["#EEE9F2","#F5F1F7","#E4DCEB","#765F90","#518272","#332B3B","#655D6D"],
    "pastel-peach": ["#F0E6E1","#F7EFEA","#E8D9D1","#965A66","#9A754E","#3A2B2B","#6A575B"],
    "pastel-sky": ["#E5EDF0","#F0F4F3","#D7E3E7","#3F7185","#78669D","#293640","#4D6571"],
    "pastel-sage": ["#E7EAE0","#F1F2E9","#DCE2D4","#506E59","#89713E","#2D3A30","#536156"],
}
app = app_file.read_text(encoding="utf-8")
for palette_id, colors in light_palettes.items():
    # The palette IDs are unique and each palette has a single light array.
    pattern = re.compile(
        r"(\{\s*id:\s*['\"]" + re.escape(palette_id) +
        r"['\"][^\n]*?light:\s*)\[[^\]]+\]"
    )
    app, count = pattern.subn(lambda match: match.group(1) + "[" + ",".join("'" + c + "'" for c in colors) + "]", app, count=1)
    if count != 1:
        raise SystemExit(f"Could not update exactly one light palette for {palette_id}")
app_file.write_text(app, encoding="utf-8")

# Bundle Vazirmatn locally. Do not depend on a CDN or network font request at runtime.
font_source = repo / "assets/fonts"
font_destination = web / "assets/fonts"
font_destination.mkdir(parents=True, exist_ok=True)
font_files = [
    "vazirmatn-regular.ttf",
    "vazirmatn-medium.ttf",
    "vazirmatn-semibold.ttf",
    "vazirmatn-bold.ttf",
    "OFL-Vazirmatn.txt",
]
for name in font_files:
    src = font_source / name
    if not src.is_file() or (name.endswith(".ttf") and src.stat().st_size < 50_000):
        raise SystemExit(f"Missing or invalid bundled font asset: {src}")
    shutil.copy2(src, font_destination / name)

# Apply the same Vazirmatn typeface to generated report images, not only the page UI.
report_file = web / "report.js"
report = report_file.read_text(encoding="utf-8")
old_report_font = "const FONT = 'Tahoma, Arial, system-ui, sans-serif';"
new_report_font = """const FONT = '"Vazirmatn", Tahoma, Arial, system-ui, sans-serif';"""
if old_report_font in report:
    report = report.replace(old_report_font, new_report_font, 1)
elif new_report_font not in report:
    raise SystemExit("Could not locate report canvas font declaration")
font_load = """  if (document.fonts?.load) {
    await document.fonts.load('400 24px Vazirmatn');
    await document.fonts.load('700 35px Vazirmatn');
  }
"""
if "document.fonts.load('400 24px Vazirmatn')" not in report:
    render_anchor = "  const colors = resolveReportColors(palette, dark);"
    if render_anchor not in report:
        raise SystemExit("Could not locate report rendering initialization")
    report = report.replace(render_anchor, font_load + render_anchor, 1)
report_file.write_text(report, encoding="utf-8")

css = css_file.read_text(encoding="utf-8")
font_faces = """@font-face {
  font-family: "Vazirmatn";
  src: url("./assets/fonts/vazirmatn-regular.ttf") format("truetype");
  font-style: normal;
  font-weight: 400;
  font-display: swap;
}
@font-face {
  font-family: "Vazirmatn";
  src: url("./assets/fonts/vazirmatn-medium.ttf") format("truetype");
  font-style: normal;
  font-weight: 500;
  font-display: swap;
}
@font-face {
  font-family: "Vazirmatn";
  src: url("./assets/fonts/vazirmatn-semibold.ttf") format("truetype");
  font-style: normal;
  font-weight: 600;
  font-display: swap;
}
@font-face {
  font-family: "Vazirmatn";
  src: url("./assets/fonts/vazirmatn-bold.ttf") format("truetype");
  font-style: normal;
  font-weight: 700 900;
  font-display: swap;
}

"""
if '@font-face {\n  font-family: "Vazirmatn";' not in css:
    css = font_faces + css
css = css.replace("font-family: Tahoma, Arial, system-ui, sans-serif;", 'font-family: "Vazirmatn", Tahoma, Arial, system-ui, sans-serif;')
if 'font-family: "Vazirmatn"' not in css:
    raise SystemExit("Could not apply the bundled Vazirmatn font to CSS")
css_file.write_text(css, encoding="utf-8")

# Ensure offline installs cache the bundled font files and remove the old font cache.
sw = sw_file.read_text(encoding="utf-8")
sw = sw.replace("gaam-pwa-shell-v5", "gaam-pwa-shell-v7")
if "gaam-pwa-shell-v7" not in sw:
    raise SystemExit("Unexpected service worker cache version")
font_entries = [
    "  './assets/fonts/vazirmatn-regular.ttf',",
    "  './assets/fonts/vazirmatn-medium.ttf',",
    "  './assets/fonts/vazirmatn-semibold.ttf',",
    "  './assets/fonts/vazirmatn-bold.ttf',",
]
if "./assets/fonts/vazirmatn-regular.ttf" not in sw:
    anchor = "  './assets/ghaam-apple-touch-icon-180.png',"
    if anchor not in sw:
        raise SystemExit("Could not locate service-worker app-shell asset list")
    sw = sw.replace(anchor, anchor + "\n" + "\n".join(font_entries), 1)
sw_file.write_text(sw, encoding="utf-8")

# The palette step creates its own contract test before the cache gets a final version.
palette_contract = tests_dir / "palette-contract.test.js"
if palette_contract.exists():
    contract_text = palette_contract.read_text(encoding="utf-8").replace("gaam-pwa-shell-v5", "gaam-pwa-shell-v7")
    palette_contract.write_text(contract_text, encoding="utf-8")

# Automated checks for eye-comfort surfaces, WCAG contrast and offline font availability.
(tests_dir / "accessibility-font.test.js").write_text("""import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';

const app = await readFile(new URL('../app.js', import.meta.url), 'utf8');
const css = await readFile(new URL('../styles.css', import.meta.url), 'utf8');
const sw = await readFile(new URL('../sw.js', import.meta.url), 'utf8');
const report = await readFile(new URL('../report.js', import.meta.url), 'utf8');

function luminance(hex) {
  const channels = hex.slice(1).match(/.{2}/g).map(part => parseInt(part, 16) / 255);
  const linear = channels.map(value => value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4);
  return 0.2126 * linear[0] + 0.7152 * linear[1] + 0.0722 * linear[2];
}
function contrast(a, b) {
  const pair = [luminance(a), luminance(b)].sort((x, y) => y - x);
  return (pair[0] + 0.05) / (pair[1] + 0.05);
}

test('all 14 light palettes avoid pure white surfaces and preserve 4.5:1 text contrast', () => {
  const blocks = [...app.matchAll(/\\{\\s*id:\\s*['"]([^'"]+)['"][^\\n]*?light:\\s*\\[([^\\]]+)\\]/g)];
  assert.equal(blocks.length, 14);
  for (const [, id, raw] of blocks) {
    const colors = [...raw.matchAll(/['"](#[0-9A-Fa-f]{6})['"]/g)].map(match => match[1].toUpperCase());
    assert.equal(colors.length, 7, id + ' must expose seven light colors');
    const [background, surface, card, , , text, muted] = colors;
    for (const item of [background, surface, card]) assert.notEqual(item, '#FFFFFF', id + ' has a pure-white surface');
    for (const item of [background, surface, card]) {
      assert.ok(contrast(text, item) >= 4.5, id + ' primary text contrast is below 4.5:1');
      assert.ok(contrast(muted, item) >= 4.5, id + ' secondary text contrast is below 4.5:1');
    }
  }
});

test('report images use and preload the bundled Vazirmatn font', () => {
  assert.ok(report.includes('Vazirmatn", Tahoma, Arial, system-ui, sans-serif'));
  assert.ok(report.includes("document.fonts.load('400 24px Vazirmatn')"));
  assert.ok(report.includes("document.fonts.load('700 35px Vazirmatn')"));
});

test('Vazirmatn is bundled locally with regular and bold weights', () => {
  assert.match(css, /font-family:\\s*["']Vazirmatn["']/);
  assert.ok(css.includes('vazirmatn-regular.ttf'));
  assert.ok(css.includes('vazirmatn-bold.ttf'));
  assert.ok(sw.includes('gaam-pwa-shell-v7'));
  for (const name of ['regular','medium','semibold','bold']) {
    assert.ok(sw.includes('vazirmatn-' + name + '.ttf'));
  }
});
""", encoding="utf-8")

# Extend browser smoke test to assert all light-theme text pairs retain the contrast target
# and the browser really renders with the bundled family.
browser_test = tests_dir / "browser-smoke.mjs"
if browser_test.exists():
    smoke = browser_test.read_text(encoding="utf-8")
    smoke = smoke.replace(
        "if (id === 'monochrome' || id.startsWith('pastel-')) assert.ok(result.contrast >= 4.5, 'palette ' + id + ' (' + mode + ') must keep text contrast at or above 4.5:1');",
        "if (mode === 'light') assert.ok(result.contrast >= 4.5, 'palette ' + id + ' (' + mode + ') must keep text contrast at or above 4.5:1');"
    )
    marker = "  const paletteIds = ['forest',"
    if "const renderedFont = await page.evaluate" not in smoke and marker in smoke:
        smoke = smoke.replace(
            marker,
            """  const renderedFont = await page.evaluate(() => getComputedStyle(document.body).fontFamily);
  assert.match(renderedFont, /Vazirmatn/i, 'PWA should use its bundled Vazirmatn font');

""" + marker,
            1
        )
    browser_test.write_text(smoke, encoding="utf-8")

print("Applied warm non-white light palettes, locally bundled Vazirmatn, offline font cache and contrast tests.")
