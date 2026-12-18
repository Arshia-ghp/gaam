#!/usr/bin/env python3
"""Add matte monochrome and modern pastel palettes to the Gaam PWA."""
from pathlib import Path
import sys

web = Path(sys.argv[1] if len(sys.argv) > 1 else "web")
app_path, css_path, sw_path = web / "app.js", web / "styles.css", web / "sw.js"
app = app_path.read_text(encoding="utf-8")
bt = chr(96)

if "id: 'monochrome'" not in app:
    marker = "  { id: 'blue', name: 'آبی مه‌آلود', dark: ['#13232E','#1D3544','#2A4A5C','#79ADC0','#D5AD73','#F0F6F8','#B7CBD2'], light: ['#EFF5F7','#FAFCFD','#E0EBEF','#3F7182','#A77D47','#243942','#667E87'], samples: ['#13232E','#79ADC0','#D5AD73','#E0EBEF'] }\n];"
    additions = """  { id: 'blue', name: 'آبی مه‌آلود', dark: ['#13232E','#1D3544','#2A4A5C','#79ADC0','#D5AD73','#F0F6F8','#B7CBD2'], light: ['#EFF5F7','#FAFCFD','#E0EBEF','#3F7182','#A77D47','#243942','#667E87'], samples: ['#13232E','#79ADC0','#D5AD73','#E0EBEF'] },
  { id: 'monochrome', name: 'سیاه‌وسفید مات', dark: ['#111214','#1B1C1F','#25272B','#E5E7EB','#BFC3CA','#F5F5F4','#B7BBC2'], light: ['#F5F5F3','#FFFFFF','#E9E9E6','#363A40','#777D86','#202226','#5F646C'], samples: ['#111214','#25272B','#BFC3CA','#F5F5F3'] },
  { id: 'pastel-lilac', group: 'pastel', name: 'یاسی و نعنایی', dark: ['#211D2B','#2B2638','#383246','#D0B8F0','#A9DCCB','#F5F0FA','#C8BDCE'], light: ['#F6F1FB','#FFFCFF','#EDE5F5','#795C9F','#4B917E','#30283A','#6C6177'], samples: ['#D0B8F0','#A9DCCB','#EDE5F5','#4B917E'] },
  { id: 'pastel-peach', group: 'pastel', name: 'هلویی و رز', dark: ['#2B2023','#392A2E','#4B363B','#F0B9B2','#EDC99F','#FFF3F0','#D9C3C3'], light: ['#FFF4F1','#FFFBF9','#F4E5E1','#A65364','#A87748','#35272A','#766164'], samples: ['#F0B9B2','#EDC99F','#F4E5E1','#A65364'] },
  { id: 'pastel-sky', group: 'pastel', name: 'آبی آسمانی', dark: ['#19252E','#223641','#2D4756','#A7D8EA','#CDBCEB','#F0F8FB','#BBD0D7'], light: ['#F0F8FC','#FCFEFF','#E3F0F6','#397B96','#806AA9','#243640','#536B76'], samples: ['#A7D8EA','#CDBCEB','#E3F0F6','#397B96'] },
  { id: 'pastel-sage', group: 'pastel', name: 'مریم‌گلی و لیمویی', dark: ['#202A22','#2C3A30','#3A4B3D','#BBDDB6','#E8D59A','#F4F8EF','#C1CEBF'], light: ['#F3F7F0','#FCFDF9','#E4EDE2','#557D60','#94783B','#2D3A31','#596D5D'], samples: ['#BBDDB6','#E8D59A','#E4EDE2','#557D60'] }
];"""
    if marker not in app:
        raise SystemExit("Could not find the known palette insertion point in app.js")
    app = app.replace(marker, additions, 1)

