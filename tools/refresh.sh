#!/bin/bash
# Updating the news from Pitch, with The Hinge Times never opened: the button, the pull, no internet.
P=com.imtrinity94.pitch; H=com.imtrinity94.hingetimes; mkdir -p shots; BAD=0
adb install -r app/build/outputs/apk/release/app-release.apk; adb shell cmd package set-home-activity $P/.MainActivity
URL=$(curl -s https://api.github.com/repos/imtrinity94/The-Hinge-Times/releases/latest | grep -oP 'browser_download_url": "\K[^"]+\.apk' | head -1); echo "$URL"
curl -sL "$URL" -o /tmp/hinge.apk; adb install -r /tmp/hinge.apk || BAD=1
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3; adb logcat -c
shot() { adb exec-out screencap -p > shots/$1.png; }
words() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb exec-out cat /sdcard/u.xml | tr '>' '\n' | grep -oP ' text="\K[^"]+'; }
want() { w=$(words | grep -E "$2" | head -1); echo "RESULT $1: ${w:-MISSING $2}"; [ -n "$w" ] || { echo "::error::$1"; words | head -12; BAD=1; }; }
tap() { XY=$(adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb exec-out cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); adb shell input tap $XY; }
settle() { for n in $(seq 1 14); do words | grep -q "Updating" || break; sleep 2; done; }
feeds() { printf '%s' "$1" > /tmp/feeds.json; adb shell am force-stop $H; adb push /tmp/feeds.json /data/local/tmp/feeds.json >/dev/null; adb shell "D=/data/data/$H; mkdir -p \$D/files; rm -f \$D/files/articles.json; cp /data/local/tmp/feeds.json \$D/files/; chown -R \$(stat -c %U:%G \$D) \$D/files; restorecon -R \$D/files"; }
A='{"feedUrl":"https://blog.google/rss/","title":"The Keyword","siteUrl":"https://blog.google","tone":"","fullText":false}'
B='{"feedUrl":"https://github.blog/feed/","title":"The GitHub Blog","siteUrl":"https://github.blog","tone":"","fullText":false}'
feeds "[$A]"
adb shell input keyevent HOME; sleep 4; adb shell input keyevent HOME; sleep 2; adb shell input swipe 200 1300 950 1300 250; sleep 3; shot 1-empty
want "No stories yet" "No stories yet"
adb shell input swipe 540 900 540 1700 500; sleep 1; shot 2-after-pull; settle; shot 3-stories; want "Pulled down on the empty page" "[0-9]+ new stor"
adb shell dumpsys activity activities | grep -q "topResumedActivity.*$P" && echo "RESULT Pitch still in front: yes" || { echo "::error::Pitch is not in front"; BAD=1; }
tap Update; sleep 1; settle; shot 4-again; want "Update again" "No new stories"
# Half a pull, held: the finger is still down.
adb shell input motionevent DOWN 540 1000; for y in 1060 1120 1180 1240; do adb shell input motionevent MOVE 540 $y; done; shot 5-half
for y in 1320 1400 1480 1560; do adb shell input motionevent MOVE 540 $y; done; shot 6-far
for y in 1400 1240 1100 1000; do adb shell input motionevent MOVE 540 $y; done; adb shell input motionevent UP 540 1000; sleep 1; want "Pulled and put back" "No new stories"
# A second source, while that app has been stopped by Android.
feeds "[$A,$B]"; tap Update; sleep 1; settle; want "App force stopped, second source" "[0-9]+ new stor"
adb shell wm size 1968x2184; sleep 4; shot 7-wide; adb shell wm size 1080x2520; sleep 4
adb shell cmd connectivity airplane-mode enable; sleep 4; tap Update; sleep 1; settle; shot 8-offline; want "No internet" "Couldn.t update"; adb shell cmd connectivity airplane-mode disable
adb logcat -d -b crash > shots/crash.txt; if grep -qE "$P|$H" shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
