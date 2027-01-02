#!/bin/bash
# The phone's own top bar on the white page with nothing behind it: every page, folded and unfolded, and after switching colours.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0; F=/data/data/$P/shared_prefs/pitch.xml
adb install -r app/build/outputs/apk/release/app-release.apk; adb shell cmd package set-home-activity $P/.MainActivity
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3; adb logcat -c
set_to() { adb shell am force-stop $P; printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><string name=\"theme\">$1</string><string name=\"wall\">DUNE</string><string name=\"wallLight\">$2</string><boolean name=\"skipSetup\" value=\"true\" /></map>" > /tmp/p.xml
  adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null; adb shell "mkdir -p /data/data/$P/shared_prefs; cp /data/local/tmp/p.xml $F; chown -R \$(stat -c %U:%G /data/data/$P) /data/data/$P/shared_prefs; restorecon -R /data/data/$P/shared_prefs"; adb shell input keyevent HOME; sleep 5; }
shot() { adb exec-out screencap -p > shots/$1.png; }
set_to WHITE WHALE; shot 1-home
adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 2; adb shell input keyevent HOME; sleep 1; shot 2-back
adb shell input swipe 540 1700 540 700 200; sleep 2; shot 3-apps; adb shell input keyevent HOME; sleep 1
adb shell input swipe 900 2050 900 2050 900; sleep 2; shot 4-settings; adb shell input keyevent HOME; sleep 1
adb shell input swipe 200 1300 950 1300 250; sleep 2; shot 5-news; adb shell input keyevent HOME; sleep 1
adb shell wm size 1968x2184; sleep 4; adb shell input keyevent HOME; sleep 2; shot 6-wide; adb shell wm size 1080x2520; sleep 2
set_to WHITE RIDGE; shot 7-ridge; set_to BLACK SNOW; shot 8-black
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
