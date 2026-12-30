package vn.sobancaphe.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Nhận giờ báo thức, nút Tắt / Báo lại, và đặt lại báo thức sau khi bật máy hoặc cập nhật app. */
public class BaoThucReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        int id = i.getIntExtra("id", -1);
        if (BaoThuc.A_RING.equals(a)) BaoThuc.ring(c, id);
        else if (BaoThuc.A_STOP.equals(a)) BaoThuc.stop(c, id);
        else if (BaoThuc.A_SNOOZE.equals(a)) BaoThuc.snooze(c, id);
        else BaoThuc.planAll(c);
    }
}
