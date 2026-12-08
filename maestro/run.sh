#!/usr/bin/env bash
# Runs `maestro test` on Android or iOS with two values the flows need:
#   APP_ID  - the app's id on that platform
#   WINDOW  - compact|medium|expanded, from the app window's current width, using the app's own
#             breakpoints (core/WindowSize.kt: < 600dp compact, < 840dp medium, else expanded).
#             Android reads dp from `dumpsys activity top`; iOS reads points (= dp) from
#             Maestro's view hierarchy.
#
#   maestro/run.sh [--device <id>] [any other `maestro test` arguments, e.g. a flow or maestro/]
#
# A --device that looks like an iOS simulator UDID selects iOS; otherwise Android (adb's device,
# or ANDROID_SERIAL). Set WINDOW yourself to skip detection. Re-run after folding/unfolding or
# rotating: the width is read once, at the start. Desktop and web are not Maestro targets.
set -euo pipefail

readonly COMPACT_MAX_DP=600
readonly MEDIUM_MAX_DP=840
readonly ANDROID_APP_ID=com.ajinkyabadve.kmmmywatchlist.androidApp
readonly IOS_APP_ID=com.ajinkyabadve.kmmmywatchlist.iosApp
readonly UDID_PATTERN='^[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{12}$'

device=""
device_args=()
if [[ "${1:-}" == "--device" ]]; then
  device="$2"
  device_args=(--device "$2")
  shift 2
fi

if [[ "$device" =~ $UDID_PATTERN ]]; then
  platform=ios
  app_id=$IOS_APP_ID
else
  platform=android
  app_id=$ANDROID_APP_ID
  [[ -n "$device" ]] && export ANDROID_SERIAL="$device"
fi

read_width_dp() {
  if [[ "$platform" == android ]]; then
    adb shell dumpsys activity top | grep -m1 -o -E ' w[0-9]+dp ' | tr -dc '0-9'
  else
    xcrun simctl launch "$device" "$IOS_APP_ID" >/dev/null
    maestro "${device_args[@]}" hierarchy 2>/dev/null | python3 -c '
import json, re, sys
text = sys.stdin.read()
root = json.loads(text[text.index("{"):])
rights = [int(m.group(1)) for c in root.get("children", [])
          for m in [re.match(r"\[\d+,\d+\]\[(\d+),\d+\]", c.get("attributes", {}).get("bounds", ""))] if m]
print(max(rights) if rights else "")'
  fi
}

if [[ -z "${WINDOW:-}" ]]; then
  width_dp=$(read_width_dp)
  if [[ -z "$width_dp" || "$width_dp" == 0 ]]; then
    echo "Could not read the app window width on $platform." >&2
    exit 1
  fi
  if (( width_dp < COMPACT_MAX_DP )); then WINDOW=compact
  elif (( width_dp < MEDIUM_MAX_DP )); then WINDOW=medium
  else WINDOW=expanded
  fi
  echo "$platform: window width ${width_dp}dp -> WINDOW=${WINDOW}"
fi

exec maestro "${device_args[@]}" test -e APP_ID="$app_id" -e WINDOW="$WINDOW" "$@"
