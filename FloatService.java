package com.fairouz.dose;

import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.widget.TextView;

public class FloatService extends Service {
    static FloatService me;
    WindowManager wm;
    TextView tv;
    WindowManager.LayoutParams lp;
    Handler h = new Handler(Looper.getMainLooper());
    Runnable tick = new Runnable() { public void run() { show(); h.postDelayed(this, 60000); } };

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {
        me = this;
        if (tv == null) {
            wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            tv = new TextView(this);
            tv.setTextSize(18);
            tv.setTextColor(0xFFFFFFFF);
            tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            int pd = (int) (12 * getResources().getDisplayMetrics().density);
            tv.setPadding(pd, pd / 2, pd, pd / 2);
            lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.START;
            SharedPreferences p = getSharedPreferences("fz", MODE_PRIVATE);
            lp.x = p.getInt("fx", 30);
            lp.y = p.getInt("fy", 300);
            tv.setOnTouchListener(new android.view.View.OnTouchListener() {
                float sx, sy; int ox, oy; long st;
                public boolean onTouch(android.view.View v, MotionEvent e) {
                    switch (e.getAction()) {
                        case MotionEvent.ACTION_DOWN: sx = e.getRawX(); sy = e.getRawY(); ox = lp.x; oy = lp.y; st = System.currentTimeMillis(); return true;
                        case MotionEvent.ACTION_MOVE: lp.x = ox + (int) (e.getRawX() - sx); lp.y = oy + (int) (e.getRawY() - sy); wm.updateViewLayout(tv, lp); return true;
                        case MotionEvent.ACTION_UP:
                            getSharedPreferences("fz", MODE_PRIVATE).edit().putInt("fx", lp.x).putInt("fy", lp.y).apply();
                            if (Math.abs(e.getRawX() - sx) < 12 && Math.abs(e.getRawY() - sy) < 12 && System.currentTimeMillis() - st < 400) {
                                Intent o = getPackageManager().getLaunchIntentForPackage(getPackageName());
                                o.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(o);
                            }
                            return true;
                    }
                    return false;
                }
            });
            try { wm.addView(tv, lp); } catch (Exception e) { stopSelf(); return START_NOT_STICKY; }
            h.post(tick);
        }
        show();
        return START_STICKY;
    }

    void show() {
        if (tv == null) return;
        SharedPreferences p = getSharedPreferences("fz", MODE_PRIVATE);
        int v = p.getInt("lv", 0);
        long t = p.getLong("lt", 0);
        long age = t == 0 ? 99 : (System.currentTimeMillis() - t) / 60000;
        boolean stale = age > 15;
        tv.setText(v == 0 ? "--" : v + (stale ? "" : " " + WatchService.arrow(p.getString("ld", ""))));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(999);
        g.setColor(FzWidget.color(v, stale));
        tv.setBackground(g);
        tv.setAlpha(0.92f);
    }

    @Override
    public void onDestroy() {
        h.removeCallbacks(tick);
        try { if (tv != null) wm.removeView(tv); } catch (Exception e) { }
        tv = null; me = null;
        super.onDestroy();
    }
}
