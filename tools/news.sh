#!/bin/bash
# The Hinge Times page with real stories, in four font styles on both pages.
P=com.imtrinity94.pitch; H=com.imtrinity94.hingetimes; mkdir -p shots; BAD=0; F=/data/data/$P/shared_prefs/pitch.xml
adb install -r app/build/outputs/apk/release/app-release.apk; adb shell cmd package set-home-activity $P/.MainActivity
T=$(curl -sI https://github.com/imtrinity94/The-Hinge-Times/releases/latest | grep -i ^location | grep -oE 'v[0-9.]+' | tail -1)
URL=$(curl -s https://api.github.com/repos/imtrinity94/The-Hinge-Times/releases/latest | grep -oP 'browser_download_url": "\K[^"]+\.apk' | head -1); echo "$T $URL"
curl -sL "$URL" -o /tmp/hinge.apk && adb install -r /tmp/hinge.apk || BAD=1
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3; adb logcat -c
shot() { adb exec-out screencap -p > shots/$1.png; }
words() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n'; }
printf '%s' '[{"feedUrl":"https://blog.google/rss/","title":"The Keyword","siteUrl":"https://blog.google","tone":"","fullText":false},{"feedUrl":"https://github.blog/feed/","title":"The GitHub Blog","siteUrl":"https://github.blog","tone":"","fullText":false}]' > /tmp/feeds.json
adb push /tmp/feeds.json /data/local/tmp/feeds.json >/dev/null; adb shell "D=/data/data/$H; mkdir -p \$D/files; cp /data/local/tmp/feeds.json \$D/files/; chown -R \$(stat -c %U:%G \$D) \$D/files; restorecon -R \$D/files"
adb shell monkey -p $H -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 20; shot 0-paper
XY=$(words | grep 'text="Update"' | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); [ -n "$XY" ] && adb shell input tap $XY; sleep 25; shot 0-paper-later
set_to() { adb shell am force-stop $P; printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><string name=\"theme\">$1</string><string name=\"letters\">$2</string><string name=\"face\">$3</string><boolean name=\"matched\" value=\"true\" /><boolean name=\"skipSetup\" value=\"true\" /></map>" > /tmp/p.xml
  adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null; adb shell "mkdir -p /data/data/$P/shared_prefs; cp /data/local/tmp/p.xml $F; chown -R \$(stat -c %U:%G /data/data/$P) /data/data/$P/shared_prefs; restorecon -R /data/data/$P/shared_prefs"; adb shell input keyevent HOME; sleep 5; }
for x in "WHITE PITCH METROPOLIS" "WHITE EDITORIAL NEWSREADER" "BLACK FASHION BODONI" "BLACK TERMINAL JETBRAINS"; do set_to $x; N=${x// /-}; adb shell input swipe 200 1300 950 1300 250; sleep 6; shot 1-$N; adb shell input swipe 540 1900 540 900 400; sleep 3; shot 2-$N; adb shell input keyevent HOME; sleep 1; done
adb logcat -d -b crash > shots/crash.txt; if grep -q $P/ shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
