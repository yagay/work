package com.example.workhours;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.LocaleList;
import com.yagay.common.sdk.locale.YLocaleManager;
import com.yagay.common.sdk.locale.YLocalePolicy;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** App-private language selection backed by YCommon. Never changes process-wide defaults. */
final class WorkLanguage {
    private static Context application;
    private static YLocaleManager applicationManager;
    private static final java.util.Map<Integer, java.util.regex.Pattern> patterns = new java.util.HashMap<>();
    private static String cachedTag;
    private static Context cachedContext;
    private WorkLanguage() {}

    static synchronized void init(Context context) {
        application = context.getApplicationContext();
        if (application == null) application = context;
        applicationManager = new YLocaleManager(application);
    }

    static YLocaleManager manager(Context context) {
        return new YLocaleManager(context);
    }

    static Locale locale(Context context) {
        String choice = (applicationManager != null ? applicationManager : manager(context)).effectiveChoice();
        Locale system = Resources.getSystem().getConfiguration().getLocales().get(0);
        String tag = YLocalePolicy.SYSTEM.equals(choice) ? YLocalePolicy.supportedTag(system) : choice;
        if ("zh-Hans".equals(tag)) return Locale.forLanguageTag("zh-Hans-CN");
        if ("zh-Hant".equals(tag)) return Locale.forLanguageTag("zh-Hant-TW");
        // This application's English catalogue uses UK terminology.
        return Locale.UK;
    }

    static Locale locale() { return locale(application); }

    static Context wrap(Context base) {
        Locale locale = locale(base);
        Configuration configuration = new Configuration(base.getResources().getConfiguration());
        configuration.setLocales(new LocaleList(locale));
        configuration.setLayoutDirection(locale);
        return base.createConfigurationContext(configuration);
    }

    static synchronized String text(int id) {
        String tag = locale().toLanguageTag();
        if (cachedContext == null || !tag.equals(cachedTag)) {
            cachedContext = wrap(application);
            cachedTag = tag;
            patterns.clear();
        }
        return cachedContext.getString(id);
    }

    static synchronized java.util.regex.Pattern pattern(int id) {
        String regex = text(id);
        java.util.regex.Pattern cached = patterns.get(id);
        if (cached == null) {
            cached = java.util.regex.Pattern.compile(regex);
            patterns.put(id, cached);
        }
        return cached;
    }

    static String month(YearMonth month) {
        return month.format(DateTimeFormatter.ofPattern(text(R.string.month_year_pattern), locale()));
    }
}
