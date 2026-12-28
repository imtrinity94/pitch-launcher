#!/bin/bash
# Every weather symbol beside the temperature, on the black and the white page in turn, then the weather of now for a real town.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0; D=/data/data/$P
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity $P/.MainActivity; adb shell appops set $P GET_USAGE_STATS allow; adb shell cmd notification allow_listener $P/$P.data.NoteService
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3; adb logcat -c
dump() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n'; }
shot() { adb exec-out screencap -p > shots/$1.png; }
tap() { XY=$(dump | grep "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); [ -n "$XY" ] && adb shell input tap $XY || { echo "No \"$1\" on screen"; BAD=1; }; sleep 1; }
set_to() { # how many recent apps, more settings
  printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><int name=\"recents\" value=\"$1\" /><boolean name=\"skipSetup\" value=\"true\" />$2</map>" > /tmp/p.xml; adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null
  adb shell "am force-stop $P; mkdir -p $D/shared_prefs; cp /data/local/tmp/p.xml $D/shared_prefs/pitch.xml; chown -R \$(stat -c %U:%G $D) $D/shared_prefs; restorecon -R $D/shared_prefs; am force-stop $P"; adb shell input keyevent HOME; sleep 4; adb shell input keyevent HOME; sleep 1
}
T='<string name="town">Delhi|India|28.65|77.23</string><boolean name="fahrenheit" value="false" />'
air() { echo "$T<string name=\"sky\">$1</string><float name=\"warmth\" value=\"$2\" /><long name=\"warmthAt\" value=\"$(adb shell date +%s | tr -d '\r')000\" /><string name=\"theme\">$3</string>"; }
C=BLACK; for k in SUN MOON SOME_SUN SOME_MOON CLOUD FOG RAIN SNOW HAIL STORM; do set_to 6 "$(air $k -12 $C)"; shot sky-$k; [ $C = BLACK ] && C=WHITE || C=BLACK; done
adb shell wm size 1968x2184; sleep 4; shot sky-wide; adb shell wm size 1080x2520; sleep 3
set_to 10 "$T"; sleep 8; shot now; dump | grep -oE '(text="-?[0-9]+°"|content-desc="(Sunny|Clear|Partly cloudy|Cloudy|Fog|Rain|Snow|Hail|Storm)")' | tee shots/now.txt; [ "$(wc -l < shots/now.txt)" -ge 2 ] || { echo "No weather on home"; BAD=1; }
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
