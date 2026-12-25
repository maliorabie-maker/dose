import sys
p=sys.argv[1];s=open(p).read()
perms=''.join(f'    <uses-permission android:name="android.permission.{x}" />\n' for x in ['FOREGROUND_SERVICE','FOREGROUND_SERVICE_SPECIAL_USE','POST_NOTIFICATIONS','WAKE_LOCK','REQUEST_IGNORE_BATTERY_OPTIMIZATIONS'])
s=s.replace('<application',perms+'    <application',1)
svc='        <service android:name=".WatchService" android:exported="false" android:foregroundServiceType="specialUse">\n            <property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" android:value="Continuous glucose alerts for a child with type 1 diabetes" />\n        </service>\n'
s=s.replace('</application>',svc+'    </application>',1)
open(p,'w').write(s);print('manifest patched')
