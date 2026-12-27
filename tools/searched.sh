#!/bin/bash
# Opens five apps through search, and looks at the row of the last four above all apps.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity $P/.MainActivity
adb shell wm size 1080x2520; adb shell wm density 420; sleep 2; adb logcat -c
dump() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n'; }
shot() { adb exec-out screencap -p > shots/$1.png; }
up() { adb shell input keyevent HOME; sleep 2; adb shell input swipe 900 2000 900 1100 200; sleep 3; }
tap() { XY=$(dump | grep "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); [ -n "$XY" ] && adb shell input tap $XY || { echo "No \"$1\" on screen"; BAD=1; }; sleep 2; }
has() { dump | grep -q "text=\"Last searched\"" && R=yes || R=no; [ $R = $2 ] || { echo "$1: row there is $R, not $2"; BAD=1; }; }
# The app names in the order they stand on the page.
names() { dump | grep -oE 'content-desc="[^"]+"' | grep -v '"Search"' | head -${1:-4} | cut -d'"' -f2 | paste -sd, ; }
adb shell input keyevent HOME; sleep 6
up; has "Before any search" no; shot 0-none
for w in clock chrome settings phone gmail; do up; adb shell input text $w; sleep 2; adb shell input keyevent ENTER; sleep 4; adb shell dumpsys activity activities | grep -m1 -E "topResumedActivity|mResumedActivity" | grep -q $P && { echo "$w did not open"; BAD=1; }; done
up; has "After five" yes; shot 1-four; N=$(names); echo "After five: $N"; [ "$N" = "Gmail,Phone,Settings,Chrome" ] || { echo "Not the last four, newest first"; BAD=1; }
adb shell input text m; sleep 2; has "While typing" no; shot 2-typing
adb shell am force-stop $P; sleep 3; up; has "After a restart" yes
adb shell wm size 1968x2184; sleep 4; up; adb shell input keyevent HOME; sleep 2; adb shell input swipe 900 1700 900 800 200; sleep 3; shot 3-wide; adb shell wm size 1080x2520; sleep 4
# With names and the letters at the side.
adb root >/dev/null; adb wait-for-device; sleep 3; D=/data/data/$P
adb shell "am force-stop $P; grep -q appLook $D/shared_prefs/pitch.xml || sed -i 's#</map>#<string name=\"appLook\">NAMES</string></map>#' $D/shared_prefs/pitch.xml; am force-stop $P"; sleep 3
up; has "With names" yes; shot 4-names; adb shell input tap 1050 1400; sleep 2; shot 5-letter
up; tap Clear; has "After Clear" no; shot 6-cleared; up; has "Opened again after Clear" no
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
