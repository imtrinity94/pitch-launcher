#!/bin/bash
# Home over three difficult pictures: a hard edge, busy leaves, and a mid-blue sky with clouds. Folded, and one unfolded.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0; D=/data/data/$P
python3 -m pip install -q numpy pillow && python3 tools/photos.py /tmp/photos
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity $P/.MainActivity
adb shell appops set $P GET_USAGE_STATS allow; adb shell cmd notification allow_listener $P/$P.data.NoteService
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3
for a in com.android.settings com.google.android.deskclock com.android.chrome; do adb shell monkey -p $a -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 3; done
adb emu sms send 5550104477 "Hello, I have left the parcel with your neighbour"; sleep 4
adb logcat -c
for n in window leaves sky; do
  adb shell am force-stop $P
  printf '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map><string name="pics">%s|0.5|0.5|1.0|0.5|0.5|1.0|0</string><string name="pic">%s</string><boolean name="skipSetup" value="true" /></map>\n' $n $n > /tmp/p.xml
  adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null; adb push /tmp/photos/$n.jpg /data/local/tmp/$n.jpg >/dev/null
  adb shell "mkdir -p $D/shared_prefs $D/files/walls; cp /data/local/tmp/p.xml $D/shared_prefs/pitch.xml; cp /data/local/tmp/$n.jpg $D/files/walls/$n.jpg; chown -R \$(stat -c %U:%G $D) $D/shared_prefs $D/files; restorecon -R $D/shared_prefs $D/files"
  adb shell input keyevent HOME; sleep 7; adb shell input keyevent HOME; sleep 3; adb exec-out screencap -p > shots/$n.png
done
adb shell wm size 1968x2184; sleep 4; adb shell input keyevent HOME; sleep 3; adb exec-out screencap -p > shots/sky-unfolded.png
adb logcat -d -b crash > shots/crash.txt
if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
