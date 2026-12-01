package com.fabri.ministerium;
import android.content.Context;
import java.util.Calendar;

public final class OfflineCoverage {
    public final int days, hoursDays, readingsDays, calendarDays;
    private OfflineCoverage(int days, int hours, int readings, int calendar) {
        this.days = days; hoursDays = hours; readingsDays = readings; calendarDays = calendar;
    }
    public static OfflineCoverage inspect(Context context, Calendar start) {
        int days = new OfflinePreparation(context).days();
        int hours = 0, readings = 0, calendar = 0;
        Calendar cursor = (Calendar) start.clone();
        for (int i = 0; i < days; i++, cursor.add(Calendar.DATE, 1)) {
            if (HoursDailyRepository.day(context, cursor) != null) hours++;
            if (MassReadingsRepository.has(context, cursor)) readings++;
            try {
                if (!LiturgicalCalendarRepository.eventsFor(context, cursor).isEmpty()) calendar++;
            } catch (Exception ignored) {}
        }
        return new OfflineCoverage(days, hours, readings, calendar);
    }
}
