#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.meterlens"
export PATH="$HOME/.maestro/bin:$PATH"
mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n maestro-artifacts/maestro-raw maestro-artifacts/debug

if ! command -v maestro >/dev/null 2>&1; then
  echo "Installing Maestro CLI..."
  curl -Ls "https://get.maestro.mobile.dev" | bash
fi
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK..."
adb install -r "$APK"

# Clear logcat buffer before E2E run for strict 0-crash assertion
adb logcat -c

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --test-output-dir maestro-artifacts/maestro-raw \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "::error::No .maestro/*.yaml flows found!"
  MAESTRO_EXIT=1
fi

# Collect all numbered button screenshots written by takeScreenshot across Maestro output locations
while IFS= read -r -d '' png; do
  cp -f "$png" "maestro-artifacts/buttons/$(basename "$png")"
done < <(find . maestro-artifacts/maestro-raw maestro-artifacts/debug "${HOME}/.maestro" \
  -maxdepth 6 -type f -name '[0-9][0-9]_*.png' ! -path './maestro-artifacts/buttons/*' ! -path './maestro-artifacts/i18n/*' -print0 2>/dev/null || true)

BUTTON_COUNT=$(find maestro-artifacts/buttons -maxdepth 1 -type f -name '*.png' | wc -l | tr -d ' ')
echo "Collected ${BUTTON_COUNT} button audit screenshot(s) into maestro-artifacts/buttons/."
if [ "${BUTTON_COUNT}" -eq 0 ]; then
  echo "::error::Zero button screenshots were collected from Maestro!"
  find maestro-artifacts "${HOME}/.maestro" -maxdepth 5 -type f 2>/dev/null | head -n 80 || true
  MAESTRO_EXIT=1
fi

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# Capture Maestro logcat and assert zero fatal crashes for our app package
adb logcat -d > maestro-artifacts/logcat.txt || true
CRASH_HITS=$(grep -E "FATAL EXCEPTION|Process: ${APP_ID}|ANR in ${APP_ID}" maestro-artifacts/logcat.txt || true)
if echo "$CRASH_HITS" | grep -q "${APP_ID}"; then
  echo "::error::Logcat 0-crash assertion FAILED for ${APP_ID} during Maestro flows!"
  grep -A 25 -E "FATAL EXCEPTION|ANR in ${APP_ID}" maestro-artifacts/logcat.txt | head -n 80
  exit 1
fi
echo "PASS: Logcat 0-crash assertion verified for ${APP_ID} (Maestro flows)."

# 13-Language Real Emulator Screenshot Sweep
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
echo "Starting 13-language visual & crash sweep..."
adb shell pm clear "$APP_ID" >/dev/null 2>&1 || true

for LOCALE in "${LOCALES[@]}"; do
  echo "=== Capturing locale: $LOCALE ==="
  adb logcat -c
  adb shell am force-stop "$APP_ID"
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  sleep 1
  adb shell am start -W -n "${APP_ID}/.MainActivity" >/dev/null
  sleep 3

  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  # Tap Settings bottom tab dynamically via UI hierarchy (handles LTR & RTL ar)
  rm -f /tmp/ui.xml
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1 || true
  SETTINGS_COORDS=$(python3 - <<'PY'
import re, xml.etree.ElementTree as ET
from pathlib import Path

labels = {
    "Settings", "Ajustes", "Configurações", "Paramètres", "Einstellungen",
    "Impostazioni", "設定", "설정", "设置", "सेटिंग्स", "Setelan", "Ayarlar", "الإعدادات"
}
p = Path("/tmp/ui.xml")
if p.exists():
    tree = ET.parse(p)
    for node in tree.iter("node"):
        txt = (node.attrib.get("text") or "").strip()
        desc = (node.attrib.get("content-desc") or "").strip()
        if txt in labels or desc in labels:
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib.get("bounds", ""))
            if m:
                x1, y1, x2, y2 = map(int, m.groups())
                print(f"{(x1 + x2) // 2} {(y1 + y2) // 2}")
                break
PY
)
  if [ -n "$SETTINGS_COORDS" ]; then
    read -r SX SY <<< "$SETTINGS_COORDS"
    adb shell input tap "$SX" "$SY"
    sleep 2
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
  else
    echo "::warning::Could not locate Settings tab bounds for locale $LOCALE"
  fi

  adb logcat -d > "maestro-artifacts/i18n/${LOCALE}_logcat.txt" || true
  LOC_CRASH=$(grep -E "FATAL EXCEPTION|ANR in ${APP_ID}" "maestro-artifacts/i18n/${LOCALE}_logcat.txt" || true)
  if [ -n "$LOC_CRASH" ]; then
    echo "::error::Logcat 0-crash assertion FAILED for locale ${LOCALE}!"
    grep -A 25 -E "FATAL EXCEPTION|ANR in ${APP_ID}" "maestro-artifacts/i18n/${LOCALE}_logcat.txt" | head -n 80
    exit 1
  fi
done

adb shell cmd locale set-app-locales "$APP_ID" --locales "" >/dev/null 2>&1 || true
echo "PASS: All 13 locales rendered with 0 crashes."

# Build contact sheets for buttons & i18n screenshots
python3 -m pip install -q pillow || pip3 install -q pillow || true
python3 - <<'PY'
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

def make_contact_sheet(src_dir: Path, out_path: Path, cols: int = 4, thumb_w: int = 360):
    imgs = sorted(src_dir.glob("*.png"))
    if not imgs:
        print(f"No PNGs found in {src_dir}")
        return
    sample = Image.open(imgs[0])
    aspect = sample.height / sample.width
    thumb_h = int(thumb_w * aspect)
    label_h = 34
    rows = (len(imgs) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * thumb_w, rows * (thumb_h + label_h)), (245, 247, 250))
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()
    for idx, p in enumerate(imgs):
        r, c = divmod(idx, cols)
        x, y = c * thumb_w, r * (thumb_h + label_h)
        im = Image.open(p).convert("RGB").resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
        sheet.paste(im, (x, y + label_h))
        draw.rectangle([x, y, x + thumb_w, y + label_h], fill=(20, 26, 36))
        draw.text((x + 8, y + 10), p.stem[:42], fill=(241, 245, 249), font=font)
    sheet.save(out_path)
    print(f"Generated {out_path} ({len(imgs)} tiles)")

make_contact_sheet(Path("maestro-artifacts/buttons"), Path("maestro-artifacts/buttons_contact_sheet.png"), cols=5, thumb_w=320)
make_contact_sheet(Path("maestro-artifacts/i18n"), Path("maestro-artifacts/i18n_contact_sheet.png"), cols=4, thumb_w=340)
PY

exit $MAESTRO_EXIT
