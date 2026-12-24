#!/bin/bash
# The top of home over wallpapers and a photo, on both pages, folded and unfolded.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0; D=/data/data/$P
python3 -m pip install -q numpy pillow && python3 tools/photos.py /tmp/photos
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity $P/.MainActivity
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3; adb logcat -c
page() { # name, page, wallpaper key, wallpaper, picture
  adb get-state >/dev/null 2>&1 || { echo "The emulator is gone"; exit 1; }
  PIC=""; [ -n "$5" ] && PIC="<string name=\"pics\">$5|0.5|0.5|1.0|0.5|0.5|1.0|0</string><string name=\"pic\">$5</string>"
  printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><string name=\"theme\">$2</string><string name=\"$3\">$4</string>$PIC<boolean name=\"skipSetup\" value=\"true\" /></map>" > /tmp/p.xml
  adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null; [ -n "$5" ] && adb push /tmp/photos/$5.jpg /data/local/tmp/$5.jpg >/dev/null
  adb shell "am force-stop $P; mkdir -p $D/shared_prefs $D/files/walls; cp /data/local/tmp/p.xml $D/shared_prefs/pitch.xml; cp /data/local/tmp/*.jpg $D/files/walls/ 2>/dev/null; chown -R \$(stat -c %U:%G $D) $D/shared_prefs $D/files; restorecon -R $D/shared_prefs $D/files; am force-stop $P"
  adb shell input keyevent HOME; sleep 5; adb shell input keyevent HOME; sleep 4; adb exec-out screencap -p > shots/$1.png
}
asks() { adb shell dumpsys window windows | grep -A40 "Window #.*$P/$P.MainActivity" | grep -o "apr=[A-Z_ ]*" | head -1; }
adb shell wm size 1968x2184; sleep 3; for w in GIANT LEAF; do page wide-$w BLACK wall $w; done; page wide-FERN WHITE wallLight FERN; adb shell wm size 1080x2520; sleep 3
for w in GIANT DUNE; do page black-$w BLACK wall $w; done; echo "black page: $(asks)"
for w in SNOW; do page white-$w WHITE wallLight $w; done; echo "white page: $(asks)"
page photo-black BLACK wall DUNE sky; page photo-white WHITE wallLight SNOW window
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
