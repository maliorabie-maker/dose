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
        p.edit().putString("url", call.getString("url", "")).putString("h", call.getString("h", "")).putInt("wt", call.getInt("wt", 20)).putInt("lo", call.getInt("lo", 70)).putInt("hi", call.getInt("hi", 250)).putInt("hiD", call.getInt("hiD", 20)).putInt("stale", call.getInt("stale", 20)).putInt("fast", call.getInt("fast", 2)).putString("snd", call.getString("snd", "alarm")).putInt("wpush", call.getInt("wpush", 0)).apply();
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
    public void floatOn(PluginCall call) {
        Context c = getContext();
        boolean on = Boolean.TRUE.equals(call.getBoolean("on", true));
        com.getcapacitor.JSObject r = new com.getcapacitor.JSObject();
        if (!on) { c.stopService(new Intent(c, FloatService.class)); r.put("ok", true); call.resolve(r); return; }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(c)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + c.getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            r.put("ok", false); r.put("need", "overlay"); call.resolve(r); return;
        }
        c.startService(new Intent(c, FloatService.class));
        r.put("ok", true); call.resolve(r);
    }

    @PluginMethod
    public void stop(PluginCall call) {
        getContext().stopService(new Intent(getContext(), WatchService.class));
        call.resolve();
    }
}
