#!/bin/bash
# Set alarm: it starts at the time it is now, a tap goes to the next five minutes, and holding runs on.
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
adb logcat -c
set_to WHITE DUNE SNOW
time_now() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n' | grep -oiE 'text="[0-9]+:[0-9]+ [ap]m"' | head -1; }
echo "phone says $(adb shell date '+%l:%M %p')"; tap "Set alarm"; echo "starts at $(time_now)"; shot alarm-1-start
P1=$(where "+"); M1=$(where "−")
adb shell input tap $P1; sleep 1; echo "one tap on +: $(time_now)"; adb shell input tap $P1; sleep 1; echo "two: $(time_now)"
adb shell input tap $M1; sleep 1; echo "one tap on -: $(time_now)"
adb shell input swipe $P1 $P1 1200; sleep 1; echo "+ held 1.2 s: $(time_now)"; adb shell input swipe $P1 $P1 4000; sleep 1; echo "+ held 4 s: $(time_now)"; shot alarm-2-held
adb shell input swipe $M1 $M1 2500; sleep 1; echo "- held 2.5 s: $(time_now)"
tap Cancel; tap "Set alarm"; echo "opened again: $(time_now)"; tap Set; sleep 3; shot alarm-3-set; adb shell input keyevent HOME; sleep 3; shot alarm-4-home
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
