package com.fabri.ministerium;

import android.content.Context;
import java.io.IOException;
import java.util.Calendar;

/** Concurrence for the standalone office, not Mass. NUALC 59–61, OGLH 84–89. */
final class HoursEvening {
    final Calendar date;
    final boolean first;
    final int complineDay;

    private HoursEvening(Calendar date, boolean first, int complineDay) {
        this.date = date;
        this.first = first;
        this.complineDay = complineDay;
    }

    static HoursEvening resolve(Context context, Calendar selected) throws IOException {
        Calendar tomorrow = (Calendar) selected.clone();
        tomorrow.add(Calendar.DATE, 1);
        LiturgicalEvent today = LiturgicalResolver.primaryEvent(
                LiturgicalCalendarRepository.eventsFor(context, selected));
        LiturgicalEvent next = LiturgicalResolver.primaryEvent(
                LiturgicalCalendarRepository.eventsFor(context, tomorrow));
        int current = precedence(selected, today);
        int following = precedence(tomorrow, next);
        // Holy Saturday has its own office. Easter Sunday does not have I Vespers.
        if (following < current && !isEaster(tomorrow)) {
            return new HoursEvening(tomorrow, true, Calendar.SATURDAY);
        }
        int weekday = selected.get(Calendar.DAY_OF_WEEK);
        return new HoursEvening(selected, false, current < FERIA ? Calendar.SUNDAY : weekday);
    }

    private static final int FERIA = 99;

    // Rank only candidates entitled to first/second Vespers. Equal rank keeps today.
    private static int precedence(Calendar date, LiturgicalEvent event) {
        int month = date.get(Calendar.MONTH);
        int day = date.get(Calendar.DAY_OF_MONTH);
        boolean sunday = date.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY;
        if (month == Calendar.DECEMBER && day == 25) return 2;
        if (sunday) {
            int ordinal = date.get(Calendar.DAY_OF_YEAR);
            int easter = LiturgicalResolver.easterSunday(date.get(Calendar.YEAR)).get(Calendar.DAY_OF_YEAR);
            if ((ordinal >= easter - 42 && ordinal <= easter + 49)
                    || (month == Calendar.NOVEMBER && day >= 27)
                    || (month == Calendar.DECEMBER && day < 25)) return 2;
        }
        if ((month == Calendar.JANUARY && day == 1) || (event != null && event.isSolemnity())) return 3;
        return sunday ? 6 : FERIA;
    }

    private static boolean isEaster(Calendar date) {
        return date.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                && date.get(Calendar.DAY_OF_YEAR) ==
                LiturgicalResolver.easterSunday(date.get(Calendar.YEAR)).get(Calendar.DAY_OF_YEAR);
    }
}
