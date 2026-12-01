package com.fabri.ministerium;
import android.content.Context;
import java.util.Calendar;

public final class OfflineCoverage {
    public final int days, hoursDays, readingsDays, calendarDays;
    public final int savedFavorites, bundledFormationTitles;
    public final String activePlan;

    private OfflineCoverage(int days, int hours, int readings, int calendar,
                            int favorites, int formation, String plan) {
        this.days = days; hoursDays = hours; readingsDays = readings; calendarDays = calendar;
        savedFavorites = favorites; bundledFormationTitles = formation; activePlan = plan;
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
        int favorites = FavoritesStore.all(context).size() + FavoritesStore.allItems(context).size();
        int formation = 0;
        for (HoursVolume volume : HoursRepository.references()) {
            try (java.io.InputStream input = context.getAssets().open(volume.assetPath)) {
                if (input.read() != -1) formation++;
            } catch (java.io.IOException ignored) {
                // An unavailable asset is not counted in the local inventory.
            }
        }
        BiblePlanRepository.Plan plan = BiblePlanStore.active(context);
        return new OfflineCoverage(days, hours, readings, calendar, favorites, formation,
                plan == null ? "" : plan.title);
    }
}
