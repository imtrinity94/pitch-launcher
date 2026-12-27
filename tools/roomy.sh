#!/bin/bash
# Home with ten recent and five pinned apps, two to a row and as one list, and the temperature chosen by hand.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0; D=/data/data/$P
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity $P/.MainActivity; adb shell appops set $P GET_USAGE_STATS allow; adb shell cmd notification allow_listener $P/$P.data.NoteService
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3; adb logcat -c
dump() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n'; }
shot() { adb exec-out screencap -p > shots/$1.png; }
tap() { XY=$(dump | grep "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); [ -n "$XY" ] && adb shell input tap $XY || { echo "No \"$1\" on screen"; BAD=1; }; sleep 1; }
for a in com.android.settings com.google.android.deskclock com.android.chrome com.google.android.gm com.google.android.dialer com.google.android.apps.maps com.google.android.youtube com.google.android.apps.photos com.google.android.calendar com.google.android.contacts com.google.android.apps.messaging; do adb shell monkey -p $a -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 1.5; done
adb emu sms send 5550104477 "Hello, I have left the parcel with your neighbour"; sleep 2
set_to() { # how many recent apps, more settings
  printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><int name=\"recents\" value=\"$1\" /><boolean name=\"skipSetup\" value=\"true\" />$2</map>" > /tmp/p.xml; adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null
  adb shell "am force-stop $P; mkdir -p $D/shared_prefs; cp /data/local/tmp/p.xml $D/shared_prefs/pitch.xml; chown -R \$(stat -c %U:%G $D) $D/shared_prefs; restorecon -R $D/shared_prefs; am force-stop $P"; adb shell input keyevent HOME; sleep 4; adb shell input keyevent HOME; sleep 1
}
set_to 10; sleep 8; shot 1-ten
# Five pinned apps by hand, so their keys are Pitch's own.
adb shell input swipe 900 1900 900 1900 900; sleep 3; shot 1-held; dump > shots/held.txt; dump | grep -q 'text="Default launcher"' || { echo "Long press on the empty space did not open Settings"; BAD=1; }
grep -q 'text="Pinned apps"' <(dump) || { adb shell input swipe 540 1900 540 1300 600; sleep 2; }; tap "Pinned apps"; for y in 420 560 700 840 980; do adb shell input tap 400 $y; sleep 0.4; done; shot 1-pins; adb shell input keyevent HOME; sleep 2; shot 2-ten-pinned
adb shell input swipe 900 1900 900 1900 900; sleep 2; for i in 1 2 3; do adb shell input swipe 540 1900 540 700 250; sleep 0.6; done; sleep 1; shot 3-settings
tap "Temperature on home"; shot 4-town; tap "Your town"; adb shell input text Delhi; sleep 5; shot 5-found; tap "National Capital Territory of Delhi, India"; sleep 5; shot 6-chosen
dump | grep -q 'text="Turn off"' || { echo "No town was chosen"; BAD=1; }
adb shell input keyevent HOME; sleep 2; shot 7-home; dump | grep -oE 'text="-?[0-9]+°"' | head -1 | tee shots/warm.txt; [ -s shots/warm.txt ] || { echo "No temperature on home"; BAD=1; }
adb shell settings put secure enabled_accessibility_services $P/$P.data.LockService; adb shell settings put secure accessibility_enabled 1; sleep 3; adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 3; adb shell input keyevent HOME; sleep 3 # Pitch sees what is allowed when it comes back.
for gap in 0.12 0.2 0.08; do adb shell "input tap 900 1900 & sleep $gap; input tap 900 1900"; sleep 3; adb shell dumpsys power | grep -m1 mWakefulness= | tee shots/twice.txt; grep -q Awake shots/twice.txt || break; done; grep -q Awake shots/twice.txt && { echo "A double tap on the empty space did not lock"; BAD=1; }
adb shell input keyevent WAKEUP; adb shell wm dismiss-keyguard; sleep 1; adb shell input keyevent HOME; sleep 1
adb shell wm size 1968x2184; sleep 4; shot 8-wide; adb shell wm size 1080x2520; sleep 3
W="<string name=\"town\">Delhi|India|28.65|77.23</string>"; PINS=$(adb shell cat $D/shared_prefs/pitch.xml | tr -d "\r" | tr "\n" "~" | grep -oE '<string name="pins">[^<]*</string>' | tr "~" "\n"); set_to 10 "$W$PINS<string name=\"theme\">WHITE</string><boolean name=\"pinIcons\" value=\"false\" />"; sleep 3; shot 8-light; set_to 6 "$W"; sleep 3; shot 9-list
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
