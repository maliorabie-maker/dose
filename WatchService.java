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
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONArray;
import org.json.JSONObject;

public class WatchService extends Service {
    static final String CH_FG = "fz_watch";
    static WatchService me;
    Handler h;
    Runnable r;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {
        me = this;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel(CH_FG, "السكر الحالي", NotificationManager.IMPORTANCE_LOW));
        Notification fg = fgNote("بيراقب السكر كل 5 دقايق", "");
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, fg, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, fg);
        if (h == null) {
            h = new Handler(Looper.getMainLooper());
            r = new Runnable() { public void run() { new Thread(WatchService.this::check).start(); h.postDelayed(this, 5 * 60 * 1000); } };
            h.post(r);
        }
        return START_STICKY;
    }

    Notification fgNote(String t, String b) {
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CH_FG) : new Notification.Builder(this);
        nb.setContentTitle(t).setSmallIcon(getApplicationInfo().icon).setContentIntent(openApp(0)).setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false);
        if (!b.isEmpty()) nb.setContentText(b);
        return nb.build();
    }

    static String arrow(String d) {
        switch (d == null ? "" : d) {
            case "DoubleUp": return "⇈"; case "SingleUp": return "↑"; case "FortyFiveUp": return "↗"; case "Flat": return "→";
            case "FortyFiveDown": return "↘"; case "SingleDown": return "↓"; case "DoubleDown": return "⇊"; default: return "";
        }
    }

    void publish(int v, String dir, long t) {
        getSharedPreferences("fz", MODE_PRIVATE).edit().putInt("lv", v).putString("ld", dir).putLong("lt", t).apply();
        long age = (System.currentTimeMillis() - t) / 60000;
        try { getSystemService(NotificationManager.class).notify(1, fgNote(v + " " + arrow(dir), "من " + age + " دقيقة")); } catch (Exception e) { }
        try { FzWidget.refresh(this); } catch (Exception e) { }
        try {
            SharedPreferences p = getSharedPreferences("fz", MODE_PRIVATE);
            int wp = p.getInt("wpush", 0);
            long now = System.currentTimeMillis();
            if (wp > 0 && age <= 15 && now - p.getLong("wpLast", 0) >= wp * 60000L - 30000) {
                p.edit().putLong("wpLast", now).apply();
                NotificationManager nm = getSystemService(NotificationManager.class);
                if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel("fz_wrist") == null) {
                    NotificationChannel c = new NotificationChannel("fz_wrist", "السكر على الساعة", NotificationManager.IMPORTANCE_DEFAULT);
                    c.setSound(null, null); c.enableVibration(false);
                    nm.createNotificationChannel(c);
                }
                Notification.Builder nb = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, "fz_wrist") : new Notification.Builder(this);
                nb.setContentTitle("السكر " + v + " " + arrow(dir)).setContentText("من " + age + " دقيقة").setSmallIcon(getApplicationInfo().icon).setAutoCancel(true).setContentIntent(openApp(7200)).setTimeoutAfter(wp * 60000L);
                nm.cancel(7200);
                nm.notify(7200, nb.build());
            }
        } catch (Exception e) { }
        try { if (FloatService.me != null) FloatService.me.show(); } catch (Exception e) { }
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
            HttpURLConnection c = (HttpURLConnection) new URL(url + "/api/v1/entries/sgv.json?count=30&secret=" + hh).openConnection();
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
            String dir = last.optString("direction", "");
            new Handler(Looper.getMainLooper()).post(() -> publish(v, dir, lt));
            double age = (now - lt) / 60000.0;
            int g = Math.round(0.3f * p.getInt("wt", 20));
            int lo = p.getInt("lo", 70), hi = p.getInt("hi", 250), hiD = p.getInt("hiD", 20), stl = p.getInt("stale", 20), fast = p.getInt("fast", 2);
            if (age > stl) {
                if (once(p, "stale", 60 * 60000L)) notify(7101, "مفيش قرايات من الحساس", "آخر قراية من " + (int) age + " دقيقة. اتأكد إن موبايلها معاه نت وجنبها.");
                return;
            }
            double n = 0, mx = 0, my = 0;
            for (int i = 0; i < a.length(); i++) { JSONObject e = a.getJSONObject(i); if (lt - e.getLong("date") <= 20 * 60000L) { n++; mx += e.getLong("date"); my += e.getInt("sgv"); } }
            double p20 = Double.NaN, rate = 0;
            if (n >= 3) {
                mx /= n; my /= n;
                double nu = 0, de = 0;
                for (int i = 0; i < a.length(); i++) { JSONObject e = a.getJSONObject(i); long t = e.getLong("date"); if (lt - t <= 20 * 60000L) { nu += (t - mx) * (e.getInt("sgv") - my); de += (t - mx) * (t - mx); } }
                rate = de > 0 ? nu / de * 60000 : 0;
                p20 = v + rate * (20 + age);
            }
            if (v < 55) { if (once(p, "ulow", 5 * 60000L)) notify(7105, "هبوط شديد: " + v, "اديها " + g + " جم سكر فوراً وقيس بعد 15 دقيقة."); }
            else if (v < lo) { if (once(p, "low", 15 * 60000L)) notify(7102, "هبوط: " + v, v < 70 ? "اديها " + g + " جم سكر دلوقتي وقيس بعد 15 دقيقة." : "قرّب من الهبوط: قيس صباع."); }
            else if (!Double.isNaN(p20) && p20 < 70) { if (once(p, "pred", 20 * 60000L)) notify(7103, "هبوط متوقع: " + v + " ونازل", "بعد 20 دقيقة حوالي " + Math.max(40, Math.round(p20)) + ". قيس صباع دلوقتي."); }
            else if (fast > 0 && !Double.isNaN(p20) && Math.abs(rate) >= fast) { if (once(p, "fast", 30 * 60000L)) notify(7106, (rate < 0 ? "نازل بسرعة: " : "طالع بسرعة: ") + v, (rate < 0 ? "نازل " : "طالع ") + Math.round(Math.abs(rate) * 10) / 10.0 + " في الدقيقة. افتح التطبيق."); }
            if (v >= hi) {
                boolean held = true, older = false;
                for (int i = 0; i < a.length(); i++) { JSONObject e = a.getJSONObject(i); long t = e.getLong("date"); if (lt - t <= hiD * 60000L) { if (e.getInt("sgv") < hi) held = false; } else older = true; }
                if ((hiD == 0 || (held && older)) && once(p, "high", 3 * 3600000L)) notify(7104, "عالي: " + v, "افتح التطبيق: كيتون بول، وشوف التصحيح.");
            }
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
        String snd = getSharedPreferences("fz", MODE_PRIVATE).getString("snd", "alarm");
        String ch = "fz_al_" + snd;
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(ch) == null) {
            NotificationChannel a = new NotificationChannel(ch, snd.equals("alarm") ? "إنذارات السكر (صوت منبه)" : snd.equals("notif") ? "إنذارات السكر (صوت إشعار)" : "إنذارات السكر (اهتزاز بس)", NotificationManager.IMPORTANCE_HIGH);
            a.enableVibration(true);
            a.setVibrationPattern(new long[]{0, 600, 300, 600, 300, 900});
            if (snd.equals("vib")) a.setSound(null, null);
            else {
                Uri u = RingtoneManager.getDefaultUri(snd.equals("alarm") ? RingtoneManager.TYPE_ALARM : RingtoneManager.TYPE_NOTIFICATION);
                a.setSound(u, new AudioAttributes.Builder().setUsage(snd.equals("alarm") ? AudioAttributes.USAGE_ALARM : AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            }
            a.setBypassDnd(snd.equals("alarm"));
            nm.createNotificationChannel(a);
        }
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, ch) : new Notification.Builder(this);
        nb.setContentTitle(t).setContentText(b).setStyle(new Notification.BigTextStyle().bigText(b)).setSmallIcon(getApplicationInfo().icon).setAutoCancel(true).setContentIntent(openApp(id)).setCategory(Notification.CATEGORY_ALARM);
        nm.notify(id, nb.build());
    }
}