if "function paletteOption(p)" not in app:
    start = app.index("function settingsScreen() {")
    end = app.index("\nfunction render()", start)
    new_functions = """function paletteOption(p) {
  return \x60<button class="palette-option $\u007bp.id === state.paletteId ? 'selected' : ''}" data-palette="$\u007bp.id}"><span class="palette-copy"><strong>$\u007bp.name}</strong><small>$\u007bstate.darkMode ? 'نسخهٔ تاریک' : 'نسخهٔ روشن'}</small></span><span class="swatches">$\u007bp.samples.map(c => \x60<i style="background:$\u007bc}"></i>\x60).join('')}</span>$\u007bp.id === state.paletteId ? '<span class="palette-check">✓</span>' : ''}</button>\x60;
}

function settingsScreen() {
  const status = getLicenseStatus();
  const standardPalettes = PALETTES.filter(p => p.group !== 'pastel');
  const pastelPalettes = PALETTES.filter(p => p.group === 'pastel');
  return \x60<div class="page-content settings-page">
    <div class="settings-intro"><span class="large-setting-icon">◈</span><div><h1>شخصی‌سازی گام</h1><p>ظاهر گام را مطابق سلیقه‌ات انتخاب کن. تغییر تم روی گزارش‌های ذخیره‌شده اثری ندارد.</p></div></div>
    <section class="settings-section"><h2>حالت نمایش</h2><div class="segmented-control">
      <button class="$\u007b!state.darkMode ? 'selected' : ''}" data-theme-mode="light">روشن</button><button class="$\u007bstate.darkMode ? 'selected' : ''}" data-theme-mode="dark">تاریک</button>
    </div></section>
    <section class="settings-section"><h2>پالت رنگی</h2><div class="palette-list">$\u007bstandardPalettes.map(paletteOption).join('')}<div class="palette-group-heading"><strong>پالت‌های پاستیلی و مدرن</strong><small>رنگ‌های ملایم با کنتراست مناسب</small></div>$\u007bpastelPalettes.map(paletteOption).join('')}</div></section>
    <section class="settings-section license-status-card"><h2>وضعیت اشتراک</h2><p>$\u007bstatus.isActive ? \x60اشتراک فعال است؛ $\u007btoPersianDigits(status.remainingDays)} روز باقی مانده.\x60 : status.hasExpiredBefore ? 'اشتراک شما به پایان رسیده است.' : 'اشتراک فعال نشده است.'}</p><small>اعتبار هر کد از نخستین فعال‌سازی، ۹۰ روز محاسبه می‌شود.</small></section>
    <footer class="settings-footer">گام · گزارش امروز من</footer>
  </div>\x60;
}
"""
    # Python interprets escaped delimiters/braces into the JS template-literal syntax.
    app = app[:start] + new_functions + app[end:]
app_path.write_text(app, encoding="utf-8")

css = css_path.read_text(encoding="utf-8")
marker = ".palette-list { display: flex; flex-direction: column; gap: 8px; }"
if ".palette-group-heading" not in css:
    if marker not in css:
        raise SystemExit("Could not find palette-list CSS rule")
    css = css.replace(marker, marker + "\n.palette-group-heading { display: flex; flex-direction: column; gap: 3px; padding: 10px 3px 2px; margin-top: 5px; }\n.palette-group-heading strong { font-size: 12px; }\n.palette-group-heading small { color: var(--muted); font-size: 10px; }", 1)
css_path.write_text(css, encoding="utf-8")

sw = sw_path.read_text(encoding="utf-8")
if "gaam-pwa-shell-v4" in sw:
    sw = sw.replace("gaam-pwa-shell-v4", "gaam-pwa-shell-v5", 1)
elif "gaam-pwa-shell-v5" not in sw:
    raise SystemExit("Unexpected service worker cache version")
sw_path.write_text(sw, encoding="utf-8")

readme_path = web / "README-FA.md"
if readme_path.exists():
    readme = readme_path.read_text(encoding="utf-8")
    readme = readme.replace("- ۹ پالت رنگی و حالت روشن/تاریک مطابق رنگ‌های نسخهٔ اندروید.", "- ۱۴ پالت رنگی شامل سیاه‌وسفید مات و چهار پالت پاستیلی مدرن، به‌همراه حالت روشن/تاریک؛ انتخاب کاربر در همان مرورگر ذخیره می‌شود.")
    readme_path.write_text(readme, encoding="utf-8")

