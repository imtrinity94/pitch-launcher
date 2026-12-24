#!/bin/bash
# The unfolded page with few and many tasks, and films of the top bar on coming back.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity $P/.MainActivity
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3
F=/data/data/$P/shared_prefs/pitch.xml
adb shell appops set $P GET_USAGE_STATS allow
set_to() { # how many tasks
  T=""; for i in $(seq 1 $1); do T="${T}0Task number $i&#10;"; done
  printf '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map><string name="theme">WHITE</string><string name="wallLight">SNOW</string><string name="todo">%s</string><boolean name="skipSetup" value="true" /></map>\n' "$T" > /tmp/p.xml
  adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null
  # Android starts a home app again at once, and it would write over the new file. So stop, copy and stop in one go.
  adb shell "am force-stop $P; mkdir -p /data/data/$P/shared_prefs; cp /data/local/tmp/p.xml $F; chown -R \$(stat -c %U:%G /data/data/$P) /data/data/$P/shared_prefs; restorecon -R /data/data/$P/shared_prefs; am force-stop $P"
  adb shell input keyevent HOME; sleep 5; adb shell input keyevent HOME; sleep 2
}
shot() { adb exec-out screencap -p > shots/$1.png; }
where() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'; }
tap() { XY=$(where "$1"); [ -n "$XY" ] && adb shell input tap $XY || { echo "No \"$1\" on screen"; BAD=1; }; sleep 1; }
adb logcat -c; set_to 0
for a in com.android.settings com.android.chrome com.google.android.deskclock com.google.android.gm com.google.android.dialer; do adb shell monkey -p $a -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 2; done; adb shell input keyevent HOME; sleep 2
set_to 12; shot folded-12; adb shell wm size 1968x2184; sleep 4
for n in 0 2 12; do set_to $n; shot wide-$n; done
tap "[0-9]* more"; sleep 2; shot wide-12-all; adb shell input keyevent BACK; sleep 1; adb shell input keyevent BACK
adb shell wm size 1080x2520; sleep 3; for s in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $s 1; done
film() {
  adb shell input keyevent HOME; sleep 5; adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 3
  adb shell screenrecord --time-limit 8 --bit-rate 12000000 /sdcard/$1.mp4 & sleep 1.5; adb shell input keyevent HOME; wait $!; sleep 1; adb pull /sdcard/$1.mp4 shots/$1.mp4 >/dev/null
}
asks() { adb shell dumpsys window windows | grep -A40 "Window #.*$P/$P.MainActivity" | grep -o "apr=[A-Z_ ]*" | head -1; }
set_to 2; echo "on home: $(asks)"; adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 4; echo "behind Settings: $(asks)"; adb shell input keyevent HOME; sleep 3; echo "back: $(asks)"
film bar-0; film bar-1; adb shell wm size 1968x2184; sleep 4; echo "unfolded: $(asks)"; adb shell wm size 1080x2520; sleep 4; echo "folded: $(asks)"
adb shell input keyevent SLEEP; sleep 2; adb shell input keyevent WAKEUP; sleep 2; adb shell wm dismiss-keyguard; sleep 3; echo "unlocked: $(asks)"; shot bar-unlocked
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
