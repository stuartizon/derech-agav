# Backs the app up with Android's local test transport, reinstalls it and looks at what came back.
P=com.derechagav; mkdir -p /tmp/shots
S='{"streets":[{"id":404,"first_walked":"2026-12-07"},{"id":405,"first_walked":"2026-12-08"}]}'
adb shell bmgr enable true
adb shell bmgr transport com.android.localtransport/.LocalTransport
adb shell settings put secure backup_auto_restore 1
in_app() { adb shell "run-as $P sh -c '$1'"; }
round() { # name apk
  echo "######## $1"
  adb uninstall $P >/dev/null 2>&1; adb shell bmgr wipe com.android.localtransport/.LocalTransport $P
  adb install $2; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 8
  adb shell input keyevent HOME; sleep 2; adb shell am kill $P; sleep 1
  in_app "mkdir -p files/datastore files/recordings"
  in_app "dd if=/dev/urandom of=files/recordings/big bs=1048576 count=$3 2>/dev/null"
  adb push /tmp/walked.json /data/local/tmp/walked.json >/dev/null; adb push /tmp/settings.json /data/local/tmp/settings.json >/dev/null
  adb shell chmod 644 /data/local/tmp/walked.json /data/local/tmp/settings.json
  in_app "cp /data/local/tmp/walked.json files/datastore/walked-streets.json; cp /data/local/tmp/settings.json files/datastore/settings.json"
  echo "-- on the phone"; in_app "ls -l files files/datastore files/recordings"
  echo "-- backup"; adb shell bmgr backupnow $P
  adb uninstall $P; adb install $2; sleep 5
  echo "-- after reinstalling"; in_app "ls -lR files"; in_app "cat files/datastore/walked-streets.json"; echo
}
echo "$S" > /tmp/walked.json; echo '{"download_started":true}' > /tmp/settings.json
round "BEFORE, 60 MB of recordings" /tmp/before.apk 60
round "AFTER, 60 MB of recordings" /tmp/after.apk 60
adb shell am start -W -n $P/.MainActivity; sleep 25; adb exec-out screencap -p > /tmp/shots/after-restore.png
echo "-- stories after opening it"; in_app "ls files/recordings | wc -l"
adb shell settings put secure backup_local_transport_parameters "is_device_transfer=true"
round "AFTER, moving to a new phone" /tmp/after.apk 60
exit 0