test_dir = web / "tests"
test_dir.mkdir(exist_ok=True)
(test_dir / "palette-contract.test.js").write_text("""import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';

const app = await readFile(new URL('../app.js', import.meta.url), 'utf8');
const css = await readFile(new URL('../styles.css', import.meta.url), 'utf8');
const ids = ['forest', 'emerald', 'coffee', 'gold', 'clay', 'sage', 'paper', 'lavender', 'blue', 'monochrome', 'pastel-lilac', 'pastel-peach', 'pastel-sky', 'pastel-sage'];

test('exposes all 14 named palettes in settings', () => {
  for (const id of ids) assert.match(app, new RegExp("id: ['\\\"]" + id + "['\\\"]"));
  assert.match(app, /پالت‌های پاستیلی و مدرن/);
});

test('matte monochrome dark theme uses near-black surfaces and off-white text', () => {
  assert.match(app, /id: 'monochrome'.*dark: \\['#111214','#1B1C1F','#25272B'/);
  assert.match(app, /id: 'monochrome'.*'#F5F5F4','#B7BBC2'/);
});

test('pastel themes provide both dark and light variants', () => {
  for (const id of ids.filter(value => value.startsWith('pastel-'))) {
    const start = app.indexOf("id: '" + id + "'");
    const end = app.indexOf(' },', start);
    const block = app.slice(start, end);
    assert.match(block, /dark: \\[/);
    assert.match(block, /light: \\[/);
  }
});

test('palette group heading has dedicated styling', () => {
  assert.match(css, /\\.palette-group-heading/);
});

test('service worker shell cache is versioned for client refresh', async () => {
  const sw = await readFile(new URL('../sw.js', import.meta.url), 'utf8');
  assert.match(sw, /gaam-pwa-shell-v5/);
});
""", encoding="utf-8")

browser_test = test_dir / "browser-smoke.mjs"
if browser_test.exists():
    smoke = browser_test.read_text(encoding="utf-8")
    marker = "  assert.ok(logoOccupancy >= 0.65, " + bt + "logo should fill its icon area; got " + "$" + "{logoOccupancy}" + bt + ");"
    if "const paletteIds =" not in smoke:
        if marker not in smoke:
            raise SystemExit("Could not find browser logo smoke-test insertion point")
        addition = marker + """

  const paletteIds = ['forest', 'emerald', 'coffee', 'gold', 'clay', 'sage', 'paper', 'lavender', 'blue', 'monochrome', 'pastel-lilac', 'pastel-peach', 'pastel-sky', 'pastel-sage'];
  await page.locator('[data-action="settings"]').click();
  assert.equal(await page.locator('[data-palette]').count(), paletteIds.length, 'all 14 palettes should be visible');
  for (const mode of ['dark', 'light']) {
    await page.locator('[data-theme-mode="' + mode + '"]').click();
    for (const id of paletteIds) {
      await page.locator('[data-palette="' + id + '"]').click();
      const result = await page.evaluate(() => {
        const read = name => getComputedStyle(document.documentElement).getPropertyValue(name).trim();
        const values = ['--bg','--surface','--card','--primary','--accent','--text','--muted'].map(read);
        const valid = values.every(value => {
          const probe = document.createElement('span');
          probe.style.color = value;
          return Boolean(probe.style.color);
        });
        const luminance = color => {
          const channels = color.slice(1).match(/.{2}/g).map(part => parseInt(part, 16) / 255).map(value => value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4);
          return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2];
        };
        const ratio = (a, b) => {
          const pair = [luminance(a), luminance(b)].sort((x, y) => y - x);
          return (pair[0] + 0.05) / (pair[1] + 0.05);
        };
        const contrast = Math.min(ratio(read('--text'), read('--bg')), ratio(read('--muted'), read('--bg')), ratio(read('--text'), read('--card')), ratio(read('--muted'), read('--card')));
        return { valid, contrast };
      });
      assert.ok(result.valid, 'palette ' + id + ' (' + mode + ') must provide valid CSS colors');
      if (id === 'monochrome' || id.startsWith('pastel-')) assert.ok(result.contrast >= 4.5, 'palette ' + id + ' (' + mode + ') must keep text contrast at or above 4.5:1');
    }
  }
  await page.locator('[data-theme-mode="dark"]').click();
  await page.locator('[data-palette="monochrome"]').click();
  assert.equal(await page.evaluate(() => getComputedStyle(document.documentElement).getPropertyValue('--bg').trim()), '#111214');
  assert.equal(await page.evaluate(() => JSON.parse(localStorage.getItem('ghaam_preferences')).palette), 'monochrome');
  await page.locator('[data-action="back"]').click();
"""
        smoke = smoke.replace(marker, addition, 1)
        browser_test.write_text(smoke, encoding="utf-8")

print("Added matte monochrome and four pastel palettes; updated PWA cache and tests.")
