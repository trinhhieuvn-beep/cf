package vn.sobancaphe.app;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Màn hình báo thức: hiện trên cả màn hình khoá, kèm danh sách đơn cần giao. */
public class BaoThucActivity extends Activity {
    private int id = -1;
    private static final int BG = Color.rgb(29, 20, 16), CREMA = Color.rgb(216, 167, 106), TXT = Color.rgb(243, 233, 223);

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
            | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        show(getIntent());
    }

    @Override
    protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); show(i); }

    private int dp(float v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    private Button btn(String t, int bg, int fg, View.OnClickListener l) {
        Button x = new Button(this);
        x.setText(t); x.setAllCaps(false); x.setTextColor(fg); x.setTextSize(18); x.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable g = new GradientDrawable(); g.setColor(bg); g.setCornerRadius(dp(28)); x.setBackground(g);
        x.setMinHeight(dp(56)); x.setOnClickListener(l);
        return x;
    }

    private void show(Intent i) {
        id = i.getIntExtra("id", -1);
        JSONObject o = BaoThuc.find(this, id);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG); root.setPadding(dp(22), dp(40), dp(22), dp(26));

        TextView clock = new TextView(this);
        clock.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()));
        clock.setTextColor(TXT); clock.setTextSize(60); clock.setTypeface(Typeface.DEFAULT_BOLD); clock.setGravity(Gravity.CENTER);
        root.addView(clock);

        TextView title = new TextView(this);
        title.setText(o != null ? o.optString("title", "⏰ Báo thức giao hàng") : "⏰ Báo thức giao hàng");
        title.setTextColor(CREMA); title.setTextSize(21); title.setTypeface(Typeface.DEFAULT_BOLD); title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(6), 0, dp(14));
        root.addView(title);

        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        JSONArray l = o != null ? o.optJSONArray("lines") : null;
        if (l == null || l.length() == 0) { l = new JSONArray(); l.put("Mở app để xem đơn cần giao."); }
        for (int k = 0; k < l.length(); k++) {
            String s = l.optString(k);
            TextView t = new TextView(this);
            boolean head = !s.startsWith("•");
            t.setText(head ? s : s.substring(1).trim());
            t.setTextColor(head ? CREMA : TXT); t.setTextSize(head ? 15 : 18);
            if (head) { t.setTypeface(Typeface.DEFAULT_BOLD); t.setPadding(dp(4), dp(14), dp(4), dp(4)); }
            else {
                GradientDrawable g = new GradientDrawable(); g.setColor(Color.argb(28, 255, 255, 255)); g.setCornerRadius(dp(14));
                t.setBackground(g); t.setPadding(dp(14), dp(12), dp(14), dp(12));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(8);
            list.addView(t, lp);
        }
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL); row.setPadding(0, dp(14), 0, dp(10));
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, -2, 1f); half.setMargins(dp(4), 0, dp(4), 0);
        row.addView(btn("Báo lại " + BaoThuc.SNOOZE_MIN + " phút", Color.argb(40, 255, 255, 255), TXT, v -> { BaoThuc.snooze(this, id); finish(); }), half);
        row.addView(btn("Mở app", Color.argb(40, 255, 255, 255), TXT, v -> { BaoThuc.stop(this, id); open(); }), half);
        root.addView(row);
        root.addView(btn("TẮT BÁO THỨC", CREMA, BG, v -> { BaoThuc.stop(this, id); finish(); }), new LinearLayout.LayoutParams(-1, dp(64)));
        setContentView(root);
    }

    private void open() {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                KeyguardManager km = getSystemService(KeyguardManager.class);
                if (km != null && km.isKeyguardLocked()) km.requestDismissKeyguard(this, null);
            }
            Intent i = getPackageManager().getLaunchIntentForPackage(getPackageName());
            if (i != null) { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP); i.putExtra("go", "lich-giao"); startActivity(i); }
        } catch (Exception ignored) {}
        finish();
    }

    @Override
    public void onBackPressed() { /* giữ màn hình cho tới khi bấm Tắt / Báo lại / Mở app */ }
}
