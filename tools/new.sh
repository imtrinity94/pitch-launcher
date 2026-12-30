#!/bin/bash
# The New pill on apps installed after Pitch, in both colours, with and without names, and its setting.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0; D=/data/data/$P
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity $P/.MainActivity; adb shell appops set $P GET_USAGE_STATS allow; adb shell cmd notification allow_listener $P/$P.data.NoteService
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3; adb logcat -c
dump() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n'; }
shot() { adb exec-out screencap -p > shots/$1.png; }
tap() { XY=$(dump | grep "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); [ -n "$XY" ] && adb shell input tap $XY || { echo "No \"$1\" on screen"; BAD=1; }; sleep 1; }
D=/data/data/$P
get() { T=$(curl -sSI https://github.com/imtrinity94/$1/releases/latest | grep -i '^location' | tr -d '\r' | sed 's#.*/##'); A=$(curl -sSf https://github.com/imtrinity94/$1/releases/expanded_assets/$T | grep -oE '/imtrinity94/[^"]+\.apk' | head -1); curl -sSfL -o /tmp/$2.apk "https://github.com$A" && adb install -r /tmp/$2.apk; }
get The-Hinge-Times a; get palmrest-android-keyboard b; get rubble-guard-game c
# Taken away and put back, the phone's own apps count as newly installed too.
for a in com.google.android.gm com.google.android.youtube com.google.android.apps.maps com.google.android.apps.photos; do adb shell pm uninstall --user 0 $a; adb shell cmd package install-existing --user 0 $a; done
set_to() { printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><boolean name=\"skipSetup\" value=\"true\" />$1</map>" > /tmp/p.xml; adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null
  adb shell "am force-stop $P; mkdir -p $D/shared_prefs; cp /data/local/tmp/p.xml $D/shared_prefs/pitch.xml; chown -R \$(stat -c %U:%G $D) $D/shared_prefs; restorecon -R $D/shared_prefs; am force-stop $P"; adb shell input keyevent HOME; sleep 6; }
up() { adb shell input keyevent HOME; sleep 2; adb shell input swipe 900 2000 900 1100 200; sleep 3; adb shell input swipe 540 1300 540 1200 300; sleep 2; }
new() { N=$(dump | grep -oE 'content-desc="[^"]+, new"' | sort -u | wc -l); echo "$1: $N new" | tee -a shots/new.txt; { [ $2 = 0 ] && [ $N = 0 ]; } || { [ $2 != 0 ] && [ $N -ge $2 ]; } || { echo "$1 should show $2 or more"; BAD=1; }; }
for c in BLACK WHITE; do for l in COLOUR NAMES; do set_to "<string name=\"theme\">$c</string><string name=\"appLook\">$l</string>"; up; shot $c-$l; new $c-$l 3; done
  set_to "<string name=\"theme\">$c</string><string name=\"icons\">own</string>"; up; shot $c-own; new $c-own 3
  set_to "<string name=\"theme\">$c</string><string name=\"icons\">own</string><string name=\"appLook\">NAMES</string>"; up; shot $c-own-names
done
adb shell wm size 1968x2184; sleep 4; adb shell input keyevent HOME; sleep 2; adb shell input swipe 900 1700 900 800 200; sleep 3; shot wide; adb shell wm size 1080x2520; sleep 4
adb shell input keyevent HOME; sleep 2; adb shell input swipe 900 2150 900 2150 900; sleep 2
for i in 1 2 3 4; do dump | grep -q 'text="New pill in all apps"' && break; adb shell input swipe 540 1900 540 1200 500; sleep 1; done; shot set-1
at() { adb shell input tap $(dump | grep "content-desc=\"$1, New pill" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); sleep 1; }
at "More days"; at "More days"; shot set-3; dump | grep -q 'text="3 days"' || { echo "Plus did not count to 3"; BAD=1; }
for i in 1 2 3 4; do at "Fewer days"; done; dump | grep -q 'text="Off"' || { echo "Minus did not reach Off"; BAD=1; }; up; new off 0
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
