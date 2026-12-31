package vn.sobancaphe.app;

import android.app.Notification;
import android.os.Bundle;
import android.os.Parcelable;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.json.JSONObject;

/**
 * Đọc thông báo trên điện thoại (Zalo, app ngân hàng...). Mỗi tin giống tin báo tiền vào
 * (có "+số tiền" và chữ VND / đ / số dư / TK...) được cất vào hàng đợi cho app tự tích "đã trả".
 * Zalo hay gộp nhiều tin vào 1 thông báo: tách từng tin ra để không sót khoản nào.
 * Khi vừa được bật lại (hoặc mở app), đọc lại các thông báo đang còn trên máy.
 */
public class TienVaoService extends NotificationListenerService {
    static final Pattern MONEY = Pattern.compile("\\+\\s?\\d{1,3}(?:[.,]\\d{3})+|\\+\\s?\\d{4,}");
    static final Pattern BANK = Pattern.compile("(?iu)\\d\\s?(?:vnd|vnđ|đ)|s[ốo] d[ưu]|\\bsd\\b|\\btk\\b|t[àa]i kho[ảa]n|bi[ếe]n đ[ộo]ng|\\bgd\\b|giao d[ịi]ch");
    private static final Pattern WATCH = Pattern.compile("(?i)zalo|bank|tcb|momo|vcb|mbmobile|bidv|vietin|acb|tpb|vib|shb|ocb|zalopay");
    static volatile TienVaoService inst;

    @Override
    public void onListenerConnected() {
        inst = this;
        TienVaoStore.mark(this, "conn");
        scanAll();
    }

    @Override
    public void onListenerDisconnected() {
        if (inst == this) inst = null;
    }

    @Override
    public void onDestroy() {
        if (inst == this) inst = null;
        super.onDestroy();
    }

    /** Đọc lại mọi thông báo đang hiện trên máy. Trả về số tin tiền vào mới tìm thấy. */
    int scanAll() {
        int n = 0;
        try {
            StatusBarNotification[] a = getActiveNotifications();
            if (a != null) for (StatusBarNotification s : a) n += handle(s);
        } catch (Exception ignored) {}
        return n;
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        handle(sbn);
    }

    private int handle(StatusBarNotification sbn) {
        int found = 0;
        try {
            if (sbn == null || getPackageName().equals(sbn.getPackageName())) return 0;
            Notification n = sbn.getNotification();
            if (n == null || n.extras == null) return 0;
            TienVaoStore.mark(this, "seen");
            String pkg = sbn.getPackageName();
            Bundle ex = n.extras;
            String title = str(ex.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
            if (title.isEmpty()) title = str(ex.getCharSequence(Notification.EXTRA_TITLE));
            List<String> texts = new ArrayList<>();
            List<Long> times = new ArrayList<>();
            // 1) tin nhắn kiểu Zalo / Messenger: mỗi tin một mục
            Parcelable[] msgs = ex.getParcelableArray(Notification.EXTRA_MESSAGES);
            if (msgs != null) for (Parcelable p : msgs) {
                if (!(p instanceof Bundle)) continue;
                String t = str(((Bundle) p).getCharSequence("text"));
                if (!t.isEmpty()) { texts.add(t); times.add(((Bundle) p).getLong("time", 0)); }
            }
            // 2) kiểu hộp thư: mỗi dòng một mục
            if (texts.isEmpty()) {
                CharSequence[] lines = ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
                if (lines != null) for (CharSequence l : lines) { String t = str(l); if (!t.isEmpty()) { texts.add(t); times.add(0L); } }
            }
            // 3) thông báo thường
            CharSequence big = ex.getCharSequence(Notification.EXTRA_BIG_TEXT);
            String one = str(big != null ? big : ex.getCharSequence(Notification.EXTRA_TEXT));
            if (texts.isEmpty() && !one.isEmpty()) { texts.add(one); times.add(0L); }
            if (texts.isEmpty() && n.tickerText != null) { texts.add(str(n.tickerText)); times.add(0L); }
            boolean watch = WATCH.matcher(pkg).find();
            for (int i = 0; i < texts.size(); i++) {
                String text = texts.get(i), all = title + "\n" + text;
                boolean ok = MONEY.matcher(all).find() && BANK.matcher(all).find();
                if (watch || ok) TienVaoStore.log(this, pkg, title, text, sbn.getPostTime(), ok);
                if (!ok) continue;
                long ts = times.get(i) > 0 ? times.get(i) : sbn.getPostTime();
                String h = Integer.toHexString((pkg + "|" + text).hashCode());
                JSONObject o = new JSONObject();
                o.put("id", ts + "_" + h);
                o.put("h", h);
                o.put("pkg", pkg);
                o.put("title", title);
                o.put("text", text);
                o.put("ts", ts);
                if (TienVaoStore.add(this, o)) { TienVaoPlugin.emit(o); found++; }
            }
        } catch (Exception ignored) {
        }
        return found;
    }

    private static String str(CharSequence c) {
        return c == null ? "" : c.toString().trim();
    }
}
