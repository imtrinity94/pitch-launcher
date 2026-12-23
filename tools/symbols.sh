#!/bin/bash
# Shows Pitch's own symbols in colour and in one ink, on both pages, saves pictures, and fails if the app crashed.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity $P/.MainActivity
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3
F=/data/data/$P/shared_prefs/pitch.xml
set_to() { # theme icons tint list
  adb shell am force-stop $P
  printf '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map><string name="theme">%s</string><string name="icons">%s</string><boolean name="symbolInk" value="%s" /><string name="appLook">%s</string><boolean name="skipSetup" value="true" /></map>\n' "$1" "$2" "$3" "$4" > /tmp/p.xml
  adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null
  adb shell "mkdir -p /data/data/$P/shared_prefs; cp /data/local/tmp/p.xml $F; chown -R \$(stat -c %U:%G /data/data/$P) /data/data/$P/shared_prefs; restorecon -R /data/data/$P/shared_prefs"
  adb shell input keyevent HOME; sleep 7; adb shell input keyevent HOME; sleep 2
}
up() { adb shell input swipe 900 1900 900 1200 200; sleep 3; adb shell input swipe 540 1300 540 1200 300; sleep 2; }
shot() { adb exec-out screencap -p > shots/$1.png; }
adb logcat -c
set_to WHITE "" false NAMES; up; shot y1-white-names
set_to WHITE "" false COLOUR; up; shot y2-white-colour
set_to WHITE "" true COLOUR; up; shot y3-white-ink
set_to BLACK "" false COLOUR; up; shot y4-black-colour
set_to BLACK "" true COLOUR; up; shot y5-black-ink
adb logcat -d -b crash > shots/crash.txt
if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
