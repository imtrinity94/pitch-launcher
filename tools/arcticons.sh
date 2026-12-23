#!/bin/bash
# Shows Pitch with the Arcticons icon pack on a black and a white page, saves pictures, and fails if the app crashed.
# Arcticons is by the Arcticons Team: icons CC BY-SA 4.0, app GPL-3.0. It is fetched from F-Droid and not kept here.
P=com.imtrinity94.pitch; A=com.donnnno.arcticons; mkdir -p shots; BAD=0
V=$(curl -fsSL https://f-droid.org/api/v1/packages/$A | grep -oP '"suggestedVersionCode":\s*\K[0-9]+')
curl -fsSL -o /tmp/arcticons.apk "https://f-droid.org/repo/${A}_$V.apk" || { echo "Could not fetch Arcticons $V"; exit 1; }
adb install -r app/build/outputs/apk/release/app-release.apk; adb install -r /tmp/arcticons.apk
adb shell cmd package set-home-activity $P/.MainActivity
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3
F=/data/data/$P/shared_prefs/pitch.xml
set_to() { # theme icons tint list
  adb shell am force-stop $P
  printf '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map><string name="theme">%s</string><string name="icons">%s</string><boolean name="iconTint" value="%s" /><string name="appLook">%s</string><boolean name="skipSetup" value="true" /></map>\n' "$1" "$2" "$3" "$4" > /tmp/p.xml
  adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null
  adb shell "mkdir -p /data/data/$P/shared_prefs; cp /data/local/tmp/p.xml $F; chown -R \$(stat -c %U:%G /data/data/$P) /data/data/$P/shared_prefs; restorecon -R /data/data/$P/shared_prefs"
  adb shell input keyevent HOME; sleep 7; adb shell input keyevent HOME; sleep 2
}
up() { adb shell input swipe 900 1900 900 1200 200; sleep 3; adb shell input swipe 540 1300 540 1200 300; sleep 2; }
shot() { adb exec-out screencap -p > shots/$1.png; }
adb logcat -c
set_to BLACK $A false COLOUR; up; shot a1-black-ink
set_to WHITE $A false COLOUR; up; shot a2-white-ink
set_to BLACK $A true COLOUR; up; shot a3-black-colour
set_to WHITE $A true COLOUR; up; shot a4-white-colour
set_to WHITE $A false NAMES; up; shot a5-white-names
set_to WHITE "" false COLOUR; up; shot a6-white-symbols
adb logcat -d -b crash > shots/crash.txt
if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
