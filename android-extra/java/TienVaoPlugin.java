package vn.sobancaphe.app;

import android.content.Intent;
import android.provider.Settings;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import org.json.JSONArray;
import org.json.JSONObject;

/** Cầu nối cho app: xem đã bật quyền đọc thông báo chưa, mở cài đặt, lấy và xoá tin tiền vào. */
@CapacitorPlugin(name = "TienVao")
public class TienVaoPlugin extends Plugin {
    private static TienVaoPlugin inst;

    @Override
    public void load() {
        inst = this;
        try { baoThucChannel(); } catch (Exception ignored) {}
    }

    /** Kênh thông báo "Báo thức giao hàng": kêu bằng chuông báo thức, rung dài, hiện cả trên màn hình khoá. */
    private void baoThucChannel() {
        if (android.os.Build.VERSION.SDK_INT < 26) return;
        android.app.NotificationManager nm = getContext().getSystemService(android.app.NotificationManager.class);
        if (nm == null || nm.getNotificationChannel("bao-thuc") != null) return;
        android.app.NotificationChannel ch = new android.app.NotificationChannel("bao-thuc", "Báo thức giao hàng (trước 12 tiếng)", android.app.NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Kêu chuông báo thức 12 tiếng trước giờ hẹn giao");
        android.net.Uri u = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM);
        if (u == null) u = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION);
        ch.setSound(u, new android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_ALARM)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[] {0, 900, 500, 900, 500, 900, 500, 900});
        ch.enableLights(true);
        ch.setLockscreenVisibility(android.app.Notification.VISIBILITY_PUBLIC);
        ch.setBypassDnd(true);
        nm.createNotificationChannel(ch);
    }

    @PluginMethod
    public void baoThuc(PluginCall call) {
        try { baoThucChannel(); call.resolve(); } catch (Exception e) { call.reject(String.valueOf(e.getMessage())); }
    }

    static void emit(JSONObject o) {
        TienVaoPlugin p = inst;
        if (p == null) return;
        try { p.notifyListeners("tien", JSObject.fromJSONObject(o)); } catch (Exception ignored) {}
    }

    private boolean enabled() {
        String s = Settings.Secure.getString(getContext().getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(getContext().getPackageName());
    }

    @PluginMethod
    public void status(PluginCall call) {
        JSObject r = new JSObject();
        r.put("on", enabled());
        call.resolve(r);
    }

    @PluginMethod
    public void openSettings(PluginCall call) {
        try {
            Intent i = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("Không mở được cài đặt: " + e.getMessage());
        }
    }

    @PluginMethod
    public void openAppInfo(PluginCall call) {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + getContext().getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("Không mở được cài đặt: " + e.getMessage());
        }
    }

    @PluginMethod
    public void pending(PluginCall call) {
        try {
            JSObject r = new JSObject();
            r.put("items", new JSArray(TienVaoStore.all(getContext())));
            call.resolve(r);
        } catch (Exception e) {
            call.reject(e.getMessage());
        }
    }

    @PluginMethod
    public void ack(PluginCall call) {
        JSArray ids = call.getArray("ids");
        if (ids != null) TienVaoStore.remove(getContext(), ids);
        call.resolve();
    }
}
