#!/usr/bin/env bash
# GitHub issue #33: with a mouse plugged into a tablet, horizontal rows wouldn't scroll.
# Maestro has no mouse commands, so this drives a real mouse drag through `adb shell input mouse`
# and uses Maestro only to reach the screen and read where things are.
#
#   maestro/mouse-drag-rows.sh [--device <adb serial>]
#
# Checks, on an installed debug build:
#   1. Inception's cast row: a mouse drag moves "Leonardo DiCaprio" left (or off screen) and does
#      not open his page - a drag isn't a click.
#   2. Trending's Latest Trailers choice buttons: the same drag moves "In Theaters" left. Skipped
#      when all the buttons already fit (wide windows), since there is nothing to scroll.
# Android only: iOS simulators can't be sent mouse input. Can't check Shift + wheel either - adb
# can't hold Shift during a wheel turn; MouseHorizontalScrollUiTest covers that.
set -euo pipefail

readonly APP_ID=com.ajinkyabadve.kmmmywatchlist.androidApp
readonly DRAG_FROM=0.85     # fraction of the screen width
readonly DRAG_TO=0.15
readonly MIN_MOVE=0.05      # fraction of the screen width the item must move: without the fix it
                            # moves 0, and a short row (the choice buttons) can only move ~80px
readonly DRAG_MS=600
readonly SETTLE_SECONDS=2
here="$(cd "$(dirname "$0")" && pwd)"

device_args=()
if [[ "${1:-}" == "--device" ]]; then
  device_args=(--device "$2")
  export ANDROID_SERIAL="$2"
fi

screen_width=$(adb shell wm size | grep -o -E '[0-9]+x[0-9]+' | tail -1 | cut -dx -f1)

# Prints "left top right bottom" (px) of the first element whose text or description is $1,
# or nothing when it isn't on screen.
bounds_of() {
  maestro "${device_args[@]}" hierarchy 2>/dev/null | python3 -c '
import json, re, sys
text = sys.stdin.read()
target = sys.argv[1]
def walk(node):
    a = node.get("attributes", {})
    if target in (a.get("text"), a.get("accessibilityText")):
        m = re.match(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]", a.get("bounds", ""))
        if m:
            return " ".join(m.groups())
    for child in node.get("children", []):
        found = walk(child)
        if found:
            return found
    return None
print(walk(json.loads(text[text.index("{"):])) or "")' "$1"
}

# Drags the row that holds $1 from right to left with the mouse, and checks $1 moved far enough.
drag_and_check() {
  local label="$1" before after left top bottom y
  before=$(bounds_of "$label")
  [[ -n "$before" ]] || { echo "FAIL: \"$label\" is not on screen" >&2; return 1; }
  read -r left top _ bottom <<<"$before"
  y=$(( (top + bottom) / 2 ))
  adb shell input mouse swipe \
    "$(python3 -c "print(int($screen_width * $DRAG_FROM))")" "$y" \
    "$(python3 -c "print(int($screen_width * $DRAG_TO))")" "$y" "$DRAG_MS"
  sleep "$SETTLE_SECONDS"
  after=$(bounds_of "$label")
  if [[ -z "$after" ]]; then
    echo "pass: \"$label\" scrolled off screen"
    return 0
  fi
  local new_left=${after%% *}
  if python3 -c "import sys; sys.exit(0 if $left - $new_left >= $screen_width * $MIN_MOVE else 1)"; then
    echo "pass: \"$label\" moved from x=$left to x=$new_left"
  else
    echo "FAIL: \"$label\" stayed at x=$left (now x=$new_left) - the mouse drag didn't scroll its row" >&2
    return 1
  fi
}

failures=0

echo "1. Cast row (Inception)"
maestro "${device_args[@]}" test -e APP_ID="$APP_ID" "$here/mouse/open-inception-cast.yaml" >/dev/null
drag_and_check "Leonardo DiCaprio" || failures=$((failures + 1))
if [[ -z "$(bounds_of "Cast & Crew")" ]]; then
  echo "FAIL: the detail screen's \"Cast & Crew\" heading is gone - the drag opened a page instead" >&2
  failures=$((failures + 1))
fi

echo "2. Latest Trailers choice buttons (Trending)"
maestro "${device_args[@]}" test -e APP_ID="$APP_ID" "$here/mouse/open-trending.yaml" >/dev/null
# Maestro clips bounds to the screen, so a button cut off by the edge ends exactly at its width.
last=$(bounds_of "On TV")
if [[ -n "$last" ]] && (( $(cut -d' ' -f3 <<<"$last") < screen_width )); then
  echo "skip: all the buttons fit on this screen, nothing to scroll"
else
  drag_and_check "In Theaters" || failures=$((failures + 1))
fi

(( failures == 0 )) && echo "All mouse drag checks passed." || { echo "$failures check(s) failed." >&2; exit 1; }
