package com.fabri.ministerium;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.Calendar;

public final class OfflinePreparation {
    private final SharedPreferences prefs;
    public OfflinePreparation(Context context) {
        prefs = context.getSharedPreferences("hybrid_preferences", Context.MODE_PRIVATE);
    }
    public int days() {
        int n = prefs.getInt("offline_days", 30);
        return n == 2 || n == 7 || n == 30 || n == 365 ? n : 30;
    }
    public boolean includes(String category) {
        return prefs.getBoolean("offline_" + category, true);
    }
    public Calendar endExclusive(Calendar start) {
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DATE, days());
        return end;
    }
}
