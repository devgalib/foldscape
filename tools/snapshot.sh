#!/usr/bin/env bash
# Renders scenes on a connected device and pulls the pictures.
#
#   tools/snapshot.sh OUT_DIR NAME [--es theme harbor] [--es sky NIGHT] [--ef rain 0.8] ...
#
# Needs a debug build installed. Extras are documented by SnapshotActivity.
set -euo pipefail

out=$1
name=$2
shift 2
app=app.foldscape.debug
remote=/sdcard/Android/data/$app/files/$name.png

mkdir -p "$out"
adb shell rm -f "$remote"
adb logcat -c || true
adb shell am start -f 0x18000000 -n "$app/app.foldscape.debug.SnapshotActivity" --es name "$name" "$@" >/dev/null
for _ in $(seq 1 40); do
    # Wait until the size settles, so that a half-written file is never pulled.
    before=$(adb shell stat -c %s "$remote" 2>/dev/null || true)
    sleep 0.4
    after=$(adb shell stat -c %s "$remote" 2>/dev/null || true)
    if [[ -n "$before" && "$before" == "$after" && "$before" != 0 ]]; then
        exec adb pull -q "$remote" "$out/$name.png"
    fi
    if adb logcat -d -s Snapshot:E | grep -q ' E Snapshot'; then
        adb logcat -d -s Snapshot:E | head -5 >&2
        exit 1
    fi
done
echo "timed out: check 'adb logcat -s Snapshot'" >&2
exit 1
