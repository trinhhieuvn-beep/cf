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
        try { BaoThuc.channel(getContext()); } catch (Exception ignored) {}
    }

    @PluginMethod
    public void baoThuc(PluginCall call) {
        try { BaoThuc.channel(getContext()); call.resolve(); } catch (Exception e) { call.reject(String.valueOf(e.getMessage())); }
    }

    /** App gửi danh sách báo thức: [{id, at, title, lines:[...]}]. */
    @PluginMethod
    public void datBaoThuc(PluginCall call) {
        try {
            JSArray a = call.getArray("items");
            BaoThuc.channel(getContext());
            BaoThuc.set(getContext(), a != null ? new JSONArray(a.toString()) : new JSONArray());
            call.resolve(quyen());
        } catch (Exception e) { call.reject(String.valueOf(e.getMessage())); }
    }

    @PluginMethod
    public void thuBaoThuc(PluginCall call) {
        try {
            JSObject o = call.getObject("item");
            BaoThuc.channel(getContext());
            BaoThuc.test(getContext(), o != null ? new JSONObject(o.toString()) : new JSONObject(), call.getInt("sec", 5));
            call.resolve(quyen());
        } catch (Exception e) { call.reject(String.valueOf(e.getMessage())); }
    }

    private JSObject quyen() {
        JSObject r = new JSObject();
        r.put("exact", BaoThuc.exactOk(getContext()));
        r.put("full", BaoThuc.fullOk(getContext()));
        return r;
    }

    @PluginMethod
    public void quyenBaoThuc(PluginCall call) { call.resolve(quyen()); }

    /** Mở cài đặt quyền: loai = "full" (hiện toàn màn hình) hoặc "exact" (báo thức và lời nhắc). */
    @PluginMethod
    public void moQuyenBaoThuc(PluginCall call) {
        String loai = call.getString("loai", "full");
        String act = "full".equals(loai) ? (android.os.Build.VERSION.SDK_INT >= 34 ? Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT : null)
            : (android.os.Build.VERSION.SDK_INT >= 31 ? Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM : null);
        try {
            Intent i = act != null ? new Intent(act, android.net.Uri.parse("package:" + getContext().getPackageName()))
                : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + getContext().getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) { call.reject("Không mở được cài đặt: " + e.getMessage()); }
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
        boolean on = enabled();
        if (on && TienVaoService.inst == null) rebind();
        JSObject r = new JSObject();
        r.put("on", on);
        r.put("running", TienVaoService.inst != null);
        r.put("conn", TienVaoStore.when(getContext(), "conn"));
        r.put("seen", TienVaoStore.when(getContext(), "seen"));
        call.resolve(r);
    }

    private void rebind() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 24)
                android.service.notification.NotificationListenerService.requestRebind(new android.content.ComponentName(getContext(), TienVaoService.class));
        } catch (Exception ignored) {}
    }

    /** Đọc lại các thông báo đang có trên máy (ví dụ tin chuyển khoản đến lúc app chưa đọc được). */
    @PluginMethod
    public void scan(PluginCall call) {
        JSObject r = new JSObject();
        TienVaoService s = TienVaoService.inst;
        if (s == null) { if (enabled()) rebind(); r.put("ok", false); r.put("found", 0); }
        else { r.put("ok", true); r.put("found", s.scanAll()); }
        call.resolve(r);
    }

    /** Gửi ảnh (hoá đơn) thẳng vào 1 app: pkg = com.zing.zalo, com.facebook.orca...; không có pkg thì mở bảng chọn app. */
    @PluginMethod
    public void guiAnh(PluginCall call) {
        String path = call.getString("path", null), pkg = call.getString("pkg", null);
        try {
            android.net.Uri src = android.net.Uri.parse(path);
            java.io.File f = new java.io.File(src.getPath());
            android.net.Uri u = androidx.core.content.FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".fileprovider", f);
            Intent i = new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            i.setClipData(android.content.ClipData.newRawUri("", u));
            if (pkg != null && !pkg.isEmpty()) {
                i.setPackage(pkg);
                getContext().startActivity(i);
            } else {
                Intent c = Intent.createChooser(i, "Gửi hóa đơn");
                c.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                getContext().startActivity(c);
            }
            call.resolve();
        } catch (android.content.ActivityNotFoundException e) {
            call.reject("Máy chưa cài app này", "not_installed");
        } catch (Exception e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }

    @PluginMethod
    public void logs(PluginCall call) {
        try {
            JSObject r = new JSObject();
            r.put("items", new JSArray(TienVaoStore.logs(getContext())));
            call.resolve(r);
        } catch (Exception e) { call.reject(String.valueOf(e.getMessage())); }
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
