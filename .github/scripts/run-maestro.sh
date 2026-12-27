#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.keepbill"
MAIN_ACTIVITY="${APP_ID}/.MainActivity"

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n maestro-artifacts/maestro-raw

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
if [ -z "$APK" ]; then
  echo "ERROR: Could not find fossDebug APK under app/build/outputs/apk/foss/debug"
  exit 1
fi
echo "Installing $APK..."
adb install -r "$APK"

# Suppress background crash/ANR dialogs and dismiss any Pixel Launcher ANR popup before Maestro starts
adb shell settings put secure show_first_crash_dialog 0 || true
adb shell settings put global anr_show_background 0 || true
adb shell am start -W -n "$MAIN_ACTIVITY" || true
sleep 4
adb shell uiautomator dump /sdcard/uidump.xml >/dev/null 2>&1 || true
if adb shell cat /sdcard/uidump.xml 2>/dev/null | grep -qi "isn't responding"; then
  echo "Dismissing OS ANR dialog before Maestro..."
  COORDS=$(adb shell cat /sdcard/uidump.xml | python3 -c '
import re, sys
xml = sys.stdin.read()
m = re.search(r"text=\"Close app\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", xml)
if m:
    x1, y1, x2, y2 = map(int, m.groups())
    print(f"{(x1+x2)//2} {(y1+y2)//2}")
' || true)
  if [ -n "$COORDS" ]; then
    adb shell input tap $COORDS
    sleep 2
  fi
fi
adb logcat -c

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
FLOW_COUNT=0
for FLOW in $(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \) | sort); do
  FLOW_COUNT=$((FLOW_COUNT + 1))
  FLOW_NAME=$(basename "$FLOW" .yaml)
  echo "=== Running Maestro flow: $FLOW ==="
  maestro test "$FLOW" \
    --test-output-dir maestro-artifacts/maestro-raw \
    --format junit \
    --output "maestro-artifacts/${FLOW_NAME}-report.xml" \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=1
done

if [ "$FLOW_COUNT" -eq 0 ]; then
  echo "ERROR: No .maestro/*.yaml flows found."
  MAESTRO_EXIT=1
fi

# Collect all Maestro takeScreenshot PNGs into maestro-artifacts/buttons/
find maestro-artifacts/maestro-raw maestro-artifacts/debug "$HOME/.maestro/tests" -type f -name "[0-9][0-9]_*.png" -exec cp -f {} maestro-artifacts/buttons/ \; 2>/dev/null || true
echo "Collected button screenshots:"
ls -la maestro-artifacts/buttons/ || true

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# ---------------------------------------------------------------------------
# 13-Language Real Emulator Screenshot Sweep
# ---------------------------------------------------------------------------
echo "Starting 13-language real emulator screenshot sweep..."
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
I18N_EXIT=0

for LOCALE in "${LOCALES[@]}"; do
  echo "=== Capturing locale: $LOCALE ==="
  adb logcat -c
  adb shell am force-stop "$APP_ID"
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am start -W -n "$MAIN_ACTIVITY"
  sleep 3

  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  # Dynamically tap the Settings bottom navigation tab via UIAutomator hierarchy
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1 || true
  COORDS=$(python3 - "$LOCALE" <<'PY'
import re, sys, xml.etree.ElementTree as ET

locale = sys.argv[1]
labels = {
    "en": "Settings",
    "es": "Ajustes",
    "pt-BR": "Ajustes",
    "fr": "Paramètres",
    "de": "Einstellungen",
    "it": "Impostazioni",
    "ja": "設定",
    "ko": "설정",
    "zh-CN": "设置",
    "hi": "सेटिंग्स",
    "id": "Pengaturan",
    "tr": "Ayarlar",
    "ar": "الإعدادات",
}
target = labels.get(locale, "Settings")
try:
    root = ET.parse("/tmp/ui.xml").getroot()
except Exception:
    sys.exit(0)

candidates = []
for node in root.iter("node"):
    text = node.attrib.get("text", "")
    cd = node.attrib.get("content-desc", "")
    bounds = node.attrib.get("bounds", "")
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
    if not m:
        continue
    x1, y1, x2, y2 = map(int, m.groups())
    cx, cy = (x1 + x2) // 2, (y1 + y2) // 2
    if cy > 1900 and (text == target or cd == target):
        candidates.append((cx, cy))

if candidates:
    print(f"{candidates[0][0]} {candidates[0][1]}")
PY
)

  if [ -n "$COORDS" ]; then
    adb shell input tap $COORDS
    sleep 2
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
  else
    echo "WARN: Could not locate Settings tab for locale=$LOCALE; retrying after 2s..."
    sleep 2
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1 || true
    # Fallback: tap bottom corner tab (leftmost for ar RTL, rightmost for LTR)
    if [ "$LOCALE" = "ar" ]; then
      adb shell input tap 135 2280
    else
      adb shell input tap 945 2280
    fi
    sleep 2
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
  fi

  if adb logcat -d | grep -q "FATAL EXCEPTION"; then
    echo "ERROR: FATAL EXCEPTION detected in logcat for locale $LOCALE!"
    adb logcat -d | grep -A 25 "FATAL EXCEPTION" | head -n 40
    I18N_EXIT=1
  fi
