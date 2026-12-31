P=com.derechagav
ui() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml; }
show() { echo "-- $1"; ui | grep -oE '(text|content-desc)="[^"]+"' | sort -u | cut -c1-160; }
tap() { xy=$(ui | grep -oE "(text|content-desc)=\"$1\"[^>]*bounds=\"\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]" | head -1 | grep -oE '[0-9]+' | tail -4 | xargs); set -- $xy; echo "tap $xy"; [ -n "$4" ] && adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); }
echo "######## RELEASE"
adb install /tmp/debug.apk; adb install /tmp/universal.apk; adb shell pm list packages | grep derechagav
adb shell dumpsys package $P | grep -E "versionCode|versionName|flags=" | head -4
for p in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION POST_NOTIFICATIONS; do adb shell pm grant $P android.permission.$p; done
adb logcat -c
adb emu geo fix 34.7738 32.0800
adb shell am start -W -n $P/.MainActivity | grep Status; sleep 5; show "first screen"
tap "Get started"; sleep 5; show "after Get started"
for i in $(seq 1 20); do sleep 10; ui | grep -q "Downloading" || break; done; show "after $((i*10)) s"
tap "Start a walk"; tap "Start walk"; sleep 4
lat=32.0800; for i in $(seq 1 40); do adb emu geo fix 34.7738 $(python3 -c "print(32.0800+$i*0.000025)") >/dev/null; sleep 1; done
show "on a walk"
echo "-- service"; adb shell dumpsys activity services $P | grep -E "ServiceRecord|isForeground" | head
echo "-- playing"; adb shell dumpsys media_session | grep -A12 "derechagav" | grep -E "package|state=|description" | head
echo "-- crashes"; adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime.*derechagav|ANR in" | head
exit 0
