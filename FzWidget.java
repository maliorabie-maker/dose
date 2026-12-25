package com.fairouz.dose;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.widget.RemoteViews;

public class FzWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) { render(c, m, ids); }

    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, FzWidget.class));
        if (ids.length > 0) render(c, m, ids);
    }

    static int color(int v, boolean stale) {
        if (stale) return Color.parseColor("#94A3B8");
        if (v < 70) return Color.parseColor("#D64545");
        if (v <= 180) return Color.parseColor("#1F9D6B");
        if (v <= 250) return Color.parseColor("#E0962B");
        return Color.parseColor("#D9622B");
    }

    static void render(Context c, AppWidgetManager m, int[] ids) {
        SharedPreferences p = c.getSharedPreferences("fz", Context.MODE_PRIVATE);
        int v = p.getInt("lv", 0);
        long t = p.getLong("lt", 0);
        long age = t == 0 ? -1 : (System.currentTimeMillis() - t) / 60000;
        boolean stale = age < 0 || age > 15;
        Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        PendingIntent pi = PendingIntent.getActivity(c, 9, open, PendingIntent.FLAG_IMMUTABLE);
        for (int id : ids) {
            RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.fz_widget);
            rv.setTextViewText(R.id.fz_v, v == 0 ? "--" : String.valueOf(v));
            rv.setTextColor(R.id.fz_v, color(v, stale));
            rv.setTextViewText(R.id.fz_a, stale ? "" : WatchService.arrow(p.getString("ld", "")));
            rv.setTextColor(R.id.fz_a, color(v, stale));
            rv.setTextViewText(R.id.fz_t, age < 0 ? "افتح التطبيق" : "من " + age + " د");
            rv.setOnClickPendingIntent(R.id.fz_root, pi);
            m.updateAppWidget(id, rv);
        }
    }
}
