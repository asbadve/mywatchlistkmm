#!/usr/bin/env bash
# Screenshots of the main screens in light AND dark theme (maestro/tours/theme-tour.yaml), for
# reviewing a visual change - every visual check covers both themes. Sets the device's theme
# for each pass and restores the original one afterwards, even if a pass fails.
#
#   maestro/screenshots.sh [--device <id>] [-e TMDB_USERNAME=<username>]
#
# Screenshots land in build/maestro-screenshots/<platform>/ (gitignored), named
# <theme>-NN-<screen>.png. Android uses `cmd uimode night`; an iOS simulator (a UDID --device)
# uses `simctl ui appearance`. Other `maestro test` arguments are passed through.
set -euo pipefail

readonly UDID_PATTERN='^[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{12}$'
readonly SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
readonly TOUR="$SCRIPT_DIR/tours/theme-tour.yaml"

device=""
device_args=()
if [[ "${1:-}" == "--device" ]]; then
  device="$2"
  device_args=(--device "$2")
  shift 2
fi

if [[ "$device" =~ $UDID_PATTERN ]]; then
  platform=ios
  original=$(xcrun simctl ui "$device" appearance)
  set_theme() { xcrun simctl ui "$device" appearance "$1"; }
else
  platform=android
  [[ -n "$device" ]] && export ANDROID_SERIAL="$device"
  # Prints "Night mode: yes|no|auto|custom".
  original=$(adb shell cmd uimode night | awk '{print $NF}')
  set_theme() { adb shell cmd uimode night "$([[ "$1" == dark ]] && echo yes || echo no)" >/dev/null; }
fi

restore_theme() {
  if [[ "$platform" == ios ]]; then
    xcrun simctl ui "$device" appearance "$original"
  else
    adb shell cmd uimode night "$original" >/dev/null
  fi
}
trap restore_theme EXIT

out="$SCRIPT_DIR/../build/maestro-screenshots/$platform"
rm -rf "$out"
mkdir -p "$out"
status=0
for theme in light dark; do
  set_theme "$theme"
  pass_dir="$out/.$theme-run"
  "$SCRIPT_DIR/run.sh" "${device_args[@]}" -e THEME="$theme" "$@" \
    --test-output-dir "$pass_dir" "$TOUR" || status=$?
  find "$pass_dir" -name "$theme-*.png" -exec cp {} "$out/" \;
done
echo "Screenshots: $(cd "$out" && pwd)"
ls "$out"
exit "$status"
