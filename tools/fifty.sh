#!/bin/bash
# The seventy wallpapers of 0.8.22 on home, every seventh unfolded too, and how smoothly the list of them scrolls.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0; D=/data/data/$P
adb install -r app/build/outputs/apk/release/app-release.apk; adb shell cmd package set-home-activity $P/.MainActivity
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3; adb logcat -c
shot() { adb exec-out screencap -p > shots/$1.png; }
set_to() { printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><boolean name=\"skipSetup\" value=\"true\" /><string name=\"theme\">$1</string><string name=\"wall\">$2</string><string name=\"wallLight\">$2</string></map>" > /tmp/p.xml; adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null
  adb shell "am force-stop $P; mkdir -p $D/shared_prefs; cp /data/local/tmp/p.xml $D/shared_prefs/pitch.xml; chown -R \$(stat -c %U:%G $D) $D/shared_prefs; restorecon -R $D/shared_prefs; am force-stop $P"; adb shell input keyevent HOME; sleep 3; }
I=0; for c in BLACK WHITE; do [ $c = BLACK ] && L="SATURN LIGHTHOUSE LANTERN CITY OWL VOLCANO TENT ROCKET ASTRONAUT FIREWORKS LOTUS FEATHER VINYL ORBITS DANDELION MUSHROOM TURTLE MANTA ANGLER KIWI MELON CRYSTAL FAN CRANE SUNSET ISLAND GALAXY CHILLI COFFEE RAMEN HONEY DIYA RANGOLI CASSETTE BULB" || L="FLAMINGO SAIL FUJI SAKURA MONSTERA GIRAFFE ELEPHANT PENGUIN PAGODA BICYCLE TEAPOT PINES LAVENDER SUNFLOWER STRAWBERRY TOUCAN FOX HUMMINGBIRD LEMON UMBRELLA KITE PAPERBOAT WINDMILL OLIVE MAPLE SWAN RICKSHAW MANGO GUITAR CAMERA CAT HIBISCUS PINEAPPLE LADYBIRD HILLS"
  for n in $L; do set_to $c $n; N=$(printf %02d $I); shot f-$N-$n
    if [ $((I % 7)) = 3 ]; then adb shell wm size 1968x2184; sleep 3; adb shell input keyevent HOME; sleep 1; shot w-$N-$n; adb shell wm size 1080x2520; sleep 2; fi; I=$((I+1)); done; done
# The list: open it from Settings, scroll it to the end and count the slow frames.
for c in BLACK WHITE; do set_to $c $([ $c = BLACK ] && echo OWL || echo FOX)
  adb shell input swipe 900 2050 900 2050 900; sleep 2; XY=""
  for i in 1 2 3 4; do XY=$(adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n' | grep 'text="Wallpaper"' | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'); [ -n "$XY" ] && break; adb shell input swipe 540 1900 540 1300 600; sleep 1; done
  [ -n "$XY" ] && adb shell input tap $XY || { echo "RESULT no Wallpaper on screen"; BAD=1; }; sleep 4; shot p-$c-0
  for i in 1 2 3 4 5 6; do adb shell input swipe 540 2000 540 500 350; sleep 2; shot p-$c-$i; done
  adb shell dumpsys gfxinfo $P reset >/dev/null; for i in 1 2 3; do adb shell input swipe 540 600 540 2000 250; sleep 1; adb shell input swipe 540 2000 540 600 250; sleep 1; done
  echo "RESULT $c list: $(adb shell dumpsys gfxinfo $P | grep -E 'Total frames|Janky frames:|90th|TOTAL PSS' | tr -d '\r' | tr '\n' ' ')"; echo "RESULT memory $(adb shell dumpsys meminfo $P | grep -m1 'TOTAL PSS')"; done
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
