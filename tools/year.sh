#!/bin/bash
# The year on the unfolded home, as months and as a gauge: in July, on 1 January and on 31 December, both pages, with and without recent apps, and never folded.
P=com.imtrinity94.pitch; D=/data/data/$P; mkdir -p shots; BAD=0
adb install -r app/build/outputs/apk/release/app-release.apk; adb shell cmd package set-home-activity $P/.MainActivity; adb shell appops set $P GET_USAGE_STATS allow
adb root; adb wait-for-device; sleep 3; adb shell settings put global auto_time 0; adb logcat -c
day() { adb shell date $1 >/dev/null; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null 2>&1; }
shot() { adb exec-out screencap -p > shots/$1.png; }
words() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb exec-out cat /sdcard/u.xml | grep -oE "(Day [0-9]+ of [0-9]+|[0-9]+[.][0-9]+% of the year gone), [0-9]+ days? left"; }
want() { w=$(words); echo "RESULT $1: $w"; [ "$w" = "$2" ] || { echo "::error::$1 should say: $2"; BAD=1; }; }
set_to() { adb shell am force-stop $P; printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><int name=\"recents\" value=\"10\" /><boolean name=\"skipSetup\" value=\"true\" /><string name=\"todo\">0Call the bank&#10;0Book train tickets</string>$1</map>" > /tmp/p.xml
  adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null; adb shell "mkdir -p $D/shared_prefs; cp /data/local/tmp/p.xml $D/shared_prefs/pitch.xml; chown -R \$(stat -c %U:%G $D) $D/shared_prefs; restorecon -R $D/shared_prefs"; adb shell input keyevent HOME; sleep 4; adb shell input keyevent HOME; sleep 2; }
Y='<boolean name="year" value="true" />'
adb shell wm size 1968x2184; adb shell wm density 420; day 071909402027; sleep 3
for a in com.google.android.deskclock com.android.chrome com.google.android.gm com.google.android.dialer com.google.android.apps.maps com.google.android.youtube com.google.android.apps.photos com.google.android.calendar com.google.android.apps.messaging; do adb shell monkey -p $a -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 1.5; done
G='<string name="yearLook">GAUGE</string>'
B='<string name="theme">BLACK</string>'; W='<string name="theme">WHITE</string><string name="wallLight">'
set_to "$Y$B"; shot 1-months; want "Months, kept from 0.8.17" "Day 200 of 365, 165 days left"
set_to "$G$B<string name=\"wall\">COMET</string>"; shot 2-gauge-black; want "Gauge, black" "54.63% of the year gone, 165 days left"
set_to "$G${W}WHALE</string>"; shot 3-gauge-white; want "Gauge, white" "54.63% of the year gone, 165 days left"
# It goes up by itself while home is open.
day 071910302027; sleep 62; want "Gauge, 50 minutes later" "54.64% of the year gone, 165 days left"
for f in ENGINEER CLEAN EDITORIAL NOVEL FASHION ROUND POSTER WIDE TERMINAL; do set_to "$G$B<string name=\"letters\">$f</string>"; shot t-$f; done
day 010109402027; set_to "$G$B"; shot 4-first; want "1 January" "0.11% of the year gone, 364 days left"
day 123109402028; set_to "$G$B"; shot 5-last; want "31 December 2028" "99.83% of the year gone, 0 days left"
set_to "$Y<string name=\"yearLook\">OFF</string>"; want "Switched off" ""
# Chosen by hand in Settings.
adb shell input swipe 300 1300 300 1300 900; sleep 3
find_it() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb exec-out cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'; }
for n in 1 2 3 4 5 6 7 8; do XY=$(find_it Gauge); [ -n "$XY" ] && break; adb shell input swipe 980 1700 980 900 400; sleep 1; done
[ -n "$XY" ] && adb shell input tap $XY; sleep 1; shot 6-settings; adb shell input keyevent HOME; sleep 3; want "Chosen in Settings" "99.83% of the year gone, 0 days left"
adb shell wm size 1080x2520; sleep 3; set_to "$G"; want "Folded" ""
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
