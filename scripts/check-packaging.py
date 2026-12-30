#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
android='{http://schemas.android.com/apk/res/android}'
m=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot()
assert not m.findall('uses-permission'), 'Settings APK must not request audio, internet or storage permissions'
app=m.find('application'); assert app.attrib[android+'allowBackup']=='false'
p=app.find('provider');assert p.attrib[android+'authorities']=='io.github.juanmacasado.musicvisualizer.config'
assert p.attrib[android+'exported']=='true' and p.attrib[android+'grantUriPermissions']=='false'
xposed=root/'app/src/main/resources/META-INF/xposed'
assert (xposed/'scope.list').read_text().split()==['com.android.systemui']
assert (xposed/'java_init.list').read_text().split()==['io.github.juanmacasado.musicvisualizer.hooks.EntryPoint']
props=dict(line.split('=',1) for line in (xposed/'module.prop').read_text().splitlines())
assert props=={'minApiVersion':'101','targetApiVersion':'101','staticScope':'true'}
print('PASS: XML, libxposed 101 entry point, SystemUI-only scope and permission-free settings manifest')
