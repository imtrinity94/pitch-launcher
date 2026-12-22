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
for w in Giant Leaf Rings; do
  home; adb shell input swipe 900 2050 900 2050 900; sleep 1; tap Wallpaper; [ $w = Giant ] && shot 4c-walls; [ $w = Giant ] || { adb shell input swipe 540 1900 540 700 400; sleep 2; }; tap $w; sleep 1; shot 4d-$w
done
home; adb shell input swipe 200 1300 950 1300 250; shot 5-feed; front "Feed"
home; adb shell wm size 1968x2184; sleep 4; home; shot 6-unfolded; front "Unfolded"
adb shell wm size 1080x2520; sleep 3; home; adb shell dumpsys accessibility | grep -i "bound services" ; adb shell "input tap 900 2050 & sleep 0.15; input tap 900 2050"; sleep 3
adb shell dumpsys power | grep -m1 mWakefulness= | tee shots/lock.txt
grep -q Awake shots/lock.txt && { echo "Double tap: still awake, app in front"; BAD=1; }
adb shell dumpsys wallpaper | head -40 > shots/wallpaper.txt
adb logcat -d -b crash > shots/crash.txt
if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
