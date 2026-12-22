package com.example.workhours;

/**
 * Single source of truth for the four day counters shown across the app.
 * Change ordering, labels, spacing or separators here to update every caller.
 */
public final class StatusStatsFormatter {
    private static final String SEPARATOR = " ｜ ";

    private StatusStatsFormatter() { }

    public static String format(int workDays, int leaveDays, int holidayDays, int restDays) {
        return WorkLanguage.text(R.string.wh_text_370) + workDays + WorkLanguage.text(R.string.wh_text_037)
                + SEPARATOR + WorkLanguage.text(R.string.wh_text_371) + leaveDays + WorkLanguage.text(R.string.wh_text_037)
                + SEPARATOR + WorkLanguage.text(R.string.wh_text_372) + holidayDays + WorkLanguage.text(R.string.wh_text_037)
                + SEPARATOR + WorkLanguage.text(R.string.wh_text_373) + restDays + WorkLanguage.text(R.string.wh_text_037);
    }
}
