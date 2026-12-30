package vn.sobancaphe.app;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.regex.Pattern;
import org.json.JSONObject;

/**
 * Đọc thông báo trên điện thoại (Zalo, app ngân hàng...). Thông báo nào giống tin báo tiền vào
 * (có "+số tiền" và chữ VND / đ / số dư / TK...) thì cất vào hàng đợi cho app tự tích "đã trả".
 * Các thông báo khác bỏ qua, không lưu.
 */
public class TienVaoService extends NotificationListenerService {
    private static final Pattern MONEY = Pattern.compile("\\+\\s?\\d{1,3}(?:[.,]\\d{3})+|\\+\\s?\\d{4,}");
    private static final Pattern BANK = Pattern.compile("(?iu)\\d\\s?(?:vnd|vnđ|đ)|s[ốo] d[ưu]|\\bsd\\b|\\btk\\b|t[àa]i kho[ảa]n|bi[ếe]n đ[ộo]ng|\\bgd\\b|giao d[ịi]ch");

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            if (sbn == null || getPackageName().equals(sbn.getPackageName())) return;
            Notification n = sbn.getNotification();
            if (n == null || n.extras == null) return;
            Bundle ex = n.extras;
            String title = str(ex.getCharSequence(Notification.EXTRA_TITLE));
            CharSequence big = ex.getCharSequence(Notification.EXTRA_BIG_TEXT);
            StringBuilder text = new StringBuilder(str(big != null ? big : ex.getCharSequence(Notification.EXTRA_TEXT)));
            CharSequence[] lines = ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
            if (lines != null) for (CharSequence l : lines) { String s = str(l); if (s.length() > 0 && text.indexOf(s) < 0) text.append('\n').append(s); }
            String all = title + "\n" + text;
            if (!MONEY.matcher(all).find() || !BANK.matcher(all).find()) return;
            JSONObject o = new JSONObject();
            String h = Integer.toHexString((sbn.getPackageName() + "|" + all).hashCode());
            o.put("id", sbn.getPostTime() + "_" + h);
            o.put("h", h);
            o.put("pkg", sbn.getPackageName());
            o.put("title", title);
            o.put("text", text.toString());
            o.put("ts", sbn.getPostTime());
            if (TienVaoStore.add(this, o)) TienVaoPlugin.emit(o);
        } catch (Exception ignored) {
        }
    }

    private static String str(CharSequence c) {
        return c == null ? "" : c.toString().trim();
    }
}
