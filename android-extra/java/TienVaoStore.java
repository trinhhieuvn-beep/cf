package vn.sobancaphe.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

/** Hàng đợi tin báo tiền vào, lưu trong máy để app xử lý khi mở lên (kể cả lúc app đang tắt). */
final class TienVaoStore {
    private static final String PREF = "tienvao", KEY = "q", SEEN = "seen";
    private static final int MAX = 200;

    private TienVaoStore() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    private static JSONArray read(SharedPreferences p, String k) {
        try { return new JSONArray(p.getString(k, "[]")); } catch (Exception e) { return new JSONArray(); }
    }

    /** Thêm 1 tin. Trả về false nếu tin này đã có (Zalo hay đăng lại cùng 1 thông báo). */
    static synchronized boolean add(Context c, JSONObject o) {
        SharedPreferences p = sp(c);
        JSONArray seen = read(p, SEEN), q = read(p, KEY);
        String h = o.optString("h");
        for (int i = 0; i < seen.length(); i++) if (h.equals(seen.optString(i))) return false;
        seen.put(h);
        q.put(o);
        JSONArray s2 = new JSONArray(), q2 = new JSONArray();
        for (int i = Math.max(0, seen.length() - MAX); i < seen.length(); i++) s2.put(seen.optString(i));
        for (int i = Math.max(0, q.length() - MAX); i < q.length(); i++) q2.put(q.opt(i));
        p.edit().putString(SEEN, s2.toString()).putString(KEY, q2.toString()).apply();
        return true;
    }

    static synchronized String all(Context c) {
        return read(sp(c), KEY).toString();
    }

    /** Xoá các tin app đã xử lý xong. */
    static synchronized void remove(Context c, JSONArray ids) {
        SharedPreferences p = sp(c);
        JSONArray q = read(p, KEY), q2 = new JSONArray();
        for (int i = 0; i < q.length(); i++) {
            JSONObject o = q.optJSONObject(i);
            if (o == null) continue;
            boolean drop = false;
            for (int j = 0; j < ids.length(); j++) if (o.optString("id").equals(ids.optString(j))) { drop = true; break; }
            if (!drop) q2.put(o);
        }
        p.edit().putString(KEY, q2.toString()).apply();
    }
}
