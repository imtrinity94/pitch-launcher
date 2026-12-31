#!/bin/bash
# The year circle on the unfolded home: in July, on 1 January and on 31 December, both pages, with and without recent apps, and never folded.
P=com.imtrinity94.pitch; D=/data/data/$P; mkdir -p shots; BAD=0
adb install -r app/build/outputs/apk/release/app-release.apk; adb shell cmd package set-home-activity $P/.MainActivity; adb shell appops set $P GET_USAGE_STATS allow
adb root; adb wait-for-device; sleep 3; adb shell settings put global auto_time 0; adb logcat -c
day() { adb shell date $1 >/dev/null; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null 2>&1; }
shot() { adb exec-out screencap -p > shots/$1.png; }
words() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb exec-out cat /sdcard/u.xml | grep -oE "Day [0-9]+ of [0-9]+, [0-9]+ days? left"; }
want() { w=$(words); echo "RESULT $1: $w"; [ "$w" = "$2" ] || { echo "::error::$1 should say: $2"; BAD=1; }; }
set_to() { adb shell am force-stop $P; printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><int name=\"recents\" value=\"10\" /><boolean name=\"skipSetup\" value=\"true\" /><string name=\"todo\">0Call the bank&#10;0Book train tickets</string>$1</map>" > /tmp/p.xml
  adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null; adb shell "mkdir -p $D/shared_prefs; cp /data/local/tmp/p.xml $D/shared_prefs/pitch.xml; chown -R \$(stat -c %U:%G $D) $D/shared_prefs; restorecon -R $D/shared_prefs"; adb shell input keyevent HOME; sleep 4; adb shell input keyevent HOME; sleep 2; }
Y='<boolean name="year" value="true" />'
adb shell wm size 1968x2184; adb shell wm density 420; day 071909402027; sleep 3
set_to "$Y"; shot 1-no-recent; want "July, no recent apps" "Day 200 of 365, 165 days left"
for a in com.google.android.deskclock com.android.chrome com.google.android.gm com.google.android.dialer com.google.android.apps.maps com.google.android.youtube com.google.android.apps.photos com.google.android.calendar com.google.android.apps.messaging; do adb shell monkey -p $a -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 1.5; done
set_to "$Y<string name=\"theme\">BLACK</string><string name=\"wall\">MOON</string>"; shot 2-black; want "July, black" "Day 200 of 365, 165 days left"
set_to "$Y<string name=\"theme\">WHITE</string><string name=\"wallLight\">RIDGE</string>"; shot 3-white; want "July, white" "Day 200 of 365, 165 days left"
set_to "$Y<string name=\"theme\">BLACK</string><string name=\"wall\">DUNE</string>"; shot 4-dune
day 010109402027; set_to "$Y"; shot 5-first; want "1 January" "Day 1 of 365, 364 days left"
day 123109402028; set_to "$Y"; shot 6-last; want "31 December 2028" "Day 366 of 366, 0 days left"
set_to ""; want "Switched off" ""
adb shell wm size 1080x2520; sleep 3; set_to "$Y"; shot 7-folded; want "Folded" ""
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
