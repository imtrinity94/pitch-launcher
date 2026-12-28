#!/bin/bash
# The colour of the phone's own top bar in the half minute after a switch between black and white, folded and unfolded.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity $P/.MainActivity
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3
F=/data/data/$P/shared_prefs/pitch.xml
set_to() { # theme black-wall white-wall
  adb shell am force-stop $P
  printf '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map><string name="theme">%s</string><string name="wall">%s</string><string name="wallLight">%s</string><boolean name="skipSetup" value="true" /></map>\n' "$1" "$2" "$3" > /tmp/p.xml
  adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null
  adb shell "mkdir -p /data/data/$P/shared_prefs; cp /data/local/tmp/p.xml $F; chown -R \$(stat -c %U:%G /data/data/$P) /data/data/$P/shared_prefs; restorecon -R /data/data/$P/shared_prefs"
  adb shell input keyevent HOME; sleep 6; adb shell input keyevent HOME; sleep 2
}
shot() { adb exec-out screencap -p > shots/$1.png; }
where() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'; }
tap() { XY=$(where "$1"); [ -n "$XY" ] && adb shell input tap $XY || { echo "No \"$1\" on screen"; BAD=1; }; sleep 1; }
bar() { # name, dark or white icons
  shot $1; A=$(adb shell dumpsys window windows | grep -A40 "Window #.*$P/$P.MainActivity" | grep -o "apr=[A-Z_ ]*" | head -1); echo "$1 wants $2: $A" | tee -a shots/bar.txt
  # After a switch the list can still name the window that was replaced, so black is checked by eye.
  [ $2 = white ] || [[ $A == *LIGHT_STATUS_BARS* ]] || BAD=1
}
adb logcat -c
set_to BLACK DUNE SNOW; adb shell input swipe 900 2150 900 2150 900; sleep 2; adb shell input swipe 540 1900 540 900 400; sleep 2
for n in 1 2 3; do
  tap White; bar $n-white-a dark; sleep 4; bar $n-white-b dark; sleep 10; bar $n-white-c dark; adb shell dumpsys wallpaper | grep -m2 -iE "mWallpaperId|colors" | cut -c1-160
  tap Black; sleep 3; bar $n-black white
done
tap White; adb shell input keyevent HOME; sleep 1; bar 4-home dark; sleep 8; bar 4-home-later dark
adb shell wm size 1968x2184; sleep 6; bar 5-wide dark
adb shell wm size 1080x2520; sleep 3
# A cold start in the phone's dark mode, photographed at once, then a return from another app.
adb shell cmd uimode night yes; adb shell am force-stop $P; adb shell input keyevent HOME; for k in 1 2 3 4 5 6; do shot 6-start-$k; done; sleep 3; bar 6-start-later dark
adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 3; adb shell input keyevent HOME; sleep 5; bar 7-back dark
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
