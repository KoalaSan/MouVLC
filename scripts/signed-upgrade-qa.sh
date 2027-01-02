#!/usr/bin/env bash
set -euo pipefail
a(){ adb -s emulator-5554 "$@"; }
pkg=es.koalasan.mouvlc
dir=/data/user/0/$pkg
mkdir -p evidence
trap 'rc=$?; if [[ $rc != 0 ]]; then a logcat -d -b crash > evidence/failure-crash.txt || true; a shell dumpsys activity activities > evidence/activities.txt || true; fi' EXIT
[[ "$(a emu avd name | head -n1 | tr -d '\r')" == mouvlc-signed-upgrade-ci ]]
[[ "$(a shell getprop ro.kernel.qemu | tr -d '\r')" == 1 || "$(a shell getprop ro.boot.qemu | tr -d '\r')" == 1 ]]
a shell cmd connectivity airplane-mode enable
a shell svc wifi disable
a shell svc data disable
[[ "$(a shell settings get global airplane_mode_on | tr -d '\r')" == 1 ]]
a shell input keyevent 82
a shell wm dismiss-keyguard || true
a install old.apk
a shell dumpsys package "$pkg" > evidence/package-before.txt
a shell am start -W -n "$pkg/com.buddyapps.appandroid.MainActivity" > evidence/old-launch.txt || true
sleep 3
a logcat -d -b crash > evidence/old-startup-crash.txt || true
a shell am force-stop "$pkg"
# Userdebug disposable emulator only. Seed exclusively synthetic data to reproduce existing app state,
# using the existing signed 2.0.4 release. Never use on a physical or user device.
a root
a wait-for-device
[[ "$(a shell id -u | tr -d '\r')" == 0 ]]
[[ "$(a shell settings get global airplane_mode_on | tr -d '\r')" == 1 ]]
uid=$(a shell stat -c %u "$dir" | tr -d '\r')
[[ "$uid" =~ ^[0-9]+$ && "$uid" -ge 10000 ]]
python3 - <<'PY'
from zipfile import ZipFile
from pathlib import Path
import time
prefs='''<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
<boolean name="suite-onboarding-complete" value="true" />
<int name="theme" value="2" />
<int name="provider" value="0" />
<string name="language">es</string>
<string name="place.QA Demo">39.4,-0.4</string>
<string name="0.from">a</string>
<string name="0.to">b</string>
<boolean name="0.fava" value="true" />
</map>'''
Path('qa-local.xml').write_text(prefs)
now=int(time.time()*1000)
Path('qa-updates.xml').write_text(f'''<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
<boolean name="automatic" value="false" />
<long name="dismissed_version" value="33" />
<long name="dismissed_at" value="{now}" />
<long name="attempt" value="{now}" />
<long name="available_code" value="33" />
<string name="available">2.0.6</string>
</map>''')
entries={
'calendar.txt':'service_id,monday,tuesday,wednesday,thursday,friday,saturday,sunday,start_date,end_date\na,1,1,1,1,1,1,1,20270101,20271231\n',
'stops.txt':'stop_id,stop_name,stop_lat,stop_lon\na,QA Inicio,39.4,-0.4\nb,QA Fin,39.5,-0.3\n',
'routes.txt':'route_id,route_short_name,route_color\nr,QA,123456\n',
'trips.txt':'route_id,service_id,trip_id,trip_headsign\nr,a,t,QA Fin\n',
'stop_times.txt':'trip_id,arrival_time,departure_time,stop_id,stop_sequence\nt,10:00:00,10:00:00,a,1\nt,10:10:00,10:10:00,b,2\n'}
with ZipFile('qa-feed.zip','w') as z:
 for k,v in entries.items(): z.writestr(k,v)
