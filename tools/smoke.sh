#!/bin/bash
# Opens each page at the Fold 7's two screen sizes, saves pictures, and fails if the app crashed.
P=com.imtrinity94.pitch; mkdir -p shots
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell appops set $P GET_USAGE_STATS allow
adb shell cmd notification allow_listener $P/$P.data.NoteService
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell cmd package set-home-activity $P/.MainActivity
adb shell wm size 1080x2520; adb shell wm density 420; sleep 2
for a in com.android.settings com.google.android.deskclock com.android.chrome; do adb shell monkey -p $a -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 3; done
adb logcat -c
shot() { sleep 3; adb exec-out screencap -p > shots/$1.png; }
adb shell cmd notification post -S messaging --conversation Neha --message Neha:'Reaching by nine' t1 hello >/dev/null 2>&1
adb shell input keyevent HOME; sleep 5; shot 1-home
adb shell input swipe 540 1700 540 900 250; shot 2-search
adb shell input text se; shot 3-typed
adb shell input keyevent HOME; sleep 1; adb shell input swipe 200 1300 950 1300 250; shot 4-feed
adb shell input keyevent HOME; sleep 2; adb shell wm size 1968x2184; adb shell wm density 420; sleep 4; adb shell input keyevent HOME; shot 5-unfolded
adb logcat -d -b crash > shots/crash.txt
adb shell pidof $P > shots/pid.txt
if grep -q $P shots/crash.txt; then cat shots/crash.txt; exit 1; fi
