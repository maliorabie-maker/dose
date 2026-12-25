import sys
p=sys.argv[1];s=open(p).read()
perms=''.join(f'    <uses-permission android:name="android.permission.{x}" />\n' for x in ['FOREGROUND_SERVICE','FOREGROUND_SERVICE_SPECIAL_USE','POST_NOTIFICATIONS','WAKE_LOCK','REQUEST_IGNORE_BATTERY_OPTIMIZATIONS','SYSTEM_ALERT_WINDOW'])
s=s.replace('<application',perms+'    <application',1)
svc='        <service android:name=".WatchService" android:exported="false" android:foregroundServiceType="specialUse">\n            <property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" android:value="Continuous glucose alerts for a child with type 1 diabetes" />\n        </service>\n'
svc+='        <service android:name=".FloatService" android:exported="false" />\n'
svc+='        <receiver android:name=".FzWidget" android:exported="false" android:label="السكر">\n            <intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE" /></intent-filter>\n            <meta-data android:name="android.appwidget.provider" android:resource="@xml/fz_widget_info" />\n        </receiver>\n'
s=s.replace('</application>',svc+'    </application>',1)
open(p,'w').write(s);print('manifest patched')

import os
res=os.path.join(os.path.dirname(p),'res')
for d in ['layout','xml','drawable']: os.makedirs(os.path.join(res,d),exist_ok=True)
open(os.path.join(res,'drawable','fz_wbg.xml'),'w').write('<?xml version="1.0" encoding="utf-8"?>\n<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle"><solid android:color="#F2FFFFFF"/><corners android:radius="22dp"/></shape>\n')
open(os.path.join(res,'layout','fz_widget.xml'),'w').write("""<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android" android:id="@+id/fz_root" android:layout_width="match_parent" android:layout_height="match_parent" android:orientation="vertical" android:gravity="center" android:padding="8dp" android:background="@drawable/fz_wbg">
  <LinearLayout android:layout_width="wrap_content" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="center_vertical" android:layoutDirection="ltr">
    <TextView android:id="@+id/fz_v" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="--" android:textSize="34sp" android:textStyle="bold" android:textColor="#1F9D6B"/>
    <TextView android:id="@+id/fz_a" android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_marginStart="4dp" android:text="" android:textSize="26sp" android:textColor="#1F9D6B"/>
  </LinearLayout>
  <TextView android:id="@+id/fz_t" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="" android:textSize="12sp" android:textColor="#6B7280"/>
</LinearLayout>
""")
open(os.path.join(res,'xml','fz_widget_info.xml'),'w').write('<?xml version="1.0" encoding="utf-8"?>\n<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android" android:minWidth="110dp" android:minHeight="70dp" android:targetCellWidth="2" android:targetCellHeight="1" android:updatePeriodMillis="1800000" android:initialLayout="@layout/fz_widget" android:resizeMode="horizontal|vertical" android:widgetCategory="home_screen|keyguard" />\n')
print('widget res written')
