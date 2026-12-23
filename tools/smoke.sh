#!/bin/bash
# Opens each page at the Fold 7's two screen sizes, saves pictures, and fails if the app crashed or a swipe opened an app.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell appops set $P GET_USAGE_STATS allow
adb shell cmd notification allow_listener $P/$P.data.NoteService
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell settings put secure enabled_accessibility_services $P/$P.data.LockService
adb shell settings put secure accessibility_enabled 1
adb shell cmd package set-home-activity $P/.MainActivity
adb shell wm size 1080x2520; adb shell wm density 420; sleep 2
for a in com.android.settings com.google.android.deskclock com.android.chrome; do adb shell monkey -p $a -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 3; done
adb logcat -c
shot() { sleep 2; adb exec-out screencap -p > shots/$1.png; }
home() { adb shell input keyevent HOME; sleep 2; }
where() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'; }
tap() { XY=$(where "$1"); [ -n "$XY" ] && adb shell input tap $XY || { echo "No \"$1\" on screen"; BAD=1; }; sleep 1; }
hold() { XY=$(where "$1"); [ -n "$XY" ] && adb shell input swipe $XY $XY 900 || { echo "No \"$1\" to hold"; BAD=1; }; sleep 1; }
front() { adb shell dumpsys activity activities | grep -m1 -E "topResumedActivity|mResumedActivity" | grep -q $P || { echo "$1: another app is in front"; BAD=1; }; }
sleep 3; home; sleep 12; home
hold Settings; shot 1-menu; tap "Pin to home"; hold Chrome; tap "Pin to home"; shot 2-home
XY=$(where Phone); [ -n "$XY" ] || XY="200 1700"; set -- $XY; adb shell input swipe $1 $2 $1 $(($2-700)) 250; shot 3-search; adb shell dumpsys input_method | grep -q "mInputShown=true" || { echo "Keyboard not in front"; BAD=1; }; front "Swipe up from an app"
adb shell input text se; shot 4-typed; front "Typing"
home; adb shell input swipe 900 1900 900 1200 200; sleep 2; adb exec-out screencap -p > shots/4b-keyboard.png
# The clock page, then one of the owner's pictures. The picture is put in place directly, because the system's chooser can't be driven from here.
home; adb shell input swipe 200 300 200 300 900; sleep 1; shot 4c-clock; front "Clock page"
tap Stacked; tap "Two tone"; shot 4d-stacked; tap "In words"; tap Outline; tap Large; shot 4e-words; home; shot 4f-home-words
adb root >/dev/null; adb wait-for-device; sleep 3; D=/data/data/$P; adb shell am force-stop $P; adb push tools/test-picture.jpg /data/local/tmp/t1.jpg >/dev/null
adb shell "mkdir -p $D/files/walls; cp /data/local/tmp/t1.jpg $D/files/walls/t1.jpg; chown -R \$(stat -c %U:%G $D) $D/files; restorecon -R $D/files; sed -i 's#</map>#<string name=\"pics\">t1|0.5|0.5|1.0|0.5|0.5|1.0|0</string><string name=\"pic\">t1</string></map>#; s#>WORDS<#>LINE<#; s#>OUTLINE<#>SOLID<#' $D/shared_prefs/pitch.xml"
adb shell settings put secure enabled_accessibility_services $P/$P.data.LockService; adb shell settings put secure accessibility_enabled 1
home; sleep 6; home; sleep 3; shot 4g-picture; front "Picture"
adb shell input swipe 900 2150 900 2150 900; sleep 1; tap Wallpaper; shot 4h-walls; tap Yours; sleep 2; shot 4i-place; adb shell input swipe 300 1200 700 1200 400; sleep 1; tap Strong; sleep 1; shot 4j-moved; tap "Use picture"; sleep 2; shot 4k-used; front "Placing"
home; adb shell input swipe 200 1300 950 1300 250; shot 5-feed; front "Feed"
home; adb shell wm size 1968x2184; sleep 4; home; shot 6-unfolded; front "Unfolded"
adb shell wm size 1080x2520; sleep 3; home; adb shell dumpsys accessibility | grep -i "bound services" ; adb shell "input tap 900 2050 & sleep 0.15; input tap 900 2050"; sleep 3
adb shell dumpsys power | grep -m1 mWakefulness= | tee shots/lock.txt
grep -q Awake shots/lock.txt && { echo "Double tap: still awake, app in front"; BAD=1; }
adb shell dumpsys wallpaper | head -40 > shots/wallpaper.txt
adb logcat -d -b crash > shots/crash.txt
if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
