#!/bin/bash
set -e
D=android/app/src/main/java/app/kharcha/budget
mkdir -p $D && cp native/*.java $D/
python3 - <<'PY'
f='android/app/src/main/AndroidManifest.xml';m=open(f).read()
perms=''.join('<uses-permission android:name="android.permission.%s"/>'%p for p in ['RECEIVE_SMS','READ_SMS','POST_NOTIFICATIONS','REQUEST_IGNORE_BATTERY_OPTIMIZATIONS'])
comps='''<receiver android:name=".SmsReceiver" android:exported="true" android:permission="android.permission.BROADCAST_SMS"><intent-filter android:priority="999"><action android:name="android.provider.Telephony.SMS_RECEIVED"/></intent-filter></receiver>
<service android:name=".NotifListener" android:exported="true" android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"><intent-filter><action android:name="android.service.notification.NotificationListenerService"/></intent-filter></service>'''
m=m.replace('<application',perms+'<application',1).replace('</application>',comps+'</application>',1)
open(f,'w').write(m)
PY