PY
a push qa-local.xml /data/local/tmp/mou-qa-local.xml
a push qa-feed.zip /data/local/tmp/mou-qa-feed.zip
a push qa-updates.xml /data/local/tmp/mou-qa-updates.xml
a shell "mkdir -p '$dir/shared_prefs' '$dir/files' && cp /data/local/tmp/mou-qa-local.xml '$dir/shared_prefs/local.xml' && cp /data/local/tmp/mou-qa-updates.xml '$dir/shared_prefs/suite-updates.xml' && cp /data/local/tmp/mou-qa-feed.zip '$dir/files/feed0.zip' && chown '$uid:$uid' '$dir/shared_prefs' '$dir/files' '$dir/shared_prefs/local.xml' '$dir/shared_prefs/suite-updates.xml' '$dir/files/feed0.zip' && chmod 700 '$dir/shared_prefs' '$dir/files' && chmod 600 '$dir/shared_prefs/local.xml' '$dir/shared_prefs/suite-updates.xml' '$dir/files/feed0.zip' && restorecon -RF '$dir/shared_prefs' '$dir/files' && rm /data/local/tmp/mou-qa-local.xml /data/local/tmp/mou-qa-feed.zip /data/local/tmp/mou-qa-updates.xml"
a shell sha256sum "$dir/shared_prefs/local.xml" "$dir/shared_prefs/suite-updates.xml" "$dir/files/feed0.zip" > evidence/fixture-before.txt
a install -r signed/MouVLC-2.0.5.apk
a shell dumpsys package "$pkg" > evidence/package-after.txt
grep -E 'userId=|firstInstallTime=' evidence/package-before.txt | head -n2 > evidence/identity-before.txt
grep -E 'userId=|firstInstallTime=' evidence/package-after.txt | head -n2 > evidence/identity-after.txt
grep -F 'firstInstallTime=' evidence/identity-before.txt
cmp evidence/identity-before.txt evidence/identity-after.txt
[[ "$(a shell stat -c %u "$dir" | tr -d '\r')" == "$uid" ]]
a shell sha256sum "$dir/shared_prefs/local.xml" "$dir/shared_prefs/suite-updates.xml" "$dir/files/feed0.zip" > evidence/fixture-after-update.txt
cmp evidence/fixture-before.txt evidence/fixture-after-update.txt
a logcat -c
a shell am start -W -n "$pkg/com.buddyapps.appandroid.MainActivity"
sleep 3
python3 scripts/signed-upgrade-qa.py | tee evidence/ui-result.txt
a shell am force-stop "$pkg"
a exec-out cat "$dir/shared_prefs/local.xml" > evidence/prefs-after.xml
a exec-out cat "$dir/shared_prefs/suite-updates.xml" > evidence/update-prefs-after.xml
a shell sha256sum "$dir/files/feed0.zip" > evidence/cache-after.txt
grep -F "$(sha256sum qa-feed.zip | cut -d' ' -f1)" evidence/cache-after.txt
python3 - <<'PY'
from xml.etree import ElementTree as E
r=E.parse("evidence/prefs-after.xml");v={n.attrib.get('name'):n.attrib.get('value',n.text) for n in r.getroot()}
assert v['theme']=='2' and v['language']=='es' and v['place.QA Demo']=='39.4,-0.4'
assert v['0.from']=='a' and v['0.to']=='b' and v['0.fava']=='true'
assert v['suite-onboarding-complete']=='true'
u={n.attrib.get('name'):n.attrib.get('value',n.text) for n in E.parse("evidence/update-prefs-after.xml").getroot()}
assert u['dismissed_version']=='33' and u['automatic']=='false' and u['last_result']=='error'
print('PASS manual check executed after synthetic snooze with automatic disabled')
print('PASS upgrade retained synthetic theme, language, saved place, stop preferences, GTFS cache, no repeated welcome')
PY
a logcat -d -b crash > evidence/new-startup-crash.txt || true
! grep -F 'Process: es.koalasan.mouvlc' evidence/new-startup-crash.txt
