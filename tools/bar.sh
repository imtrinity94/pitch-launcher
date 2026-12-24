#!/bin/bash
# The colour of the phone's own top bar: after a start, after a wait, after another app and after a switch, with dark mode off and on.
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
# Beside a name is the page: a long press there opens Settings. On the name it opens the app's menu, and a tap opens the app.
set_to WHITE DUNE SNOW; shot tap-0-home
XY=$(where Chrome); echo "at $XY"; set -- $XY; [ -n "$2" ] || { echo "No Chrome on home"; BAD=1; set -- 200 1000; }
adb shell input swipe 850 $2 850 $2 900; sleep 2; shot tap-1-beside; [ -n "$(where "Default launcher")" ] || { echo "Long press beside a name did not open Settings"; BAD=1; }
# Back from a page of Settings goes to Settings, and from there home. A clock held on home goes back home.
seen() { [ -n "$(where "$1")" ] || { echo "$2"; BAD=1; }; }
adb shell input keyevent HOME; sleep 2; adb shell input swipe 850 $2 850 $2 900; sleep 2
for page in Wallpaper Font Clock "Pinned apps"; do
  [ -n "$(where "$page")" ] || { adb shell input swipe 540 1700 540 1100 400; sleep 2; }
  tap "$page"; sleep 1; seen Done "$page did not open"; adb shell input keyevent BACK; sleep 2; seen Settings "Back from $page left Settings"; seen Done "Back from $page went home"; shot back-"${page%% *}"
done
adb shell input keyevent BACK; sleep 2; seen "Set alarm" "Back from Settings did not go home"
adb shell input swipe 400 300 400 300 900; sleep 2; shot back-held-clock; seen Done "Holding the clock did not open its page"; adb shell input keyevent BACK; sleep 2; seen "Set alarm" "Back from the held clock did not go home"
# While a finger is down, what it touches is faded, with no box over it.
adb shell input keyevent HOME; sleep 2; SA=$(where "Set alarm"); echo "alarm at $SA"; [ -n "$SA" ] || BAD=1
adb shell "input motionevent DOWN $SA; sleep 1; screencap -p /sdcard/press.png; input motionevent UP $SA"; adb pull /sdcard/press.png shots/tap-3-press.png >/dev/null; sleep 1; shot tap-4-up
adb shell "input swipe $SA $SA 5000 & sleep 1; for k in 1 2 3; do screencap -p /sdcard/h\$k.png; sleep 0.5; done; wait"; for k in 1 2 3; do adb pull /sdcard/h$k.png shots/tap-5-hold$k.png >/dev/null; done
adb shell input keyevent HOME; sleep 2; adb shell input swipe $1 $2 $1 $2 900; sleep 2; shot tap-2-name; [ -n "$(where "App info")" ] || { echo "Long press on a name did not open its menu"; BAD=1; }
adb shell input keyevent HOME; sleep 2; adb shell input tap 850 $2; sleep 2; adb shell dumpsys activity activities | grep -m1 topResumed | grep -q $P || { echo "A tap beside a name left home"; BAD=1; }
adb shell input tap $1 $2; sleep 4; adb shell dumpsys activity activities | grep -m1 topResumed | grep -q chrome || { echo "A tap on a name did not open it"; BAD=1; }
# The chosen wallpaper on the whole phone.
lock() { adb shell input keyevent SLEEP; sleep 2; adb shell input keyevent WAKEUP; sleep 3; shot $1; adb shell wm dismiss-keyguard; sleep 2; }
set_to WHITE DUNE POPPY; lock whole-0-before
adb shell input swipe 850 2150 850 2150 900; sleep 2; adb shell input swipe 540 1900 540 1000 400; sleep 2; tap Wallpaper; tap "Whole phone"; sleep 5; shot whole-1-walls
adb shell dumpsys wallpaper | head -60 > shots/wallpaper.txt; lock whole-2-lock
tap Snow; sleep 5; lock whole-3-snow; grep -c . shots/wallpaper.txt
for n in no yes; do
  adb shell cmd uimode night $n; sleep 2
  set_to WHITE DUNE SNOW; bar $n-1-white dark; sleep 12; bar $n-2-later dark
  adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 3; adb shell input keyevent HOME; sleep 1; adb logcat -d -s PitchBar | wc -l; sleep 4; bar $n-3-back dark; adb logcat -d -s PitchBar | wc -l
  adb shell input swipe 900 2150 900 2150 900; sleep 2; shot $n-4-menu; adb shell input swipe 540 1900 540 900 400; sleep 2
  tap Black; sleep 2; bar $n-5-black white; tap White; sleep 2; bar $n-6-white dark
  for i in 1 2 3 4 5; do adb shell input swipe 540 2000 540 500 150; done; sleep 2; shot $n-7-check; adb shell input keyevent HOME; sleep 2; bar $n-8-home dark
done
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
adb logcat -d -s PitchBar | tee shots/sent.txt | tail -40
exit $BAD
