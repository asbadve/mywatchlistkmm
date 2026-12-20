#!/usr/bin/env bash
# Runs `maestro test` with WINDOW=compact|medium|expanded detected from the device's current
# app-window width, using the app's own breakpoints (core/WindowSize.kt: < 600dp compact,
# < 840dp medium, else expanded). Flows branch on WINDOW where phone and tablet layouts differ.
#
#   maestro/run.sh [--device <id>] [any other `maestro test` arguments, e.g. a flow or maestro/]
#
# Set WINDOW yourself to skip detection. Re-run after folding/unfolding or rotating: the width is
# read once, at the start.
set -euo pipefail

readonly COMPACT_MAX_DP=600
readonly MEDIUM_MAX_DP=840

device_args=()
if [[ "${1:-}" == "--device" ]]; then
  export ANDROID_SERIAL="$2"
  device_args=(--device "$2")
  shift 2
fi

if [[ -z "${WINDOW:-}" ]]; then
  width_dp=$(adb shell dumpsys activity top | grep -m1 -o -E ' w[0-9]+dp ' | tr -dc '0-9')
  if [[ -z "$width_dp" ]]; then
    echo "Could not read the window width from 'adb shell dumpsys activity top'." >&2
    exit 1
  fi
  if (( width_dp < COMPACT_MAX_DP )); then WINDOW=compact
  elif (( width_dp < MEDIUM_MAX_DP )); then WINDOW=medium
  else WINDOW=expanded
  fi
  echo "Window width ${width_dp}dp -> WINDOW=${WINDOW}"
fi

exec maestro "${device_args[@]}" test -e WINDOW="$WINDOW" "$@"
