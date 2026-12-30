#!/bin/bash
# Pitch's own top bar on the white page: every page, folded and unfolded, back from another app, and the phone's bar on black.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0; F=/data/data/$P/shared_prefs/pitch.xml
adb install -r app/build/outputs/apk/release/app-release.apk; adb shell cmd package set-home-activity $P/.MainActivity
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3; adb logcat -c
set_to() { adb shell am force-stop $P; printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><string name=\"theme\">$1</string><string name=\"wall\">DUNE</string><string name=\"wallLight\">$2</string><boolean name=\"skipSetup\" value=\"true\" /></map>" > /tmp/p.xml
  adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null; adb shell "mkdir -p /data/data/$P/shared_prefs; cp /data/local/tmp/p.xml $F; chown -R \$(stat -c %U:%G /data/data/$P) /data/data/$P/shared_prefs; restorecon -R /data/data/$P/shared_prefs"; adb shell input keyevent HOME; sleep 6; }
shot() { adb exec-out screencap -p > shots/$1.png; }
tap() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; XY=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); [ -n "$XY" ] && adb shell input tap $XY || { echo "No \"$1\" on screen"; BAD=1; }; sleep 1.5; }
bar() { shot $1; V=$(adb shell dumpsys window | grep -oE "mCurrentFocus=.*" | head -1 | cut -c1-80); S=$(adb shell dumpsys window InsetsController 2>/dev/null; adb shell dumpsys window | grep -E "type=statusBars.*visible=" | head -1 | grep -oE "visible=[a-z]+"); echo "$1 phone bar should be $2: $(echo "$S" | grep -oE 'visible=[a-z]+' | tail -1) $V" | tee -a shots/bar.txt; }
set_to WHITE WHALE; bar 1-home hidden
adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 3; bar 2-other shown; adb shell input keyevent HOME; sleep 0.2; for k in 1 2 3; do shot 2-back-now$k; done; sleep 3; bar 2-back hidden
adb shell input swipe 540 1700 540 700 200; sleep 2; bar 3-apps hidden; adb shell input keyevent HOME; sleep 2
adb shell input swipe 900 2050 900 2050 900; sleep 2; bar 4-settings hidden; adb shell input swipe 540 1900 540 900 400; sleep 2; tap Black; sleep 2; bar 5-black shown; tap White; sleep 2; bar 5-white hidden; adb shell input keyevent HOME; sleep 2
adb shell input swipe 200 1300 950 1300 250; sleep 3; bar 6-news hidden; adb shell input keyevent HOME; sleep 2
adb shell input swipe 540 800 540 1700 200; sleep 2; shot 7-notifications; adb shell cmd statusbar collapse; sleep 2; adb shell input swipe 540 2 540 700 300; sleep 1; shot 7-from-the-top; adb shell cmd statusbar collapse; sleep 3; bar 7-after hidden
adb shell wm size 1968x2184; sleep 5; adb shell input keyevent HOME; sleep 2; bar 8-wide hidden; adb shell wm size 1080x2520; sleep 3
set_to WHITE ECLIPSE; bar 9-eclipse hidden; set_to BLACK SNOW; bar 9-black shown
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
