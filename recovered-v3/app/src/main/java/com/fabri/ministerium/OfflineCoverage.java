package com.fabri.ministerium;
import android.content.Context;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

public final class OfflineCoverage {
    public final int days, hoursDays, readingsDays, calendarDays;
    public final int partialHoursDays;
    public final List<String> hoursDetails;
    public final int savedFavorites, bundledFormationTitles;
    public final String activePlan;

    private OfflineCoverage(int days, int hours, int partialHours, List<String> details, int readings, int calendar,
                            int favorites, int formation, String plan) {
        this.days = days; hoursDays = hours; readingsDays = readings; calendarDays = calendar;
        partialHoursDays = partialHours; hoursDetails = Collections.unmodifiableList(details);
        savedFavorites = favorites; bundledFormationTitles = formation; activePlan = plan;
    }
    public static OfflineCoverage inspect(Context context, Calendar start) {
        OfflinePreparation preferences = new OfflinePreparation(context);
        int days = preferences.days();
        int hours = 0, partialHours = 0, readings = 0, calendar = 0;
        List<String> hoursDetails = new ArrayList<>();
        java.text.DateFormat dayLabel = new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.ROOT);
        dayLabel.setTimeZone(start.getTimeZone());
        Calendar cursor = (Calendar) start.clone();
        for (int i = 0; i < days; i++, cursor.add(Calendar.DATE, 1)) {
            if (preferences.includes("hours")) {
                java.util.Set<String> available = HoursDailyRepository.availableDefaultHours(context, cursor);
                List<String> missing = new ArrayList<>();
                for (HoursV5Item item : HoursV5Semantic.items()) {
                    if (!available.contains(item.getKey())) missing.add(item.getTitle());
                }
                String label = dayLabel.format(cursor.getTime()) + " · ";
                if (missing.isEmpty()) {
                    hours++;
                    hoursDetails.add(label + "Completo");
                } else if (available.isEmpty()) {
                    hoursDetails.add(label + "Sin oficio fechado");
                } else {
                    partialHours++;
                    hoursDetails.add(label + "Faltan " + android.text.TextUtils.join(", ", missing));
                }
            }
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
        return new OfflineCoverage(days, hours, partialHours, hoursDetails, readings, calendar, favorites, formation,
                plan == null ? "" : plan.title);
    }
}
