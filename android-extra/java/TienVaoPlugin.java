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
