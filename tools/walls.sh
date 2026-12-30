#!/bin/bash
# The twelve wallpapers of 0.8.12 and the panel behind pinned icons: Pitch's symbols, Arcticons and own icons, folded and unfolded, and one photo.
P=com.imtrinity94.pitch; A=com.donnnno.arcticons; mkdir -p shots; BAD=0; D=/data/data/$P
V=$(curl -fsSL https://f-droid.org/api/v1/packages/$A | grep -oP '"suggestedVersionCode":\s*\K[0-9]+'); curl -fsSL -o /tmp/arcticons.apk "https://f-droid.org/repo/${A}_$V.apk" && adb install -r /tmp/arcticons.apk || { echo "No Arcticons"; BAD=1; }
python3 -m pip install -q numpy pillow && python3 tools/photos.py /tmp/photos
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity $P/.MainActivity; adb shell appops set $P GET_USAGE_STATS allow; adb shell cmd notification allow_listener $P/$P.data.NoteService
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3; adb logcat -c
adb push /tmp/photos/leaves.jpg /data/local/tmp/leaves.jpg >/dev/null
for a in com.google.android.gm com.android.chrome com.google.android.apps.maps com.google.android.apps.photos com.google.android.youtube com.google.android.calendar com.android.settings; do adb shell monkey -p $a -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 1.5; done
dump() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n'; }
shot() { adb exec-out screencap -p > shots/$1.png; }
tap() { XY=$(dump | grep "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); [ -n "$XY" ] && adb shell input tap $XY || { echo "No \"$1\" on screen"; BAD=1; }; sleep 1; }
set_to() { printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><int name=\"recents\" value=\"6\" /><boolean name=\"pairs\" value=\"true\" /><boolean name=\"skipSetup\" value=\"true\" />$PINS$1</map>" > /tmp/p.xml; adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null
  adb shell "am force-stop $P; mkdir -p $D/shared_prefs $D/files/walls; cp /data/local/tmp/leaves.jpg $D/files/walls/; cp /data/local/tmp/p.xml $D/shared_prefs/pitch.xml; chown -R \$(stat -c %U:%G $D) $D/shared_prefs $D/files; restorecon -R $D/shared_prefs $D/files; am force-stop $P"; adb shell input keyevent HOME; sleep ${2:-4}; }
wide() { adb shell wm size 1968x2184; sleep 3; adb shell input keyevent HOME; sleep 1; shot $1; adb shell wm size 1080x2520; sleep 2; }
# Five pinned apps, written straight into the settings.
L=""; N=0
for p in com.google.android.dialer com.google.android.apps.messaging com.android.chrome com.google.android.apps.maps com.google.android.youtube com.google.android.apps.photos; do
  C=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER $p | tail -1 | tr -d '\r'); Q=${C#*/}; [ "${Q:0:1}" = "." ] && Q=$p$Q
  [[ "$C" == */* ]] && [ $N -lt 5 ] && L="$L$p#0/$Q&#10;" && N=$((N+1))
done
PINS="<string name=\"pins\">$L</string>"; [ $N = 5 ] || { echo "Only $N apps pinned"; BAD=1; }
I=0; for w in MOON AURORA JELLY KOI COMET CITRUS BALLOON BAMBOO MORPHO WHALE CACTUS TULIP; do
  if [ $I -lt 6 ]; then X="<string name=\"theme\">BLACK</string><string name=\"wall\">$w</string>"; else X="<string name=\"theme\">WHITE</string><string name=\"wallLight\">$w</string>"; fi
  set_to "$X"; shot f-$(printf %02d $I)-$w; wide w-$(printf %02d $I)-$w; I=$((I+1)); done
for c in BLACK WHITE; do W="<string name=\"theme\">$c</string><string name=\"wall\">TIDE</string><string name=\"wallLight\">WHALE</string>"
  set_to "$W<string name=\"icons\">$A</string>" 7; shot i-$c-arcticons; set_to "$W<string name=\"icons\">$A</string><boolean name=\"iconTint\" value=\"true\" />" 7; shot i-$c-arcticons-colour; set_to "$W<string name=\"icons\">own</string>" 5; shot i-$c-own
  set_to "$W<string name=\"icons\">$A</string><string name=\"pics\">leaves|0.5|0.5|1.0|0.5|0.5|1.0|0</string><string name=\"pic\">leaves</string>" 7; shot i-$c-photo; done
adb shell input swipe 900 2050 900 2050 900; sleep 2; for i in 1 2 3; do dump | grep -q 'text="Wallpaper"' && break; adb shell input swipe 540 1900 540 1300 600; sleep 1; done; tap "Wallpaper"; sleep 1; adb shell input swipe 540 1900 540 600 300; sleep 2; shot p-choose
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
