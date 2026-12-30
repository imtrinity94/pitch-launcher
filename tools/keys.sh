#!/bin/bash
# A physical keyboard on home: arrows to an app and Enter opens it, also after a swipe. In search, Enter opens the first app found.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0; F=/data/data/$P/shared_prefs/pitch.xml
adb install -r app/build/outputs/apk/release/app-release.apk; adb shell cmd package set-home-activity $P/.MainActivity
adb root; adb wait-for-device; sleep 3; adb logcat -c
adb shell am force-stop $P; printf '%s\n' '<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><string name="theme">WHITE</string><boolean name="skipSetup" value="true" /></map>' > /tmp/p.xml
adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null; adb shell "mkdir -p /data/data/$P/shared_prefs; cp /data/local/tmp/p.xml $F; chown -R \$(stat -c %U:%G /data/data/$P) /data/data/$P/shared_prefs; restorecon -R /data/data/$P/shared_prefs"
top() { adb shell dumpsys activity activities | grep -m1 -E "topResumedActivity|ResumedActivity" | grep -oE "[a-z0-9_.]+/[A-Za-z0-9_.]+"; }
home() { adb shell input keyevent HOME; sleep 3; }
focused() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb exec-out cat /sdcard/u.xml > /tmp/u.xml; python3 - <<'PY'
import xml.etree.ElementTree as E
try: r=E.parse('/tmp/u.xml')
except Exception: print('no tree'); raise SystemExit
print(' | '.join(' '.join((x.get('text') or x.get('content-desc') or '') for x in n.iter()).strip() for n in r.iter('node') if n.get('focused')=='true'))
PY
}
# Arrow down until the app named $1 has the focus, then Enter.
arrow() { for k in $(seq 1 14); do adb shell input keyevent DPAD_DOWN; sleep 0.4; f=$(focused); echo "   focus: $f"; case "$f" in *"$1"*) break;; esac; done; adb exec-out screencap -p > shots/$2.png; adb shell input keyevent ENTER; sleep 4; }
check() { t=$(top); echo "RESULT $1: $t"; case "$t" in $P/*|"") echo "::error::$1 did not open an app"; BAD=1;; esac; }
home; arrow Settings 1-arrows; check "Enter on an app"
home; adb shell input swipe 540 1700 540 900 200; sleep 2; adb shell input keyevent HOME; sleep 2; arrow Settings 2-after-swipe; check "Enter after a swipe"
home; adb shell input swipe 540 1700 540 900 200; sleep 3; adb shell input text sett; sleep 2; adb exec-out screencap -p > shots/3-search.png; adb shell input keyevent ENTER; sleep 4; check "Enter in search"
home; adb shell input swipe 540 1700 540 900 200; sleep 3; adb shell input text sett; sleep 2; adb shell input keyevent NUMPAD_ENTER; sleep 4; check "Number pad Enter in search"
home; adb shell input swipe 540 1700 540 900 200; sleep 3; adb shell input text s; sleep 2; adb shell input keyevent DPAD_DOWN; sleep 1; adb shell input keyevent DPAD_RIGHT; sleep 1; echo "   focus: $(focused)"; adb exec-out screencap -p > shots/4-search-arrows.png; adb shell input keyevent ENTER; sleep 4; check "Arrows and Enter in search"
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
