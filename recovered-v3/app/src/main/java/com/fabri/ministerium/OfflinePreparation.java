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

    public interface Progress {
        void update(int completed, int total);
    }

    /** Prepares the selected date interval using sources that publish those dates. */
    public static void prepare(Context context, Calendar start, Progress progress) {
        OfflinePreparation preferences = new OfflinePreparation(context);
        int total = preferences.days();
        boolean hours = preferences.includes("hours") && RemoteModuleCatalog.configured();
        boolean calendar = preferences.includes("calendar");
        boolean readings = preferences.includes("lectionary");
        java.util.Set<Integer> attemptedYears = new java.util.HashSet<>();
        java.util.Set<String> attemptedMonths = new java.util.HashSet<>();
        VerifiedModuleCatalog catalog = null;
        boolean catalogAttempted = false;
        Calendar date = (Calendar) start.clone();
        for (int i = 0; i < total && !Thread.currentThread().isInterrupted();
                i++, date.add(Calendar.DATE, 1)) {
            if (HybridAccessPolicy.allowsNetwork(context)) {
                int year = date.get(Calendar.YEAR);
                if (hours && HoursDailyRepository.day(context, date) == null) {
                    String id = String.format(java.util.Locale.ROOT, "hours-daily-%04d-%02d",
                            year, date.get(Calendar.MONTH) + 1);
                    if (attemptedMonths.add(id)) {
                        try {
                            if (!catalogAttempted) {
                                catalogAttempted = true;
                                catalog = RemoteModuleCatalog.load(context);
                            }
                            if (catalog != null && !Thread.currentThread().isInterrupted()) {
                                ContentModuleDescriptor descriptor = catalog.require(id);
                                if (HoursDailyRepository.acceptsModule(descriptor)) {
                                    ModuleManager.download(context, catalog, id, RemoteModuleCatalog.archive(descriptor));
                                }
                            }
                        } catch (Exception ignored) {
                            // Coverage still reports the locally available dates.
                        }
                    }
                }
                if (!Thread.currentThread().isInterrupted() && calendar && !LiturgicalCalendarRepository.hasCalendar(context, year)
                        && attemptedYears.add(year)) {
                    try {
                        LiturgicalCalendarRepository.syncYear(context, year);
                    } catch (java.io.IOException ignored) {
                        // Report actual local coverage after the attempt.
                    }
                }
                if (!Thread.currentThread().isInterrupted() && readings
                        && !MassReadingsRepository.has(context, date)
                        && MassReadingsRepository.isCurrentMonth(date)) {
                    try {
                        MassReadingsRepository.syncDay(context, date);
                    } catch (Exception ignored) {
                        // The next run retries missing days.
                    }
                }
            }
            progress.update(i + 1, total);
        }
    }
}
