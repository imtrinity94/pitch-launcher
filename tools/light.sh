#!/bin/bash
# The top bar over a bright wallpaper, the wallpapers for the white page, a live change of colour, and search for people and messages.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity $P/.MainActivity
adb shell pm grant $P android.permission.READ_CONTACTS; adb shell pm grant $P android.permission.READ_SMS
adb shell appops set $P GET_USAGE_STATS allow; adb shell cmd notification allow_listener $P/$P.data.NoteService
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3
# A made-up person and message.
adb shell "content insert --uri content://com.android.contacts/raw_contacts --bind account_type:n: --bind account_name:n:"
ID=$(adb shell content query --uri content://com.android.contacts/raw_contacts --projection _id | grep -oP '_id=\K[0-9]+' | tail -1)
adb shell "content insert --uri content://com.android.contacts/data --bind raw_contact_id:i:$ID --bind mimetype:s:vnd.android.cursor.item/name --bind data1:s:'Parvati Sample'"
adb shell "content insert --uri content://com.android.contacts/data --bind raw_contact_id:i:$ID --bind mimetype:s:vnd.android.cursor.item/phone_v2 --bind data1:s:'+15550104477' --bind data2:i:2"
adb emu sms send 5550104477 "Hello, I have left the parcel with your neighbour at number twelve"; sleep 4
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
set_to BLACK GIANT SNOW; shot b1-giant
adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 3; adb shell input keyevent HOME; sleep 2; shot b2-back-from-settings
adb shell input swipe 900 1900 900 1200 200; sleep 3; adb shell input text par; sleep 2; shot b3-search
adb shell input keyevent HOME; sleep 2; adb shell input swipe 900 2150 900 2150 900; sleep 1; shot b4-settings; adb shell input swipe 540 1900 540 900 400; sleep 2; tap White; shot b5-switched; adb shell input keyevent HOME; sleep 2; shot b6-snow
adb shell input swipe 900 1900 900 1200 200; sleep 4; shot b7-white-search
adb shell input keyevent HOME; sleep 2; adb shell input swipe 900 1950 900 1950 900; sleep 1; tap Wallpaper; shot b8-walls
for w in ECLIPSE RIDGE CURRENT POPPY; do set_to WHITE DUNE $w; shot c-$w; done
set_to WHITE DUNE CORAL; shot e1-coral
adb shell input swipe 900 2150 900 2150 900; sleep 1; adb shell input swipe 540 1900 540 1000 400; sleep 2; shot e2-setting; tap "On black"; shot e3-chosen; sleep 4; shot e3b-later; adb shell dumpsys window | grep -iE "appearance|mCurrentFocus" > shots/bars.txt; tap "On white"; sleep 2; shot e3c-white-again; tap "On black"; sleep 2; shot e3d-black-again
adb shell input keyevent HOME; sleep 2; shot e4-black-bar; adb shell input swipe 900 1900 900 1200 200; sleep 3; shot e5-black-bar-apps; adb shell input keyevent HOME; sleep 1
adb shell wm size 1968x2184; sleep 4; adb shell input keyevent HOME; sleep 2; shot d-unfolded
adb logcat -d -b crash > shots/crash.txt
if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
