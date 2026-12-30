package vn.sobancaphe.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Báo thức giao hàng kiểu đồng hồ báo thức: đến giờ thì điện thoại kêu chuông báo thức liên tục,
 * bật màn hình lên và hiện danh sách đơn cần giao (BaoThucActivity) cho tới khi bấm Tắt.
 * Danh sách báo thức do app gửi xuống (datBaoThuc), lưu lại để đặt lại sau khi khởi động lại máy.
 */
public final class BaoThuc {
    static final String CH = "bao-thuc", PREF = "caphe-baothuc";
    static final String A_RING = "vn.sobancaphe.app.BAO_THUC", A_STOP = "vn.sobancaphe.app.BAO_THUC_TAT", A_SNOOZE = "vn.sobancaphe.app.BAO_THUC_LAI";
    static final int SNOOZE_ID = 2999, NOTI = 7000, SNOOZE_MIN = 10;

    private BaoThuc() {}

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    static void channel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null || nm.getNotificationChannel(CH) != null) return;
        NotificationChannel ch = new NotificationChannel(CH, "Báo thức giao hàng (trước 12 tiếng)", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Kêu chuông báo thức 12 tiếng trước giờ hẹn giao");
        Uri u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        ch.setSound(u, new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[] {0, 900, 500, 900, 500, 900, 500, 900});
        ch.enableLights(true);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        ch.setBypassDnd(true);
        nm.createNotificationChannel(ch);
    }

    private static int imm() { return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0; }

    static PendingIntent bcast(Context c, String action, int id) {
        Intent i = new Intent(c, BaoThucReceiver.class).setAction(action).putExtra("id", id);
        int rc = (A_RING.equals(action) ? 0 : A_STOP.equals(action) ? 10000 : 20000) + id;
        return PendingIntent.getBroadcast(c, rc, i, PendingIntent.FLAG_UPDATE_CURRENT | imm());
    }

    static PendingIntent screen(Context c, int id) {
        Intent i = new Intent(c, BaoThucActivity.class).putExtra("id", id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION);
        return PendingIntent.getActivity(c, 30000 + id, i, PendingIntent.FLAG_UPDATE_CURRENT | imm());
    }

    static PendingIntent openApp(Context c) {
        Intent i = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (i == null) i = new Intent();
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("go", "lich-giao");
        return PendingIntent.getActivity(c, 40000, i, PendingIntent.FLAG_UPDATE_CURRENT | imm());
    }

    static JSONArray items(Context c) {
        try { return new JSONArray(prefs(c).getString("items", "[]")); } catch (Exception e) { return new JSONArray(); }
    }

    static JSONObject find(Context c, int id) {
        try {
            if (id == SNOOZE_ID) return new JSONObject(prefs(c).getString("snooze", "{}"));
            JSONArray a = items(c);
            for (int k = 0; k < a.length(); k++) if (a.getJSONObject(k).optInt("id") == id) return a.getJSONObject(k);
        } catch (Exception ignored) {}
        return null;
    }

    static boolean exactOk(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        AlarmManager am = c.getSystemService(AlarmManager.class);
        return am != null && am.canScheduleExactAlarms();
    }

    static boolean fullOk(Context c) {
        if (Build.VERSION.SDK_INT < 34) return true;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        return nm != null && nm.canUseFullScreenIntent();
    }

    private static void at(Context c, int id, long when) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        PendingIntent p = bcast(c, A_RING, id);
        try {
            if (exactOk(c)) am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, openApp(c)), p);
            else if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
            else am.set(AlarmManager.RTC_WAKEUP, when, p);
        } catch (SecurityException e) {
            if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
        }
    }

    /** Thay toàn bộ danh sách báo thức bằng danh sách mới từ app. */
    static void set(Context c, JSONArray list) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        JSONArray old = items(c);
        for (int k = 0; k < old.length(); k++) {
            int id = old.optJSONObject(k) != null ? old.optJSONObject(k).optInt("id") : -1;
            if (id >= 0 && am != null) am.cancel(bcast(c, A_RING, id));
        }
        prefs(c).edit().putString("items", list.toString()).apply();
        planAll(c);
    }

    /** Đặt lại mọi báo thức chưa tới giờ (gọi khi app gửi danh sách mới và sau khi bật máy). */
    static void planAll(Context c) {
        long now = System.currentTimeMillis();
        JSONArray a = items(c);
        for (int k = 0; k < a.length(); k++) {
            JSONObject o = a.optJSONObject(k);
            if (o != null && o.optLong("at") > now) at(c, o.optInt("id"), o.optLong("at"));
        }
        JSONObject s = find(c, SNOOZE_ID);
        if (s != null && s.optLong("at") > now) at(c, SNOOZE_ID, s.optLong("at"));
    }

    static void snooze(Context c, int id) {
        stop(c, id);
        JSONObject o = find(c, id);
        if (o == null) return;
        try {
            JSONObject s = new JSONObject(o.toString());
            long when = System.currentTimeMillis() + SNOOZE_MIN * 60000L;
            s.put("id", SNOOZE_ID).put("at", when);
            prefs(c).edit().putString("snooze", s.toString()).apply();
            at(c, SNOOZE_ID, when);
        } catch (Exception ignored) {}
    }

    /** Thử: kêu sau vài giây với nội dung app gửi xuống. */
    static void test(Context c, JSONObject o, int sec) {
        try {
            long when = System.currentTimeMillis() + sec * 1000L;
            o.put("id", SNOOZE_ID).put("at", when);
            prefs(c).edit().putString("snooze", o.toString()).apply();
            at(c, SNOOZE_ID, when);
        } catch (Exception ignored) {}
    }

    static void stop(Context c, int id) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(NOTI + id);
    }

    static String text(JSONObject o) {
        StringBuilder b = new StringBuilder();
        JSONArray l = o.optJSONArray("lines");
        if (l != null) for (int k = 0; k < l.length(); k++) { if (k > 0) b.append('\n'); b.append(l.optString(k)); }
        return b.toString();
    }

    /** Đến giờ: thông báo kêu liên tục (FLAG_INSISTENT) và mở màn hình báo thức. */
    static void ring(Context c, int id) {
        JSONObject o = find(c, id);
        if (o == null) return;
        channel(c);
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        int icon = c.getResources().getIdentifier("ic_stat_cafe", "drawable", c.getPackageName());
        if (icon == 0) icon = c.getApplicationInfo().icon;
        String title = o.optString("title", "⏰ Báo thức giao hàng"), body = text(o);
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH) : new Notification.Builder(c);
        nb.setSmallIcon(icon).setContentTitle(title).setContentText(body.split("\n", 2)[0])
            .setStyle(new Notification.BigTextStyle().bigText(body))
            .setCategory(Notification.CATEGORY_ALARM).setPriority(Notification.PRIORITY_MAX)
            .setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true).setAutoCancel(false)
            .setContentIntent(screen(c, id)).setFullScreenIntent(screen(c, id), true)
            .setDeleteIntent(bcast(c, A_STOP, id))
            .addAction(new Notification.Action.Builder(0, "Tắt", bcast(c, A_STOP, id)).build())
            .addAction(new Notification.Action.Builder(0, "Báo lại " + SNOOZE_MIN + " phút", bcast(c, A_SNOOZE, id)).build());
        if (Build.VERSION.SDK_INT < 26) {
            nb.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)).setVibrate(new long[] {0, 900, 500, 900});
        }
        Notification n = nb.build();
        n.flags |= Notification.FLAG_INSISTENT | Notification.FLAG_NO_CLEAR;
        try { nm.notify(NOTI + id, n); } catch (SecurityException ignored) {}
    }
}
