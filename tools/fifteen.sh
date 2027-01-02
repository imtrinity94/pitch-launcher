#!/bin/bash
# Fifteen recent apps, and five, seven and ten pinned icons, folded and unfolded.
P=com.imtrinity94.pitch; mkdir -p shots; BAD=0; D=/data/data/$P
adb install -r app/build/outputs/apk/release/app-release.apk
# Enough apps for fifteen recent ones beside ten pinned ones: empty stand-ins, signed here with a throwaway key.
T=$(ls -d $ANDROID_HOME/build-tools/* | sort -V | tail -1); J=$(ls -d $ANDROID_HOME/platforms/android-[0-9]* | sort -V | tail -1)/android.jar
mkdir -p /tmp/st && cd /tmp/st && keytool -genkeypair -keystore k.jks -storepass standin -keypass standin -alias a -keyalg RSA -validity 99 -dname CN=standin >/dev/null 2>&1
mkdir -p c/s && printf 'package s; public class A extends android.app.Activity {}' > A.java && javac --release 11 -cp $J -d c A.java && $T/d8 --min-api 26 --lib $J --output . c/s/A.class
for n in Amber Birch Cedar Dahlia Ember Fern Garnet Hazel Indigo Juniper Kelp Lotus Maple Nectar Olive Poppy Quartz Rosemary; do p=standin.${n,,}
  printf '<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="%s"><uses-sdk android:minSdkVersion="26" android:targetSdkVersion="34"/><application android:label="%s"><activity android:name="s.A" android:exported="true"><intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter></activity></application></manifest>' $p $n > AndroidManifest.xml
  $T/aapt package -f -M AndroidManifest.xml -I $J -F $n.apk && $T/aapt add $n.apk classes.dex >/dev/null && $T/zipalign -f 4 $n.apk z.apk && $T/apksigner sign --ks k.jks --ks-pass pass:standin --out $n.apk z.apk && adb install -r $n.apk >/dev/null || BAD=1
done; cd - >/dev/null
adb shell cmd package set-home-activity $P/.MainActivity; adb shell appops set $P GET_USAGE_STATS allow
adb shell wm size 1080x2520; adb shell wm density 420; adb root; adb wait-for-device; sleep 3; adb logcat -c
shot() { adb exec-out screencap -p > shots/$1.png; }
dump() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb exec-out cat /sdcard/u.xml | tr '>' '\n' > /tmp/u.txt; }
APPS="com.android.settings com.google.android.deskclock com.android.chrome com.google.android.gm com.google.android.dialer com.google.android.apps.maps com.google.android.youtube com.google.android.apps.photos com.google.android.calendar com.google.android.contacts"
NL='&#10;'; K=""; n=0; for a in $APPS; do c=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER $a | tail -1 | tr -d '\r'); c="${c%%/*}#0/$(echo "${c#*/}" | sed "s#^\.#${c%%/*}.#")"; K="$K${K:+ }$c"; done; echo "$K"
for a in amber birch cedar dahlia ember fern garnet hazel indigo juniper kelp lotus maple nectar olive poppy quartz rosemary; do adb shell am start -n standin.$a/s.A >/dev/null 2>&1; sleep 1.3; done
set_to() { # recent apps, pinned icons, more settings
  PINS=$(echo $K | tr ' ' '\n' | head -$2 | tr '\n' '~' | sed "s/~$//; s/~/\\$NL/g")
  printf '%s\n' "<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><int name=\"recents\" value=\"$1\" /><boolean name=\"skipSetup\" value=\"true\" /><string name=\"pins\">$PINS</string>$3</map>" > /tmp/p.xml; adb push /tmp/p.xml /data/local/tmp/p.xml >/dev/null
  adb shell "am force-stop $P; mkdir -p $D/shared_prefs; cp /data/local/tmp/p.xml $D/shared_prefs/pitch.xml; chown -R \$(stat -c %U:%G $D) $D/shared_prefs; restorecon -R $D/shared_prefs"; adb shell input keyevent HOME; sleep 5; adb shell input keyevent HOME; sleep 2; dump; }
# Names on home that are stand-ins, and rows of 56 dp (147 px) icons.
want() { r=$(grep -cE 'text="(Amber|Birch|Cedar|Dahlia|Ember|Fern|Garnet|Hazel|Indigo|Juniper|Kelp|Lotus|Maple|Nectar|Olive|Poppy|Quartz|Rosemary)"' /tmp/u.txt); i=$(grep -oE 'content-desc="[^"]+".*bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' /tmp/u.txt | grep -oE '\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]' | tr '][,' '   ' | awk '$3-$1>144 && $3-$1<150 && $4-$2>144 && $4-$2<150 {print $2}' | sort | uniq -c | awk '{printf "%s ", $1}')
  echo "RESULT $1: $r recent and usual names, icons by row: $i"; [ "$r" -ge "$2" ] && [ "$i" = "$3" ] || { echo "::error::$1 should have $2 names and icons $3"; BAD=1; }; }
W='<string name="theme">WHITE</string>'
set_to 10 5; shot 1-as-before; want "Ten recent, five pinned" 10 "5 "
set_to 15 5; shot 2-fifteen; want "Fifteen recent, five pinned" 15 "5 "
set_to 15 7; shot 3-seven; want "Fifteen recent, seven pinned" 12 "5 2 "
# The empty space still opens Settings.
adb shell input swipe 1040 1700 1040 1700 900; sleep 2; dump; grep -q 'text="Default launcher"' /tmp/u.txt && echo "RESULT Long press: opens Settings" || { echo "::error::Long press did not open Settings"; BAD=1; }
set_to 15 10 "$W<string name=\"wallLight\">WHALE</string>"; shot 4-ten-white; want "Fifteen recent, ten pinned" 12 "5 5 "
set_to 15 10 '<string name="todo">0Call the bank&#10;0Book train tickets</string>'; shot 5-ten-todo
adb shell wm size 1968x2184; sleep 3; set_to 15 7; shot 6-wide-seven; want "Unfolded, seven pinned" 15 "7 "
set_to 15 10 "$W"; shot 7-wide-ten; want "Unfolded, ten pinned" 15 "10 "
set_to 10 5; shot 8-wide-before; want "Unfolded, ten recent" 10 "5 "
adb logcat -d -b crash > shots/crash.txt; if grep -q $P shots/crash.txt; then cat shots/crash.txt; BAD=1; fi
exit $BAD
