package com.fairouz.dose;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "FzWatch")
public class FzWatchPlugin extends Plugin {
    @PluginMethod
    public void start(PluginCall call) {
        Context c = getContext();
        SharedPreferences p = c.getSharedPreferences("fz", Context.MODE_PRIVATE);
        p.edit().putString("url", call.getString("url", "")).putString("h", call.getString("h", "")).putInt("wt", call.getInt("wt", 20)).apply();
        Intent i = new Intent(c, WatchService.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
        try {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            if (Build.VERSION.SDK_INT >= 23 && !pm.isIgnoringBatteryOptimizations(c.getPackageName()) && !p.getBoolean("askedBatt", false)) {
                p.edit().putBoolean("askedBatt", true).apply();
                Intent b = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                b.setData(Uri.parse("package:" + c.getPackageName()));
                b.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(b);
            }
        } catch (Exception e) { }
        call.resolve();
    }

    @PluginMethod
    public void stop(PluginCall call) {
        getContext().stopService(new Intent(getContext(), WatchService.class));
        call.resolve();
    }
}
