package com.example.workhours;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.HashSet;
import java.util.Set;

public final class HolidayCalendar {
    public static final String REGION_KEY = "holiday_region";
    public static final String HISTORY_KEY = "holiday_region_history";
    public static final String CUSTOM_DATES_KEY = "custom_holiday_dates";
    public static final String PAID_KEY = "public_holiday_paid";
    public static final String DEFAULT_REGION = "gb-ew";

    private HolidayCalendar() { }

    public static String getHolidayName(SharedPreferences prefs, LocalDate date) {
        return getPublicHolidayName(prefs, date);
    }

    public static String getPublicHolidayName(SharedPreferences prefs, LocalDate date) {
        String region = regionForDate(prefs, date);
        switch (region) {
            case "none": return null;
            case "gb-sc": return scotland(date);
            case "gb-ni": return northernIreland(date);
            case "us": return unitedStates(date);
            case "ca": return canada(date);
            case "au": return australia(date);
            case "gb-ew":
            default: return englandWales(date);
        }
    }

    public static boolean isPublicHoliday(SharedPreferences prefs, LocalDate date) {
        return getPublicHolidayName(prefs, date) != null;
    }

    public static String regionForDate(SharedPreferences prefs, LocalDate date) {
        String raw = prefs.getString(HISTORY_KEY, "");
        if (raw != null && !raw.trim().isEmpty()) {
            try {
                JSONArray arr = new JSONArray(raw);
                LocalDate bestDate = null;
                String bestRegion = null;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject item = arr.optJSONObject(i);
                    if (item == null) continue;
                    LocalDate effective;
                    try { effective = LocalDate.parse(item.optString("effectiveDate", "")); }
                    catch (Exception ignored) { continue; }
                    if (effective.isAfter(date)) continue;
                    if (bestDate == null || effective.isAfter(bestDate)) {
                        bestDate = effective;
                        bestRegion = item.optString("region", DEFAULT_REGION);
                    }
                }
                if (bestRegion != null) return bestRegion;
            } catch (Exception ignored) { }
        }
        String region = prefs.getString(REGION_KEY, DEFAULT_REGION);
        return region == null ? DEFAULT_REGION : region;
    }

    public static boolean isHoliday(SharedPreferences prefs, LocalDate date) {
        return isPublicHoliday(prefs, date);
    }

    public static String label(String region) {
        if (region == null) region = DEFAULT_REGION;
        switch (region) {
            case "gb-sc": return WorkLanguage.text(R.string.wh_text_336);
            case "gb-ni": return WorkLanguage.text(R.string.wh_text_337);
            case "us": return WorkLanguage.text(R.string.wh_text_338);
            case "ca": return WorkLanguage.text(R.string.wh_text_339);
            case "au": return WorkLanguage.text(R.string.wh_text_340);
            case "none": return WorkLanguage.text(R.string.wh_text_341);
            case "gb-ew":
            default: return WorkLanguage.text(R.string.wh_text_342);
        }
    }

    public static String[] regions() {
        return new String[]{"gb-ew", "gb-sc", "gb-ni", "us", "ca", "au", "none"};
    }

    public static String[] labels() {
        String[] regions = regions();
        String[] labels = new String[regions.length];
        for (int i = 0; i < regions.length; i++) labels[i] = label(regions[i]);
        return labels;
    }

    private static String englandWales(LocalDate date) {
        int y=date.getYear();
        if(date.equals(observed(LocalDate.of(y,1,1)))) return WorkLanguage.text(R.string.wh_text_343);
        LocalDate easter=easterSunday(y);
        if(date.equals(easter.minusDays(2))) return WorkLanguage.text(R.string.wh_text_344);
        if(date.equals(easter.plusDays(1))) return WorkLanguage.text(R.string.wh_text_345);
        if(date.equals(LocalDate.of(y,5,1).with(TemporalAdjusters.firstInMonth(DayOfWeek.MONDAY)))) return WorkLanguage.text(R.string.wh_text_346);
        if(date.equals(LocalDate.of(y,5,31).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))) return WorkLanguage.text(R.string.wh_text_347);
        if(date.equals(LocalDate.of(y,8,31).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))) return WorkLanguage.text(R.string.wh_text_348);
        return christmasPair(date, y);
    }

    private static String scotland(LocalDate date) {
        int y=date.getYear();
        LocalDate[] newYear = observedPair(LocalDate.of(y,1,1), LocalDate.of(y,1,2));
        if(date.equals(newYear[0])) return WorkLanguage.text(R.string.wh_text_343);
        if(date.equals(newYear[1])) return WorkLanguage.text(R.string.wh_text_349);
        LocalDate easter=easterSunday(y);
        if(date.equals(easter.minusDays(2))) return WorkLanguage.text(R.string.wh_text_344);
        if(date.equals(LocalDate.of(y,5,1).with(TemporalAdjusters.firstInMonth(DayOfWeek.MONDAY)))) return WorkLanguage.text(R.string.wh_text_346);
        if(date.equals(LocalDate.of(y,5,31).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))) return WorkLanguage.text(R.string.wh_text_347);
        if(date.equals(LocalDate.of(y,8,1).with(TemporalAdjusters.firstInMonth(DayOfWeek.MONDAY)))) return WorkLanguage.text(R.string.wh_text_348);
        if(date.equals(observed(LocalDate.of(y,11,30)))) return WorkLanguage.text(R.string.wh_text_350);
        return christmasPair(date,y);
    }

    private static String northernIreland(LocalDate date) {
        String base=englandWales(date);
        if(base!=null) return base;
        int y=date.getYear();
        if(date.equals(observed(LocalDate.of(y,3,17)))) return WorkLanguage.text(R.string.wh_text_351);
        if(date.equals(observed(LocalDate.of(y,7,12)))) return WorkLanguage.text(R.string.wh_text_352);
        return null;
    }

    private static String unitedStates(LocalDate date) {
        int y=date.getYear();
        if(date.equals(usObserved(LocalDate.of(y,1,1)))) return WorkLanguage.text(R.string.wh_text_343);
        // A Saturday Jan 1 is federally observed on the previous Dec 31.
        // Check next year's New Year as well so the cross-year observed day is not missed.
        if(date.equals(usObserved(LocalDate.of(y+1,1,1)))) return WorkLanguage.text(R.string.wh_text_343);
        if(date.equals(nthWeekday(y,1,DayOfWeek.MONDAY,3))) return WorkLanguage.text(R.string.wh_text_353);
        if(date.equals(nthWeekday(y,2,DayOfWeek.MONDAY,3))) return WorkLanguage.text(R.string.wh_text_354);
        if(date.equals(LocalDate.of(y,5,31).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))) return WorkLanguage.text(R.string.wh_text_355);
        if(date.equals(usObserved(LocalDate.of(y,6,19)))) return WorkLanguage.text(R.string.wh_text_356);
        if(date.equals(usObserved(LocalDate.of(y,7,4)))) return WorkLanguage.text(R.string.wh_text_357);
        if(date.equals(nthWeekday(y,9,DayOfWeek.MONDAY,1))) return WorkLanguage.text(R.string.wh_text_358);
        if(date.equals(nthWeekday(y,10,DayOfWeek.MONDAY,2))) return WorkLanguage.text(R.string.wh_text_359);
        if(date.equals(usObserved(LocalDate.of(y,11,11)))) return WorkLanguage.text(R.string.wh_text_360);
        if(date.equals(nthWeekday(y,11,DayOfWeek.THURSDAY,4))) return WorkLanguage.text(R.string.wh_text_361);
        if(date.equals(usObserved(LocalDate.of(y,12,25)))) return WorkLanguage.text(R.string.wh_text_362);
        return null;
    }

    private static String canada(LocalDate date) {
        int y=date.getYear();
        if(date.equals(observed(LocalDate.of(y,1,1)))) return WorkLanguage.text(R.string.wh_text_343);
        LocalDate easter=easterSunday(y);
        if(date.equals(easter.minusDays(2))) return WorkLanguage.text(R.string.wh_text_344);
        LocalDate victoria=LocalDate.of(y,5,24).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        if(date.equals(victoria)) return WorkLanguage.text(R.string.wh_text_363);
        if(date.equals(observed(LocalDate.of(y,7,1)))) return WorkLanguage.text(R.string.wh_text_364);
        if(date.equals(nthWeekday(y,9,DayOfWeek.MONDAY,1))) return WorkLanguage.text(R.string.wh_text_358);
        if(date.equals(observed(LocalDate.of(y,9,30)))) return WorkLanguage.text(R.string.wh_text_365);
        if(date.equals(nthWeekday(y,10,DayOfWeek.MONDAY,2))) return WorkLanguage.text(R.string.wh_text_361);
        if(date.equals(observed(LocalDate.of(y,11,11)))) return WorkLanguage.text(R.string.wh_text_366);
        LocalDate[] xmas=observedPair(LocalDate.of(y,12,25),LocalDate.of(y,12,26));
        if(date.equals(xmas[0])) return WorkLanguage.text(R.string.wh_text_362);
        if(date.equals(xmas[1])) return WorkLanguage.text(R.string.wh_text_367);
        return null;
    }

    private static String australia(LocalDate date) {
        int y=date.getYear();
        if(date.equals(observed(LocalDate.of(y,1,1)))) return WorkLanguage.text(R.string.wh_text_343);
        if(date.equals(observed(LocalDate.of(y,1,26)))) return WorkLanguage.text(R.string.wh_text_368);
        LocalDate easter=easterSunday(y);
        if(date.equals(easter.minusDays(2))) return WorkLanguage.text(R.string.wh_text_344);
        if(date.equals(easter.plusDays(1))) return WorkLanguage.text(R.string.wh_text_345);
        if(date.equals(LocalDate.of(y,4,25))) return WorkLanguage.text(R.string.wh_text_369);
        LocalDate[] xmas=observedPair(LocalDate.of(y,12,25),LocalDate.of(y,12,26));
        if(date.equals(xmas[0])) return WorkLanguage.text(R.string.wh_text_362);
        if(date.equals(xmas[1])) return WorkLanguage.text(R.string.wh_text_367);
        return null;
    }

    private static String christmasPair(LocalDate date,int y){
        LocalDate[] pair=observedPair(LocalDate.of(y,12,25),LocalDate.of(y,12,26));
        if(date.equals(pair[0])) return WorkLanguage.text(R.string.wh_text_362);
        if(date.equals(pair[1])) return WorkLanguage.text(R.string.wh_text_367);
        return null;
    }

    private static LocalDate observed(LocalDate date){
        if(date.getDayOfWeek()==DayOfWeek.SATURDAY) return date.plusDays(2);
        if(date.getDayOfWeek()==DayOfWeek.SUNDAY) return date.plusDays(1);
        return date;
    }

    private static LocalDate usObserved(LocalDate date){
        if(date.getDayOfWeek()==DayOfWeek.SATURDAY) return date.minusDays(1);
        if(date.getDayOfWeek()==DayOfWeek.SUNDAY) return date.plusDays(1);
        return date;
    }

    private static LocalDate[] observedPair(LocalDate first, LocalDate second){
        Set<LocalDate> used=new HashSet<>();
        LocalDate a=nextWeekday(first,used); used.add(a);
        LocalDate b=nextWeekday(second,used);
        return new LocalDate[]{a,b};
    }

    private static LocalDate nextWeekday(LocalDate date,Set<LocalDate> used){
        LocalDate d=date;
        while(d.getDayOfWeek()==DayOfWeek.SATURDAY || d.getDayOfWeek()==DayOfWeek.SUNDAY || used.contains(d)) d=d.plusDays(1);
        return d;
    }

    private static LocalDate nthWeekday(int y,int month,DayOfWeek day,int n){
        LocalDate first=LocalDate.of(y,month,1).with(TemporalAdjusters.firstInMonth(day));
        return first.plusWeeks(n-1L);
    }

    private static LocalDate easterSunday(int year){
        int a=year%19,b=year/100,c=year%100,d=b/4,e=b%4,f=(b+8)/25,g=(b-f+1)/3;
        int h=(19*a+b-d-g+15)%30,i=c/4,k=c%4,l=(32+2*e+2*i-h-k)%7,m=(a+11*h+22*l)/451;
        int month=(h+l-7*m+114)/31, day=((h+l-7*m+114)%31)+1;
        return LocalDate.of(year,month,day);
    }
}
