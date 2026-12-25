package com.fairouz.dose;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONArray;
import org.json.JSONObject;

public class WatchService extends Service {
    static final String CH_FG = "fz_watch", CH_AL = "fz_alarm";
    Handler h;
    Runnable r;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CH_FG, "مراقبة السكر", NotificationManager.IMPORTANCE_MIN));
            NotificationChannel a = new NotificationChannel(CH_AL, "إنذارات السكر", NotificationManager.IMPORTANCE_HIGH);
            a.enableVibration(true);
            nm.createNotificationChannel(a);
        }
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CH_FG) : new Notification.Builder(this);
        nb.setContentTitle("بيراقب سكر فيروز كل ٥ دقايق").setSmallIcon(getApplicationInfo().icon).setContentIntent(openApp(0)).setOngoing(true);
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, nb.build(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, nb.build());
        if (h == null) {
            h = new Handler(Looper.getMainLooper());
            r = new Runnable() { public void run() { new Thread(WatchService.this::check).start(); h.postDelayed(this, 5 * 60 * 1000); } };
            h.post(r);
        }
        return START_STICKY;
    }

    PendingIntent openApp(int code) {
        Intent open = getPackageManager().getLaunchIntentForPackage(getPackageName());
        return PendingIntent.getActivity(this, code, open, PendingIntent.FLAG_IMMUTABLE);
    }

    void check() {
        PowerManager.WakeLock wl = null;
        try {
            wl = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "fz:check");
            wl.acquire(90000);
            SharedPreferences p = getSharedPreferences("fz", MODE_PRIVATE);
            String url = p.getString("url", ""), hh = p.getString("h", "");
            if (url.isEmpty() || hh.isEmpty()) return;
            HttpURLConnection c = (HttpURLConnection) new URL(url + "/api/v1/entries/sgv.json?count=8&secret=" + hh).openConnection();
            c.setConnectTimeout(70000);
            c.setReadTimeout(70000);
            BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            JSONArray a = new JSONArray(sb.toString());
            if (a.length() == 0) return;
            long now = System.currentTimeMillis();
            JSONObject last = a.getJSONObject(0);
            for (int i = 1; i < a.length(); i++) if (a.getJSONObject(i).getLong("date") > last.getLong("date")) last = a.getJSONObject(i);
            long lt = last.getLong("date");
            int v = last.getInt("sgv");
            double age = (now - lt) / 60000.0;
            int g = Math.round(0.3f * p.getInt("wt", 20));
            if (age > 20) {
                if (once(p, "stale", 60 * 60000L)) notify(7101, "مفيش قرايات من الحساس", "آخر قراية من " + (int) age + " دقيقة. اتأكد إن موبايل فيروز معاه نت وجنبها.");
                return;
            }
            double n = 0, mx = 0, my = 0;
            for (int i = 0; i < a.length(); i++) { JSONObject e = a.getJSONObject(i); if (lt - e.getLong("date") <= 20 * 60000L) { n++; mx += e.getLong("date"); my += e.getInt("sgv"); } }
            double p20 = Double.NaN;
            if (n >= 3) {
                mx /= n; my /= n;
                double nu = 0, de = 0;
                for (int i = 0; i < a.length(); i++) { JSONObject e = a.getJSONObject(i); long t = e.getLong("date"); if (lt - t <= 20 * 60000L) { nu += (t - mx) * (e.getInt("sgv") - my); de += (t - mx) * (t - mx); } }
                double rate = de > 0 ? nu / de * 60000 : 0;
                p20 = v + rate * (20 + age);
            }
            if (v < 70) { if (once(p, "low", 15 * 60000L)) notify(7102, "هبوط: " + v, "اديها " + g + " جم سكر دلوقتي وقيس بعد ١٥ دقيقة."); }
            else if (!Double.isNaN(p20) && p20 < 70) { if (once(p, "pred", 20 * 60000L)) notify(7103, "هبوط متوقع: " + v + " ونازل", "بعد ٢٠ دقيقة حوالي " + Math.max(40, Math.round(p20)) + ". قيس صباع دلوقتي."); }
            else if (v >= 300) { if (once(p, "high", 3 * 3600000L)) notify(7104, "عالي: " + v, "افتح التطبيق: كيتون بول، وشوف التصحيح."); }
        } catch (Exception e) {
        } finally {
            if (wl != null && wl.isHeld()) wl.release();
        }
    }

    boolean once(SharedPreferences p, String k, long ms) {
        long l = p.getLong("a_" + k, 0), now = System.currentTimeMillis();
        if (now - l < ms) return false;
        p.edit().putLong("a_" + k, now).apply();
        return true;
    }

    void notify(int id, String t, String b) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CH_AL) : new Notification.Builder(this);
        nb.setContentTitle(t).setContentText(b).setStyle(new Notification.BigTextStyle().bigText(b)).setSmallIcon(getApplicationInfo().icon).setAutoCancel(true).setContentIntent(openApp(id)).setCategory(Notification.CATEGORY_ALARM);
        nm.notify(id, nb.build());
    }
}
