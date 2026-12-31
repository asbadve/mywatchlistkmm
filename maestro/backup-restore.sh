#!/usr/bin/env bash
# Checklist item 15 (3a, 3b): what Android's backup carries to a new phone, and the TMDB session
# reaching it through Restore Credentials instead. Maestro can't run an OS backup or reinstall the
# app, so this drives `bmgr` (Google's device-to-device test mode) and reads the app's files with
# `run-as`.
#
#   maestro/backup-restore.sh --yes [--device <adb serial>]
#
# Needs an installed debug build, signed in to TMDB. It uninstalls and reinstalls the app, so the
# session survives only if Restore Credentials brings it back - --yes says that's fine.
#
# Checks:
#   1. After a launch, the session is in its own file (watchlist_auth.xml), not the shared one.
#   2. The launch backed the session up into a restore key (RestoreCredentialStore's log).
#   3. After a backup, uninstall and restoring reinstall: settings and the database are back,
#      watchlist_auth.xml is not - sign-in tokens never travel in the OS backup.
#   4. The next launch read the session back from the restore key and is signed in.
#      A single device's `bmgr` test doesn't carry Play services' restore keys (seen on an API 37
#      emulator), so this reports a warning, not a failure: check it with Android Studio's
#      Backup App Data / Restore App Data, or a real phone-to-phone transfer.
set -euo pipefail

readonly APP_ID=com.ajinkyabadve.kmmmywatchlist.androidApp
readonly ACTIVITY=$APP_ID/com.ajinkyabadve.kmmmywatchlist.AppActivity
readonly D2D_TRANSPORT=com.google.android.gms/.backup.migrate.service.D2dTransport
readonly CLOUD_TRANSPORT=com.google.android.gms/.backup.BackupTransportService
readonly SETTINGS_FILE=shared_prefs/watchlist_settings.xml
readonly AUTH_FILE=shared_prefs/watchlist_auth.xml
readonly DATABASE=databases/mywatchlist.db
readonly SESSION_KEY=auth_session_id
readonly LOG_TAG=RestoreCredentialStore
readonly KEY_WRITTEN="Restore key written: true"
readonly KEY_READ="Restore key read, data present: true"
readonly LAUNCH_SECONDS=15   # the restore-key read may take its full 15 s timeout

confirmed=false
while [[ $# -gt 0 ]]; do
  case "$1" in
    --yes) confirmed=true; shift ;;
    --device) export ANDROID_SERIAL="$2"; shift 2 ;;
    *) echo "unknown argument: $1" >&2; exit 2 ;;
  esac
done
if [[ "$confirmed" != true ]]; then
  echo "This uninstalls $APP_ID; sign-in survives only through Restore Credentials. Re-run with --yes." >&2
  exit 2
fi

failures=0
pass() { echo "PASS  $1"; }
fail() { echo "FAIL  $1"; failures=$((failures + 1)); }
warn() { echo "WARN  $1"; }

has_file() { adb shell run-as "$APP_ID" ls "$1" >/dev/null 2>&1; }
file_has() { adb shell run-as "$APP_ID" cat "$1" 2>/dev/null | grep -q "$2"; }

launch() {
  adb logcat -c
  adb shell am force-stop "$APP_ID"
  adb shell am start -n "$ACTIVITY" >/dev/null
  sleep "$LAUNCH_SECONDS"
}
logged() { adb logcat -d -s "$LOG_TAG:*" | grep -q "$1"; }

cleanup() {
  adb shell bmgr init "$D2D_TRANSPORT" >/dev/null 2>&1 || true
  adb shell settings put secure backup_enable_d2d_test_mode 0 || true
  adb shell bmgr transport "$CLOUD_TRANSPORT" >/dev/null || true
}
trap cleanup EXIT

work="$(mktemp -d)"

# 1-2. The session's own file, and its restore key.
launch
if file_has "$AUTH_FILE" "$SESSION_KEY"; then pass "session is in watchlist_auth.xml"; else
  fail "no session in watchlist_auth.xml - sign in to TMDB first"; exit 1; fi
if file_has "$SETTINGS_FILE" "$SESSION_KEY"; then fail "session still in watchlist_settings.xml"; else
  pass "watchlist_settings.xml holds no session"; fi
if logged "$KEY_WRITTEN"; then pass "session backed up into a restore key"; else
  warn "no restore key written this launch (already backed up, or unsupported) - $LOG_TAG log:"
  adb logcat -d -s "$LOG_TAG:*" | tail -5; fi

# 3. Device-to-device backup, uninstall, restoring reinstall.
adb shell bmgr enable true >/dev/null
adb shell settings put secure backup_enable_d2d_test_mode 1
adb shell bmgr transport "$D2D_TRANSPORT" >/dev/null
adb shell bmgr init "$D2D_TRANSPORT" >/dev/null
adb shell bmgr backupnow "$APP_ID" | tail -1
for apk in $(adb shell pm path "$APP_ID" | sed 's/^package://' | tr -d '\r'); do
  adb pull "$apk" "$work/" >/dev/null
done
adb shell pm uninstall --user 0 "$APP_ID" >/dev/null
adb shell bmgr transport "$CLOUD_TRANSPORT" >/dev/null
adb install-multiple -t --user 0 "$work"/*.apk >/dev/null
adb shell settings put secure backup_enable_d2d_test_mode 0

if has_file "$SETTINGS_FILE"; then pass "settings restored"; else fail "settings not restored"; fi
if has_file "$DATABASE"; then pass "database restored"; else fail "database not restored"; fi
if has_file "$AUTH_FILE"; then fail "watchlist_auth.xml came back in the OS backup"; else
  pass "watchlist_auth.xml left out of the OS backup"; fi

# 4. Signed in again from the restore key.
launch
if logged "$KEY_READ" && file_has "$AUTH_FILE" "$SESSION_KEY"; then
  pass "signed in from the restore key"
else
  warn "not signed in from the restore key - expected with bmgr on one device; check with Android Studio's Restore App Data"
  adb logcat -d -s "$LOG_TAG:*" | tail -3
fi

rm -rf "$work"
echo
if [[ $failures -gt 0 ]]; then echo "$failures check(s) failed"; exit 1; fi
echo "all checks passed"