done

# Restore default app locale
adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

# ---------------------------------------------------------------------------
# Generate Contact Sheets (buttons_contact_sheet.png & i18n_contact_sheet.png)
# ---------------------------------------------------------------------------
echo "Generating contact sheets with Python Pillow..."
python3 -m pip install -q pillow
python3 - <<'PY'
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

def make_contact_sheet(image_paths: list[Path], out_path: Path, cols: int = 4, thumb_w: int = 320):
    if not image_paths:
        print(f"No images found for {out_path}")
        return
    sample = Image.open(image_paths[0])
    aspect = sample.height / max(sample.width, 1)
    thumb_h = int(thumb_w * aspect)
    pad = 16
    label_h = 34
    rows = (len(image_paths) + cols - 1) // cols
    sheet_w = cols * (thumb_w + pad) + pad
    sheet_h = rows * (thumb_h + label_h + pad) + pad
    sheet = Image.new("RGB", (sheet_w, sheet_h), (24, 26, 30))
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()

    for idx, p in enumerate(image_paths):
        r, c = divmod(idx, cols)
        x = pad + c * (thumb_w + pad)
        y = pad + r * (thumb_h + label_h + pad)
        with Image.open(p) as im:
            resized = im.convert("RGB").resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            sheet.paste(resized, (x, y))
        draw.text((x + 4, y + thumb_h + 8), p.stem, fill=(240, 240, 240), font=font)

    sheet.save(out_path, optimize=True)
    print(f"Saved {out_path} ({len(image_paths)} images, {sheet_w}x{sheet_h})")

btn_imgs = sorted(Path("maestro-artifacts/buttons").glob("*.png"))
i18n_imgs = sorted(Path("maestro-artifacts/i18n").glob("*.png"))
make_contact_sheet(btn_imgs, Path("maestro-artifacts/buttons_contact_sheet.png"), cols=6, thumb_w=270)
make_contact_sheet(i18n_imgs, Path("maestro-artifacts/i18n_contact_sheet.png"), cols=4, thumb_w=300)
PY

# Capture full logcat and assert zero fatal crashes for our app package
adb logcat -d > maestro-artifacts/logcat.txt || true
CRASH_HITS=$(grep -E "FATAL EXCEPTION|Process: $APP_ID|ANR in $APP_ID" maestro-artifacts/logcat.txt || true)
if echo "$CRASH_HITS" | grep -q "$APP_ID"; then
  echo "::error::Logcat 0-crash assertion FAILED for $APP_ID!"
  grep -A 25 -E "FATAL EXCEPTION|ANR in $APP_ID" maestro-artifacts/logcat.txt | head -n 80
  exit 1
fi
echo "PASS: Logcat 0-crash assertion verified for $APP_ID."

# Verify signed PlayRelease APK cold-launches cleanly on KVM google_apis emulator with 0 crashes
PLAY_REL_APK=$(find app/build/outputs/apk/play/release -name "*.apk" ! -name "*unsigned*" | head -n 1 || true)
if [ -n "$PLAY_REL_APK" ]; then
  PLAY_PKG="com.keepbillvault"
  echo "=== Verifying signed PlayRelease cold-launch on KVM emulator: $PLAY_REL_APK ($PLAY_PKG) ==="
  adb install -r "$PLAY_REL_APK"
  adb logcat -c
  adb shell am start -W -n "${PLAY_PKG}/io.appfactory.keepbill.MainActivity"
  sleep 6
  adb exec-out screencap -p > maestro-artifacts/play-release-launch.png || true
  adb shell uiautomator dump /sdcard/play_ui.xml >/dev/null 2>&1 || true
  if ! adb shell cat /sdcard/play_ui.xml 2>/dev/null | grep -q "$PLAY_PKG"; then
    echo "::error::PlayRelease UI did not render active window for $PLAY_PKG!"
    adb logcat -d | tail -n 120
    exit 1
  fi
  PLAY_CRASH=$(adb logcat -d | grep -E "FATAL EXCEPTION|Process: $PLAY_PKG|ANR in $PLAY_PKG" || true)
  if echo "$PLAY_CRASH" | grep -q "$PLAY_PKG"; then
    echo "::error::PlayRelease cold-launch CRASHED for $PLAY_PKG!"
    adb logcat -d | grep -A 30 -E "FATAL EXCEPTION|ANR in $PLAY_PKG" | head -n 80
    exit 1
  fi
  echo "PASS: PlayRelease cold-launch & 0-crash assertion verified for $PLAY_PKG."
  adb uninstall "$PLAY_PKG" >/dev/null 2>&1 || true
fi

if [ "$MAESTRO_EXIT" -ne 0 ] || [ "$I18N_EXIT" -ne 0 ]; then
  echo "Failure detected: MAESTRO_EXIT=$MAESTRO_EXIT I18N_EXIT=$I18N_EXIT"
  exit 1
fi
