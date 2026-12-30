#!/bin/bash
# Home in each of the ten font styles, with five pinned icons, then the pages those styles change.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0; D=/data/data/$P
adb install -r app/build/outputs/apk/release/app-release.apk
# The news page needs The Hinge Times. If it can't be fetched, the page only shows its title.
URL=$(curl -s https://api.github.com/repos/imtrinity94/The-Hinge-Times/releases/latest | grep -oP 'browser_download_url": "\K[^"]+\.apk' | head -1)
[ -n "$URL" ] && curl -sL "$URL" -o /tmp/hinge.apk && adb install -r /tmp/hinge.apk && adb shell monkey -p "$(adb shell pm list packages | grep -i hinge | head -1 | tr -d '\r' | cut -d: -f2)" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 && sleep 25 && adb exec-out screencap -p > shots/0-hinge.png
adb shell cmd package set-home-activity $P/.MainActivity
adb shell appops set $P GET_USAGE_STATS allow; adb shell cmd notification allow_listener $P/$P.data.NoteService
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3
for a in com.android.settings com.google.android.deskclock; do adb shell monkey -p $a -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 3; done
adb emu sms send 5550104477 "Hello, I have left the parcel with your neighbour"; sleep 3
PINS=""; N=0
for p in com.google.android.dialer com.google.android.apps.messaging com.android.chrome com.google.android.apps.maps com.google.android.youtube com.google.android.apps.photos; do
  C=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER $p | tail -1 | tr -d '\r'); A=${C#*/}; [ "${A:0:1}" = "." ] && A=$p$A
  [[ "$C" == */* ]] && [ $N -lt 5 ] && PINS="$PINS$p#0/$A&#10;" && N=$((N+1))
done
echo "Pinned: $PINS"
set_to() { # letters face theme icons wall
  adb shell am force-stop $P
  printf '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map><string name="letters">%s</string><string name="face">%s</string><string name="theme">%s</string><string name="icons">%s</string><string name="wall">%s</string><string name="pins">%s</string><boolean name="skipSetup" value="true" /></map>\n' "$1" "$2" "$3" "$4" "$5" "$PINS" > /tmp/p.xml
  adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null
  adb shell "mkdir -p $D/shared_prefs; cp /data/local/tmp/p.xml $D/shared_prefs/pitch.xml; chown -R \$(stat -c %U:%G $D) $D/shared_prefs; restorecon -R $D/shared_prefs"
  adb shell input keyevent HOME; sleep 5; adb shell input keyevent HOME; sleep 2
}
shot() { adb exec-out screencap -p > shots/$1.png; }
where() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'; }
tap() { XY=$(where "$1"); [ -n "$XY" ] && adb shell input tap $XY || { echo "No \"$1\" on screen"; BAD=1; }; sleep 2; }
feed() { adb shell input swipe 200 1300 950 1300 250; sleep 4; shot $1; adb shell input keyevent HOME; sleep 1; }
adb logcat -c
i=0
while read -u 3 L F; do set_to $L $F BLACK "" DUNE; shot a$i-$L; [ $L != PITCH ] && feed b$i-$L; i=$((i+1)); done 3<<< "PITCH METROPOLIS
ENGINEER PLEX
CLEAN OUTFIT
EDITORIAL INSTRUMENT
NOVEL FRAUNCES
FASHION BODONI
ROUND FREDOKA
POSTER ANTON
WIDE UNBOUNDED
TERMINAL DOTO"
# Choosing one in Settings, where the clock has to follow.
set_to PITCH METROPOLIS WHITE own DUNE; shot c1-own-icons
adb shell input swipe 900 1950 900 1950 900; sleep 1; adb shell input swipe 540 1900 540 1300 400; sleep 1; tap Font; shot c2-fonts; tap Editorial; tap Done; shot c3-chosen
grep -q NEWSREADER <(adb shell cat $D/shared_prefs/pitch.xml) || { echo "The clock did not follow"; BAD=1; }
adb shell wm size 1968x2184; sleep 4; adb shell input keyevent HOME; sleep 2; shot d-unfolded
adb shell wm size 1080x2520; sleep 3; set_to EDITORIAL INSTRUMENT WHITE "" SNOW; shot e-white; set_to WIDE FREDOKA BLACK "" DUNE; grep -q '"face">FREDOKA' <(adb shell cat $D/shared_prefs/pitch.xml) || { echo "A clock of its own did not stay"; BAD=1; }
adb logcat -d -b crash > shots/crash.txt
if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
