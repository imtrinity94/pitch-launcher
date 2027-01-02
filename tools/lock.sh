#!/bin/bash
# Whole phone on a foldable: the lock screen must show the small screen's wallpaper after folding, not the big one zoomed in.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0; D=/data/data/$P
python3 -m pip install -q numpy pillow
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity $P/.MainActivity; adb shell cmd notification allow_listener $P/$P.data.NoteService
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3; adb logcat -c; adb shell locksettings set-disabled false
shot() { adb exec-out screencap -p > shots/$1.png; }
ids() { adb shell dumpsys wallpaper | grep -oE '\bid=[0-9]+' | sort -u | tr '\n' ' '; }
set_to() { printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><boolean name=\"whole\" value=\"true\" /><boolean name=\"skipSetup\" value=\"true\" /><string name=\"theme\">WHITE</string><string name=\"wallLight\">WHALE</string>$1</map>" > /tmp/p.xml; adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null
  adb shell "am force-stop $P; mkdir -p $D/shared_prefs; cp /data/local/tmp/p.xml $D/shared_prefs/pitch.xml; chown -R \$(stat -c %U:%G $D) $D/shared_prefs; restorecon -R $D/shared_prefs"; adb shell input keyevent HOME; sleep 9; }
off() { adb shell input keyevent SLEEP; sleep 3; }
lock() { adb shell input keyevent WAKEUP; sleep 3; shot $1; echo "RESULT $1 ids: $(ids)"; }
home() { adb shell wm dismiss-keyguard; sleep 1; adb shell input keyevent HOME; sleep 7; }
set_to ""; shot 1-home-folded; off; lock 2-lock-folded; home
adb shell wm size 1968x2184; sleep 9; shot 3-home-unfolded; off; lock 4-lock-unfolded; home
adb shell wm size 1080x2520; sleep 9; off; lock 5-lock-folded-again; home
# Folded and unfolded while locked, so Pitch is never on screen.
off; adb shell wm size 1968x2184; sleep 9; lock 6-lock-unfolded-while-locked
off; adb shell wm size 1080x2520; sleep 9; lock 7-lock-folded-while-locked; home
# A wallpaper the owner picked since then has a number Pitch doesn't know, and must stay.
B=$(ids); set_to "<string name=\"hung\">whole WHALE white inner</string><set name=\"painted\"><string>whole WHALE white inner</string></set><set name=\"hungIds\"><string>99999</string></set>"
[ "$B" = "$(ids)" ] && echo "RESULT the owner's own wallpaper stays" || { echo "RESULT the owner's own wallpaper was replaced"; BAD=1; }
python3 - <<'P' || BAD=1
import numpy as np, sys
from PIL import Image
g=lambda n: np.asarray(Image.open(f'shots/{n}.png').convert('L')).astype(int)
bad=0
# Below the clock and above the shortcuts at the bottom of the lock screen.
for a,b in (('2-lock-folded','5-lock-folded-again'),('2-lock-folded','7-lock-folded-while-locked'),('4-lock-unfolded','6-lock-unfolded-while-locked')):
    x,y=g(a),g(b); h=x.shape[0]; d=(abs(x-y)[int(h*.5):int(h*.88)]>40).mean()*100 if x.shape==y.shape else 100
    print(f'RESULT {b} differs from {a} by {d:.1f}%'); bad|=d>3
sys.exit(bool(bad))
P
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
