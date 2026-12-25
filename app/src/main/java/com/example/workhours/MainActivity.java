package com.example.workhours;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends LocalizedActivity {

    private static final String PREFS = "work_hours_prefs";
    private static final String OVERRIDE_PREFIX = "hours_";
    private static final String DAY_START_PREFIX = "day_start_";
    private static final String DAY_END_PREFIX = "day_end_";
    private static final String DAY_BREAK_PREFIX = "day_break_";
    private static final String OVERTIME_START_PREFIX = "overtime_start_";
    private static final String OVERTIME_END_PREFIX = "overtime_end_";
    private static final String LEAVE_PREFIX = "leave_";
    private static final String ANNUAL_LEAVE_PREFIX = "annual_leave_";
    private static final String LEAVE_NOTE_PREFIX = "leave_note_";
    private static final String DAY_NOTE_PREFIX = "day_note_";
    private static final String REST_PREFIX = "rest_";
    private static final String WAGE_DEDUCT_PREFIX = "wage_deduct_";
    private static final String START_TIME_KEY = "start_time";
    private static final String END_TIME_KEY = "end_time";
    private static final String BREAK_MINUTES_KEY = "break_minutes";
    private static final String WORK_START_DATE_KEY = "work_start_date";
    private static final String MONTHLY_REST_DAYS_KEY = "monthly_rest_days";
    private static final String REST_RULE_MODE_KEY = "rest_rule_mode";

    private SharedPreferences prefs;
    private YearMonth displayedMonth;
    private LocalDate displayedWeekStart;
    private LocalDate rangeStart, rangeEnd;
    private TextView monthTitle, totalHoursText, totalWageText, statusStatsText;
    private Button previousMonthButton, nextMonthButton, previousWeekButton, nextWeekButton;
    private Button multiEditButton, multiCancelButton;
    private GridLayout calendarGrid;
    private LinearLayout multiSelectionActions;
    private TextView calendarHint, multiSelectionInfo;
    private LinearLayout exceptionsContainer, weekDetailsContainer, rangeDetailsContainer;
    private LinearLayout monthSectionContainer, weekSectionContainer, rangeSectionContainer;
    private LinearLayout workContent, wageContent;
    private Button workWeekTabButton, workDateTabButton, workMonthTabButton;
    private TextView workMonthSummaryText;
    private LinearLayout workMonthDetailsContainer;
    private Button workTabButton, wageTabButton;
    private WagePanel wagePanel;
    private TextView weekTitle, weekSummaryText, rangeSummaryText;
    private Button rangeStartButton, rangeEndButton;
    private boolean showingWageStats = false;
    private boolean multiSelectionMode = false;
    private Set<LocalDate> selectedDates = new HashSet<>();
    private boolean appliedDarkTheme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        appliedDarkTheme = AppThemeManager.apply(this);
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        LocalDate today = LocalDate.now();
        displayedMonth = YearMonth.now();
        displayedWeekStart = mondayOf(today);
        rangeStart = today.withDayOfMonth(1);
        LocalDate ws = getWorkStartDate();
        if (ws != null && rangeStart.isBefore(ws)) rangeStart = ws;
        rangeEnd = today;
        setContentView(buildUi());
        AppThemeManager.applySystemBars(this);
        refreshAll();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (appliedDarkTheme != AppThemeManager.isDark(this)) { recreate(); return; }
        if (monthTitle == null) return;
        LocalDate ws = getWorkStartDate();
        if (ws != null) {
            if (rangeStart.isBefore(ws)) rangeStart = ws;
            if (displayedMonth.isBefore(YearMonth.from(ws))) displayedMonth = YearMonth.from(ws);
            if (displayedWeekStart.isBefore(mondayOf(ws))) displayedWeekStart = mondayOf(ws);
        }
        refreshAll();
        if (wagePanel != null) wagePanel.refresh();
    }

    private ScrollView buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = vertical();
        root.setPadding(dp(18), dp(22), dp(18), dp(28));
        scroll.addView(root);
        UiStyle.page(scroll);

        LinearLayout top = horizontal();
        top.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(top);
        top.addView(text(WorkLanguage.text(R.string.app_name), 26, true), new LinearLayout.LayoutParams(0, -2, 1f));
        Button settings = button(WorkLanguage.text(R.string.wh_text_082));
        UiStyle.button(this, settings, true);
        settings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        top.addView(settings, new LinearLayout.LayoutParams(-2, dp(48)));

        buildSharedMonthSummary(root);

        LinearLayout quickSwitch = horizontal();
        LinearLayout.LayoutParams quickSwitchParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        quickSwitchParams.topMargin = dp(14);
        root.addView(quickSwitch, quickSwitchParams);
        workTabButton = button(WorkLanguage.text(R.string.wh_text_083));
        wageTabButton = button(WorkLanguage.text(R.string.wage_title));
        quickSwitch.addView(workTabButton, new LinearLayout.LayoutParams(0, dp(48), 1f));
        LinearLayout.LayoutParams wageTabParams = new LinearLayout.LayoutParams(0, dp(48), 1f);
        wageTabParams.leftMargin = dp(8);
        quickSwitch.addView(wageTabButton, wageTabParams);

        buildSharedCalendar(root);

        workContent = vertical();
        wageContent = vertical();
        root.addView(workContent);
        root.addView(wageContent);
        wagePanel = new WagePanel(this);
        wageContent.addView(wagePanel, new LinearLayout.LayoutParams(-1, -2));
        wageContent.setVisibility(View.GONE);
        workTabButton.setOnClickListener(v -> showStatsTab(false));
        wageTabButton.setOnClickListener(v -> showStatsTab(true));
        showStatsTab(false);

        LinearLayout workViewTabs = horizontal();
        LinearLayout.LayoutParams workViewTabsParams = new LinearLayout.LayoutParams(-1, dp(46));
        workViewTabsParams.topMargin = dp(18);
        workContent.addView(workViewTabs, workViewTabsParams);
        workWeekTabButton = button(WorkLanguage.text(R.string.wh_text_002));
        workDateTabButton = button(WorkLanguage.text(R.string.wh_text_003));
        workMonthTabButton = button(WorkLanguage.text(R.string.wh_text_004));
        workViewTabs.addView(workWeekTabButton, new LinearLayout.LayoutParams(0, dp(46), 1f));
        LinearLayout.LayoutParams workDateTabParams = new LinearLayout.LayoutParams(0, dp(46), 1f);
        workDateTabParams.leftMargin = dp(6);
        workViewTabs.addView(workDateTabButton, workDateTabParams);
        LinearLayout.LayoutParams workMonthTabParams = new LinearLayout.LayoutParams(0, dp(46), 1f);
        workMonthTabParams.leftMargin = dp(6);
        workViewTabs.addView(workMonthTabButton, workMonthTabParams);

        weekSectionContainer = vertical();
        rangeSectionContainer = vertical();
        monthSectionContainer = vertical();
        workContent.addView(weekSectionContainer);
        workContent.addView(rangeSectionContainer);
        workContent.addView(monthSectionContainer);
        buildWeekSection(weekSectionContainer);
        buildRangeSection(rangeSectionContainer);
        buildWorkMonthDetailSection(monthSectionContainer);

        workWeekTabButton.setOnClickListener(v -> showWorkViewTab(0));
        workDateTabButton.setOnClickListener(v -> showWorkViewTab(1));
        workMonthTabButton.setOnClickListener(v -> showWorkViewTab(2));
        showWorkViewTab(0);
        return scroll;
    }

    private void showWorkViewTab(int tab) {
        if (weekSectionContainer == null || rangeSectionContainer == null || monthSectionContainer == null) return;
        weekSectionContainer.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        rangeSectionContainer.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        monthSectionContainer.setVisibility(tab == 2 ? View.VISIBLE : View.GONE);
        UiStyle.button(this, workWeekTabButton, tab == 0);
        UiStyle.button(this, workDateTabButton, tab == 1);
        UiStyle.button(this, workMonthTabButton, tab == 2);
        workWeekTabButton.setEnabled(tab != 0);
        workDateTabButton.setEnabled(tab != 1);
        workMonthTabButton.setEnabled(tab != 2);
        if (tab == 0) refreshWeek();
        else if (tab == 1) calculateRange();
        else refreshWorkMonthDetails();
    }

    private void showStatsTab(boolean wage) {
        if (workContent == null || wageContent == null) return;
        showingWageStats = wage;
        workContent.setVisibility(wage ? View.GONE : View.VISIBLE);
        wageContent.setVisibility(wage ? View.VISIBLE : View.GONE);
        UiStyle.button(this, workTabButton, !wage);
        UiStyle.button(this, wageTabButton, wage);
        workTabButton.setEnabled(wage);
        wageTabButton.setEnabled(!wage);
        if (wage && wagePanel != null) { wagePanel.setDisplayedMonth(displayedMonth); wagePanel.refresh(); }
        rebuildSharedCalendar(LocalDate.now());
    }

    private void buildSharedMonthSummary(LinearLayout root) {
        LinearLayout nav = horizontal();
        nav.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, dp(76));
        np.topMargin = dp(14);
        root.addView(nav, np);
        previousMonthButton = button("‹");
        previousMonthButton.setTextSize(24);
        previousMonthButton.setOnClickListener(v -> {
            YearMonth target = displayedMonth.minusMonths(1);
            LocalDate ws = getWorkStartDate();
            if (ws == null || !target.isBefore(YearMonth.from(ws))) {
                displayedMonth = target;
                refreshMonth();
            }
        });
        nav.addView(previousMonthButton,new LinearLayout.LayoutParams(dp(58),dp(48)));
        monthTitle=text("",18,true); monthTitle.setGravity(Gravity.CENTER); monthTitle.setPadding(dp(8),dp(6),dp(8),dp(6)); monthTitle.setMinHeight(dp(68)); monthTitle.setOnClickListener(v->chooseWorkMonth());
        nav.addView(monthTitle,new LinearLayout.LayoutParams(0,-2,1f));
        nextMonthButton=button("›"); nextMonthButton.setTextSize(24); nextMonthButton.setOnClickListener(v->{
            displayedMonth = displayedMonth.plusMonths(1);
            refreshMonth();
        });
        nav.addView(nextMonthButton,new LinearLayout.LayoutParams(dp(58),dp(48)));

        LinearLayout cards=horizontal();
        root.addView(cards,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout hoursCard=card();
        hoursCard.addView(text(WorkLanguage.text(R.string.wh_text_085),13,false));
        totalHoursText=text("",25,true); totalHoursText.setPadding(0,dp(4),0,dp(4)); hoursCard.addView(totalHoursText);
        statusStatsText=statLineText(); statusStatsText.setTextSize(11); statusStatsText.setSingleLine(false); hoursCard.addView(statusStatsText);
        cards.addView(hoursCard,new LinearLayout.LayoutParams(0,-2,1f));
        LinearLayout wageCard=card();
        wageCard.addView(text(WorkLanguage.text(R.string.wh_text_086),13,false));
        totalWageText=text("£0.00",25,true); totalWageText.setPadding(0,dp(4),0,dp(4)); wageCard.addView(totalWageText);
        TextView wageHint=text(WorkLanguage.text(R.string.wh_text_087),11,false); wageCard.addView(wageHint);
        LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(0,-2,1f); wp.leftMargin=dp(8); cards.addView(wageCard,wp);
    }

    private void buildSharedCalendar(LinearLayout root) {
        TextView title = text(WorkLanguage.text(R.string.wh_text_088), 19, true);
        title.setPadding(0, dp(18), 0, dp(8));
        root.addView(title);

        multiSelectionActions = horizontal();
        multiSelectionActions.setGravity(Gravity.CENTER_VERTICAL);
        multiSelectionActions.setVisibility(View.GONE);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(-1, dp(48));
        actionParams.bottomMargin = dp(5);
        root.addView(multiSelectionActions, actionParams);

        multiSelectionInfo = text("", 13, true);
        multiSelectionActions.addView(multiSelectionInfo, new LinearLayout.LayoutParams(0, dp(48), 1f));

        multiCancelButton = button(WorkLanguage.text(R.string.wh_text_024));
        multiCancelButton.setOnClickListener(v -> cancelMultiSelection());
        multiSelectionActions.addView(multiCancelButton, new LinearLayout.LayoutParams(dp(78), dp(42)));

        multiEditButton = button(WorkLanguage.text(R.string.wh_text_089));
        UiStyle.button(this, multiEditButton, true);
        multiEditButton.setOnClickListener(v -> showBatchEditDialog());
        LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(dp(78), dp(42));
        editParams.leftMargin = dp(6);
        multiSelectionActions.addView(multiEditButton, editParams);

        calendarGrid = new GridLayout(this);
        calendarGrid.setColumnCount(7);
        calendarGrid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
        root.addView(calendarGrid);

        calendarHint = text(WorkLanguage.text(R.string.wh_text_090), 13, false);
        calendarHint.setPadding(0, dp(8), 0, dp(4));
        root.addView(calendarHint);
        updateMultiSelectionUi();
    }

    private void rebuildSharedCalendar(LocalDate today) {
        if (calendarGrid == null) return;
        calendarGrid.removeAllViews();
        String[] hs = {WorkLanguage.text(R.string.wh_text_091),WorkLanguage.text(R.string.wh_text_092),WorkLanguage.text(R.string.wh_text_093),WorkLanguage.text(R.string.wh_text_094),WorkLanguage.text(R.string.wh_text_095),WorkLanguage.text(R.string.wh_text_096),WorkLanguage.text(R.string.wh_text_097)};
        for (int i = 0; i < 7; i++) {
            TextView h = text(hs[i], 13, true);
            h.setGravity(Gravity.CENTER);
            if (i >= 5) h.setTextColor(UiStyle.WEEKEND_TEXT);
            calendarGrid.addView(h, gridParams());
        }

        LocalDate ws = getWorkStartDate();
        int leading = displayedMonth.atDay(1).getDayOfWeek().getValue() - 1;
        int days = displayedMonth.lengthOfMonth();
        int cells = ((leading + days + 6) / 7) * 7;
        float daily = getConfiguredDailyHours();

        for (int i = 0; i < cells; i++) {
            int day = i - leading + 1;
            if (day < 1 || day > days) {
                calendarGrid.addView(text("", 13, false), gridParams());
                continue;
            }

            LocalDate d = displayedMonth.atDay(day);
            boolean future = d.isAfter(today);
            boolean before = ws != null && d.isBefore(ws);
            boolean weekend = d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY;
            boolean holiday = !before && HolidayCalendar.isPublicHoliday(prefs, d);
            boolean selected = multiSelectionMode && selectedDates.contains(d);
            boolean leave = !holiday && !before && isLeave(d);
            float annualFraction = before ? 0f : getAnnualLeaveFraction(d);
            boolean annualLeave = annualFraction > 0f;
            boolean manualRest = !holiday && !leave && !before && isManualRest(d);
            boolean configured = !before && isConfiguredWorkDay(d) && !holiday;
            boolean override = !holiday && !leave && !manualRest && !before && hasOverride(d);
            boolean autoRest = !holiday && !leave && !manualRest && !override && !before && !configured;

            float normal = (future || before) ? 0 : getBaseHoursForDate(d, daily, configured);
            float overtime = (future || before) ? 0 : getOvertimeHours(d);
            float total = normal + overtime;
            float wage = (future || before || wagePanel == null) ? 0 : wagePanel.getWageForDateValue(d);

            LinearLayout cell = vertical();
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(dp(2), dp(6), dp(2), dp(5));

            if (selected) {
                cell.setBackground(UiStyle.roundRect(this, UiStyle.CAL_OVERRIDE_BG, 12, UiStyle.CAL_OVERRIDE_BORDER, 2));
            } else if (d.equals(today)) {
                cell.setBackground(UiStyle.roundRect(this, UiStyle.CAL_TODAY_BG, 12, UiStyle.CAL_TODAY_BORDER, 1));
            } else if (annualLeave || leave) {
                cell.setBackground(UiStyle.roundRect(this, UiStyle.CAL_LEAVE_BG, 12, UiStyle.CAL_LEAVE_BORDER, 1));
            } else if (overtime > 0) {
                cell.setBackground(UiStyle.roundRect(this, UiStyle.CAL_OVERTIME_BG, 12, UiStyle.CAL_OVERTIME_BORDER, 1));
            } else if (override) {
                cell.setBackground(UiStyle.roundRect(this, UiStyle.CAL_OVERRIDE_BG, 12, UiStyle.CAL_OVERRIDE_BORDER, 1));
            } else if (holiday) {
                cell.setBackground(UiStyle.roundRect(this, UiStyle.CAL_HOLIDAY_BG, 12, UiStyle.CAL_HOLIDAY_BORDER, 1));
            } else if (autoRest || manualRest || weekend) {
                cell.setBackground(UiStyle.roundRect(this, UiStyle.CAL_REST_BG, 12, UiStyle.CAL_REST_BORDER, 1));
            }

            TextView dt = text(day + (getDayNote(d).isEmpty() ? "" : " ·"), 14, d.equals(today));
            if (!getDayNote(d).isEmpty()) cell.setContentDescription(d + WorkLanguage.text(R.string.wh_text_098) + getDayNote(d));
            dt.setGravity(Gravity.CENTER);
            if (before) dt.setTextColor(UiStyle.CAL_DISABLED_TEXT);
            cell.addView(dt);

            String value = "";
            if (future) {
                if (holiday) value = getBankHolidayName(d);
                else if (annualLeave) value = annualFraction == 0.5f ? "½ Annual leave" : "Annual leave";
                else if (leave) value = WorkLanguage.text(R.string.wh_text_053);
                else if (manualRest) value = WorkLanguage.text(R.string.wh_text_054);
                else if (override) value = WorkLanguage.text(R.string.wh_text_099);
            } else if (!before) {
                if (showingWageStats) {
                    value = moneyShort(wage);
                    if (holiday) value = (wage > 0 ? moneyShort(wage) : "£0") + "\n" + getBankHolidayName(d);
                    else if (annualLeave) value = (wage > 0 ? moneyShort(wage) + "\n" : "") + (annualFraction == 0.5f ? "½ Annual leave" : "Annual leave");
                    else if (leave || manualRest || autoRest) value = wage > 0 ? moneyShort(wage) : "£0";
                } else {
                    if (holiday) value = getBankHolidayName(d);
                    else if (annualLeave) value = annualFraction == 0.5f ? "½ Annual leave" : "Annual leave";
                    else if (leave) value = WorkLanguage.text(R.string.wh_text_053);
                    else if (manualRest || autoRest) value = overtime > 0 ? shortHours(overtime) : WorkLanguage.text(R.string.wh_text_054);
                    else if (total > 0) value = shortHours(total);
                }
            }
            if (selected) value = value.isEmpty() ? WorkLanguage.text(R.string.wh_text_100) : "✓ " + value;

            TextView st = text(value, 10, selected || annualLeave || leave || holiday || manualRest || override || autoRest || overtime > 0);
            st.setGravity(Gravity.CENTER);
            st.setSingleLine(false);
            cell.addView(st);

            if (!before) {
                if (multiSelectionMode) {
                    cell.setOnClickListener(v -> {
                        if (holiday) {
                            Toast.makeText(this, WorkLanguage.text(R.string.wh_text_101), Toast.LENGTH_SHORT).show();
                            return;
                        }
                        toggleMultiSelection(d);
                    });
                } else {
                    cell.setOnClickListener(v -> {
                        if (holiday) {
                            showHolidayNoteDialog(d);
                        } else {
                            showEditDayDialog(d);
                        }
                    });
                    if (!holiday) {
                        cell.setOnLongClickListener(v -> {
                            enterMultiSelection(d);
                            return true;
                        });
                    }
                }
            }

            calendarGrid.addView(cell, gridParams());
        }
    }

    private void enterMultiSelection(LocalDate initialDate) {
        LocalDate ws = getWorkStartDate();
        if (initialDate == null || (ws != null && initialDate.isBefore(ws))
                || HolidayCalendar.isPublicHoliday(prefs, initialDate)) return;
        multiSelectionMode = true;
        selectedDates.clear();
        selectedDates.add(initialDate);
        updateMultiSelectionUi();
        rebuildSharedCalendar(LocalDate.now());
    }

    private void toggleMultiSelection(LocalDate date) {
        if (!multiSelectionMode || date == null) return;
        if (!selectedDates.remove(date)) selectedDates.add(date);
        if (selectedDates.isEmpty()) {
            cancelMultiSelection();
            return;
        }
        updateMultiSelectionUi();
        rebuildSharedCalendar(LocalDate.now());
    }

    private void cancelMultiSelection() {
        if (!multiSelectionMode) return;
        multiSelectionMode = false;
        selectedDates.clear();
        updateMultiSelectionUi();
        refreshMonth();
    }

    private void updateMultiSelectionUi() {
        if (multiSelectionActions == null || calendarHint == null) return;
        multiSelectionActions.setVisibility(multiSelectionMode ? View.VISIBLE : View.GONE);
        if (multiSelectionMode) {
            if (multiSelectionInfo != null) multiSelectionInfo.setText(WorkLanguage.text(R.string.wh_text_102) + selectedDates.size() + WorkLanguage.text(R.string.wh_text_103));
            calendarHint.setText(WorkLanguage.text(R.string.wh_text_104));
        } else {
            calendarHint.setText(WorkLanguage.text(R.string.wh_text_090));
        }
    }

    private void showBatchEditDialog() {
        if (!multiSelectionMode || selectedDates.isEmpty()) return;

        LinearLayout box = vertical();
        box.setPadding(dp(20), dp(8), dp(20), dp(6));
        box.addView(text(WorkLanguage.text(R.string.wh_text_105) + selectedDates.size() + WorkLanguage.text(R.string.wh_text_103), 14, true));

        RadioGroup group = new RadioGroup(this);
        RadioButton leave = new RadioButton(this);
        RadioButton rest = new RadioButton(this);
        RadioButton normal = new RadioButton(this);
        RadioButton automatic = new RadioButton(this);
        leave.setId(View.generateViewId());
        rest.setId(View.generateViewId());
        normal.setId(View.generateViewId());
        automatic.setId(View.generateViewId());
        leave.setText(WorkLanguage.text(R.string.wh_text_106));
        rest.setText(WorkLanguage.text(R.string.wh_text_107));
        normal.setText(WorkLanguage.text(R.string.wh_text_056));
        automatic.setText(WorkLanguage.text(R.string.wh_text_108));
        group.addView(leave);
        group.addView(rest);
        group.addView(normal);
        group.addView(automatic);
        leave.setChecked(true);
        box.addView(group);

        TextView reasonLabel = text(WorkLanguage.text(R.string.wh_text_109), 14, false);
        reasonLabel.setPadding(0, dp(8), 0, 0);
        box.addView(reasonLabel);
        EditText reason = new EditText(this);
        reason.setMinLines(2);
        reason.setMaxLines(4);
        box.addView(reason);

        Runnable updateControls = () -> reason.setEnabled(leave.isChecked());
        group.setOnCheckedChangeListener((g, id) -> updateControls.run());
        updateControls.run();

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(WorkLanguage.text(R.string.wh_text_110))
                .setView(box)
                .setNegativeButton(WorkLanguage.text(R.string.wh_text_024), null)
                .setPositiveButton(WorkLanguage.text(R.string.wh_text_111), null)
                .create();

        dialog.setOnShowListener(x -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String note = reason.getText().toString().trim();
            String defaultStart = prefs.getString(START_TIME_KEY, "09:00");
            String defaultEnd = prefs.getString(END_TIME_KEY, "17:30");
            int defaultBreak = prefs.getInt(BREAK_MINUTES_KEY, 30);
            float daily = getConfiguredDailyHours();

            SharedPreferences.Editor editor = prefs.edit();
            int changed = 0;
            for (LocalDate date : new HashSet<>(selectedDates)) {
                if (HolidayCalendar.isPublicHoliday(prefs, date)) continue;

                if (leave.isChecked()) {
                    editor.putBoolean(leaveKey(date), true)
                            .remove(restKey(date))
                            .remove(overrideKey(date))
                            .remove(dayStartKey(date))
                            .remove(dayEndKey(date))
                            .remove(dayBreakKey(date))
                            .remove(overtimeStartKey(date))
                            .remove(overtimeEndKey(date));
                    if (note.isEmpty()) editor.remove(leaveNoteKey(date));
                    else editor.putString(leaveNoteKey(date), note);
                } else if (rest.isChecked()) {
                    editor.putBoolean(restKey(date), true)
                            .remove(leaveKey(date))
                            .remove(leaveNoteKey(date))
                            .remove(overrideKey(date))
                            .remove(dayStartKey(date))
                            .remove(dayEndKey(date))
                            .remove(dayBreakKey(date))
                            .remove(overtimeStartKey(date))
                            .remove(overtimeEndKey(date));
                } else if (normal.isChecked()) {
                    editor.remove(leaveKey(date))
                            .remove(leaveNoteKey(date))
                            .remove(restKey(date))
                            .remove(overtimeStartKey(date))
                            .remove(overtimeEndKey(date));
                    if (isConfiguredWorkDay(date)) {
                        editor.remove(overrideKey(date))
                                .remove(dayStartKey(date))
                                .remove(dayEndKey(date))
                                .remove(dayBreakKey(date));
                    } else {
                        editor.putFloat(overrideKey(date), daily)
                                .putString(dayStartKey(date), defaultStart)
                                .putString(dayEndKey(date), defaultEnd)
                                .putInt(dayBreakKey(date), defaultBreak);
                    }
                } else {
                    editor.remove(overrideKey(date))
                            .remove(dayStartKey(date))
                            .remove(dayEndKey(date))
                            .remove(dayBreakKey(date))
                            .remove(overtimeStartKey(date))
                            .remove(overtimeEndKey(date))
                            .remove(leaveKey(date))
                            .remove(leaveNoteKey(date))
                            .remove(restKey(date))
                            .remove(wageDeductKey(date));
                }
                changed++;
            }
            editor.apply();
            WorkAlarmManager.forceSync(this);
            multiSelectionMode = false;
            selectedDates.clear();
            dialog.dismiss();
            updateMultiSelectionUi();
            refreshAll();
            if (wagePanel != null) wagePanel.refresh();
            Toast.makeText(this, WorkLanguage.text(R.string.wh_text_112) + changed + WorkLanguage.text(R.string.wh_text_103), Toast.LENGTH_SHORT).show();
        }));
        dialog.show();
    }

    private String moneyShort(float value) {
        if (Math.abs(value) < 0.005f) return "£0";
        if (Math.abs(value - Math.round(value)) < 0.005f) return "£" + Math.round(value);
        return String.format(Locale.UK, "£%.2f", value);
    }

    private void buildWorkMonthDetailSection(LinearLayout root) {
        TextView t=text(WorkLanguage.text(R.string.wh_text_113),19,true); t.setPadding(0,dp(24),0,dp(8)); root.addView(t);
        TextView hint=text(WorkLanguage.text(R.string.wh_text_010),13,false); hint.setPadding(0,0,0,dp(8)); root.addView(hint);
        LinearLayout c=card(); root.addView(c);
        workMonthSummaryText=text("",16,true); c.addView(workMonthSummaryText);
        workMonthDetailsContainer=vertical(); c.addView(workMonthDetailsContainer);
    }

    private void refreshWorkMonthDetails() {
        if(workMonthSummaryText==null||workMonthDetailsContainer==null)return;
        LocalDate today=LocalDate.now(),ws=getWorkStartDate();
        LocalDate start=displayedMonth.atDay(1); if(ws!=null&&start.isBefore(ws))start=ws;
        LocalDate end=displayedMonth.equals(YearMonth.now())?today:displayedMonth.atEndOfMonth();
        workMonthDetailsContainer.removeAllViews();
        if(start.isAfter(end)){workMonthSummaryText.setText(WorkLanguage.text(R.string.wh_text_047));return;}
        Stats st=collectStats(start,end);
        workMonthSummaryText.setText(WorkLanguage.month(displayedMonth)+"\n"+WorkLanguage.text(R.string.wh_text_122)+formatDurationHours(st.totalHours)+WorkLanguage.text(R.string.wh_text_116)+formatDurationHours(st.overtimeHours)+"）\n"+StatusStatsFormatter.format(st.workDays,st.leaveDays,st.holidayDays,st.restDays));
        addPeriodDetails(workMonthDetailsContainer,start,end,true,true);
    }

    private void buildWeekSection(LinearLayout root) {
        TextView t = text(WorkLanguage.text(R.string.wh_text_117), 19, true); t.setPadding(0, dp(24), 0, dp(8)); root.addView(t);
        LinearLayout nav = horizontal(); nav.setGravity(Gravity.CENTER_VERTICAL); root.addView(nav);
        previousWeekButton = button("‹"); previousWeekButton.setTextSize(24);
        previousWeekButton.setOnClickListener(v -> { LocalDate target = displayedWeekStart.minusWeeks(1); LocalDate ws = getWorkStartDate(); if (ws == null || !target.isBefore(mondayOf(ws))) { displayedWeekStart = target; refreshWeek(); }});
        nav.addView(previousWeekButton, new LinearLayout.LayoutParams(dp(58), dp(48)));
        weekTitle = text("", 17, true); weekTitle.setGravity(Gravity.CENTER);
        weekTitle.setPadding(dp(8), dp(12), dp(8), dp(12));
        weekTitle.setOnClickListener(v -> chooseWorkWeek());
        nav.addView(weekTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        nextWeekButton = button("›"); nextWeekButton.setTextSize(24);
        nextWeekButton.setOnClickListener(v -> { LocalDate cur = mondayOf(LocalDate.now()); if (displayedWeekStart.isBefore(cur)) { displayedWeekStart = displayedWeekStart.plusWeeks(1); refreshWeek(); }});
        nav.addView(nextWeekButton, new LinearLayout.LayoutParams(dp(58), dp(48)));
        LinearLayout c = card(); root.addView(c); weekSummaryText = text("", 16, true); c.addView(weekSummaryText); weekDetailsContainer = vertical(); c.addView(weekDetailsContainer);
    }

    private void buildRangeSection(LinearLayout root) {
        TextView t = text(WorkLanguage.text(R.string.wh_text_118), 19, true); t.setPadding(0, dp(24), 0, dp(8)); root.addView(t);
        LinearLayout row = horizontal(); row.setGravity(Gravity.CENTER_VERTICAL); root.addView(row);
        rangeStartButton = button(""); rangeStartButton.setOnClickListener(v -> showDatePicker(true)); row.addView(rangeStartButton, new LinearLayout.LayoutParams(0, dp(50), 1f));
        TextView to = text(WorkLanguage.text(R.string.wh_text_007), 14, false); to.setGravity(Gravity.CENTER); row.addView(to, new LinearLayout.LayoutParams(dp(38), dp(50)));
        rangeEndButton = button(""); rangeEndButton.setOnClickListener(v -> showDatePicker(false)); row.addView(rangeEndButton, new LinearLayout.LayoutParams(0, dp(50), 1f));
        LinearLayout c = card(); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(10); root.addView(c, p); rangeSummaryText = text("", 16, true); c.addView(rangeSummaryText); rangeDetailsContainer = vertical(); c.addView(rangeDetailsContainer);
    }

    private void refreshAll() { updateRangeButtons(); refreshMonth(); refreshWeek(); calculateRange(); }

    private void refreshMonth() {
        LocalDate today = LocalDate.now();
        YearMonth now = YearMonth.from(today);
        LocalDate ws = getWorkStartDate();
        YearMonth first = ws == null ? null : YearMonth.from(ws);

        if (first != null && displayedMonth.isBefore(first)) displayedMonth = first;
        monthTitle.setText(WorkLanguage.month(displayedMonth)+"\n"
                + (multiSelectionMode ? WorkLanguage.text(R.string.wh_text_120) : WorkLanguage.text(R.string.wh_text_121)));
        previousMonthButton.setEnabled(first == null || displayedMonth.isAfter(first));
        nextMonthButton.setEnabled(true);

        LocalDate start = displayedMonth.atDay(1);
        if (ws != null && start.isBefore(ws)) start = ws;
        LocalDate end = displayedMonth.equals(now) ? today : displayedMonth.atEndOfMonth();

        Stats st = collectStats(start, end);
        totalHoursText.setText(formatDurationHours(st.totalHours));
        statusStatsText.setText(StatusStatsFormatter.format(st.workDays, st.leaveDays, st.holidayDays, st.restDays));
        if (wagePanel != null) {
            wagePanel.setDisplayedMonth(displayedMonth);
            totalWageText.setText(String.format(Locale.UK, "£%.2f", wagePanel.getDisplayedMonthWage()));
        }
        rebuildSharedCalendar(today);
        if (!multiSelectionMode) refreshWorkMonthDetails();
        updateMultiSelectionUi();
    }

    private void refreshWeek() {
        LocalDate today = LocalDate.now(), cur = mondayOf(today), ws = getWorkStartDate(), first = ws == null ? null : mondayOf(ws);
        if (displayedWeekStart.isAfter(cur)) displayedWeekStart = cur; if (first != null && displayedWeekStart.isBefore(first)) displayedWeekStart = first;
        LocalDate weekEnd = displayedWeekStart.plusDays(6), start = displayedWeekStart; if (ws != null && start.isBefore(ws)) start = ws; LocalDate end = weekEnd.isAfter(today) ? today : weekEnd;
        DateTimeFormatter f = DateTimeFormatter.ofPattern(WorkLanguage.text(R.string.wh_text_041), WorkLanguage.locale()); weekTitle.setText(displayedWeekStart.format(f) + " - " + weekEnd.format(f) + WorkLanguage.text(R.string.wh_text_042));
        previousWeekButton.setEnabled(first == null || displayedWeekStart.isAfter(first)); nextWeekButton.setEnabled(displayedWeekStart.isBefore(cur)); weekDetailsContainer.removeAllViews();
        if (start.isAfter(end)) { weekSummaryText.setText(WorkLanguage.text(R.string.wh_text_043)); return; }
        Stats s = collectStats(start, end);
        weekSummaryText.setText(WorkLanguage.text(R.string.wh_text_122) + formatDurationHours(s.totalHours)
                + WorkLanguage.text(R.string.wh_text_123) + formatDurationHours(s.overtimeHours) + "）\n"
                + StatusStatsFormatter.format(s.workDays, s.leaveDays, s.holidayDays, s.restDays));
        addPeriodDetails(weekDetailsContainer, start, end, true, true);
    }

    private void rebuildCalendar(LocalDate today) {
        calendarGrid.removeAllViews(); String[] hs = {WorkLanguage.text(R.string.wh_text_091),WorkLanguage.text(R.string.wh_text_092),WorkLanguage.text(R.string.wh_text_093),WorkLanguage.text(R.string.wh_text_094),WorkLanguage.text(R.string.wh_text_095),WorkLanguage.text(R.string.wh_text_096),WorkLanguage.text(R.string.wh_text_097)};
        for (int i=0;i<7;i++){TextView h=text(hs[i],13,true);h.setGravity(Gravity.CENTER);if(i>=5)h.setTextColor(UiStyle.WEEKEND_TEXT);calendarGrid.addView(h,gridParams());}
        LocalDate ws=getWorkStartDate(); int leading=displayedMonth.atDay(1).getDayOfWeek().getValue()-1, days=displayedMonth.lengthOfMonth(), cells=((leading+days+6)/7)*7; float daily=getConfiguredDailyHours();
        for(int i=0;i<cells;i++){
            int day=i-leading+1; if(day<1||day>days){calendarGrid.addView(text("",13,false),gridParams());continue;}
            LocalDate d=displayedMonth.atDay(day); boolean future=d.isAfter(today), before=ws!=null&&d.isBefore(ws), weekend=d.getDayOfWeek()==DayOfWeek.SATURDAY||d.getDayOfWeek()==DayOfWeek.SUNDAY;
            boolean holiday=!before&&isBankHoliday(d), annualLeave=!before&&getAnnualLeaveFraction(d)>0f, leave=!holiday&&!before&&isLeave(d), manualRest=!holiday&&!leave&&!before&&isManualRest(d), configured=!before&&isConfiguredWorkDay(d)&&!holiday, override=!holiday&&!leave&&!manualRest&&!before&&hasOverride(d), autoRest=!holiday&&!leave&&!manualRest&&!override&&!before&&!configured;
            float normal=(future||before)?0:getBaseHoursForDate(d,daily,configured), overtime=(future||before)?0:getOvertimeHours(d), total=normal+overtime;
            LinearLayout cell=vertical();cell.setGravity(Gravity.CENTER);cell.setPadding(dp(2),dp(6),dp(2),dp(5));
            if(d.equals(today))cell.setBackground(UiStyle.roundRect(this,UiStyle.CAL_TODAY_BG,12,UiStyle.CAL_TODAY_BORDER,1));else if(annualLeave||leave)cell.setBackground(UiStyle.roundRect(this,UiStyle.CAL_LEAVE_BG,12,UiStyle.CAL_LEAVE_BORDER,1));else if(overtime>0)cell.setBackground(UiStyle.roundRect(this,UiStyle.CAL_OVERTIME_BG,12,UiStyle.CAL_OVERTIME_BORDER,1));else if(override)cell.setBackground(UiStyle.roundRect(this,UiStyle.CAL_OVERRIDE_BG,12,UiStyle.CAL_OVERRIDE_BORDER,1));else if(holiday)cell.setBackground(UiStyle.roundRect(this,UiStyle.CAL_HOLIDAY_BG,12,UiStyle.CAL_HOLIDAY_BORDER,1));else if(autoRest||manualRest||weekend)cell.setBackground(UiStyle.roundRect(this,UiStyle.CAL_REST_BG,12,UiStyle.CAL_REST_BORDER,1));
            TextView dt=text(day+(getDayNote(d).isEmpty()?"":" ·"),14,d.equals(today));if(!getDayNote(d).isEmpty())cell.setContentDescription(d+WorkLanguage.text(R.string.wh_text_098)+getDayNote(d));dt.setGravity(Gravity.CENTER);if(before)dt.setTextColor(UiStyle.CAL_DISABLED_TEXT);cell.addView(dt);
            String status=""; if(before)status=WorkLanguage.text(R.string.wh_text_124);else if(holiday)status=WorkLanguage.text(R.string.wh_text_125);else if(getAnnualLeaveFraction(d)>0)status=getAnnualLeaveFraction(d)==0.5f?"Half leave":"Annual leave";else if(leave)status=WorkLanguage.text(R.string.wh_text_053);else if(manualRest)status=WorkLanguage.text(R.string.wh_text_054);else if(!future&&autoRest)status=overtime>0?WorkLanguage.text(R.string.wh_text_126)+shortHours(overtime):WorkLanguage.text(R.string.wh_text_054);else if(!future&&total>0)status=shortHours(total)+(overtime>0?WorkLanguage.text(R.string.wh_text_127):"");else if(future&&override)status=WorkLanguage.text(R.string.wh_text_099);
            TextView st=text(status,10,annualLeave||leave||holiday||manualRest||override||autoRest||overtime>0);st.setGravity(Gravity.CENTER);cell.addView(st);
            if(!before)cell.setOnClickListener(v->{if(isBankHoliday(d))showHolidayNoteDialog(d);else showEditDayDialog(d);});
            calendarGrid.addView(cell,gridParams());
        }
    }

    private void rebuildExceptions(LocalDate end) { exceptionsContainer.removeAllViews(); LocalDate start=displayedMonth.atDay(1),ws=getWorkStartDate(); if(ws!=null&&start.isBefore(ws))start=ws; if(start.isAfter(end)){exceptionsContainer.addView(text(WorkLanguage.text(R.string.wh_text_047),14,false));return;} addPeriodDetails(exceptionsContainer,start,end,false,false); }

    private void addPeriodDetails(LinearLayout container, LocalDate start, LocalDate end, boolean includeNormal, boolean includeAutoRest) {
        container.removeAllViews(); float daily=getConfiguredDailyHours(); DateTimeFormatter f=DateTimeFormatter.ofPattern(WorkLanguage.text(R.string.wh_text_031), WorkLanguage.locale()); int count=0;
        for(LocalDate d=start;!d.isAfter(end);d=d.plusDays(1)){
            boolean holiday=isBankHoliday(d),leave=!holiday&&isLeave(d),manualRest=!holiday&&!leave&&isManualRest(d),configured=isConfiguredWorkDay(d)&&!holiday,override=!holiday&&!leave&&!manualRest&&hasOverride(d),autoRest=!holiday&&!leave&&!manualRest&&!override&&!configured;
            float base=getBaseHoursForDate(d,daily,configured),ot=getOvertimeHours(d); String line=null;
            if(holiday)line=d.format(f)+WorkLanguage.text(R.string.wh_text_128)+getBankHolidayName(d)+WorkLanguage.text(R.string.wh_text_129);
            else if(getAnnualLeaveFraction(d)>0)line=d.format(f)+" | Paid annual leave "+(getAnnualLeaveFraction(d)==0.5f?"½":"1")+" days";else if(leave)line=d.format(f)+WorkLanguage.text(R.string.wh_text_130)+(getLeaveNote(d).isEmpty()?"":" | "+getLeaveNote(d))+WorkLanguage.text(R.string.wh_text_129);
            else if(manualRest)line=d.format(f)+WorkLanguage.text(R.string.wh_text_131);
            else if(override)line=d.format(f)+WorkLanguage.text(R.string.wh_text_132)+formatDurationHours(base)+(getDayTimeSummary(d).isEmpty()?"":" | "+getDayTimeSummary(d));
            else if(includeAutoRest&&autoRest)line=d.format(f)+WorkLanguage.text(R.string.wh_text_133);
            else if(includeNormal&&base>0)line=d.format(f)+WorkLanguage.text(R.string.wh_text_134)+formatDurationHours(base);
            if(ot>0){String otText=WorkLanguage.text(R.string.wh_text_126)+getOvertimeTimeSummary(d)+" | "+formatDurationHours(ot);line=line==null?d.format(f)+" | "+otText:line+" | "+otText;}
            String dayNote=getDayNote(d);
            if(!dayNote.isEmpty()) line=(line==null?d.format(f)+" | "+(autoRest?WorkLanguage.text(R.string.wh_text_054):formatDurationHours(base+ot)):line)+WorkLanguage.text(R.string.wh_text_135)+dayNote;
            if(line!=null){TextView row=text(line,13,holiday||leave||manualRest||override||ot>0||!dayNote.isEmpty());row.setPadding(0,dp(5),0,dp(5));container.addView(row);count++;}
        }
        if(count==0)container.addView(text(includeNormal?WorkLanguage.text(R.string.wh_text_136):WorkLanguage.text(R.string.wh_text_137),13,false));
    }

    private void showEditDayDialog(LocalDate date) {
        LocalDate ws=getWorkStartDate(); if(ws!=null&&date.isBefore(ws))return;
        float daily=getConfiguredDailyHours(); boolean configured=isConfiguredWorkDay(date), hasOverride=hasOverride(date);
        String defaultStart=prefs.getString(START_TIME_KEY,"09:00"),defaultEnd=prefs.getString(END_TIME_KEY,"17:30"); int defaultBreak=prefs.getInt(BREAK_MINUTES_KEY,30);
        String currentStart=prefs.getString(dayStartKey(date),defaultStart),currentEnd=prefs.getString(dayEndKey(date),defaultEnd); int currentBreak=prefs.getInt(dayBreakKey(date),defaultBreak);
        boolean hasOt=hasOvertime(date); String currentOtStart=prefs.getString(overtimeStartKey(date),currentEnd),currentOtEnd=prefs.getString(overtimeEndKey(date),currentEnd);

        ScrollView sc=new ScrollView(this); LinearLayout box=vertical(); box.setPadding(dp(22),dp(8),dp(22),dp(8)); sc.addView(box);
        box.addView(text(WorkLanguage.text(R.string.wh_text_138),14,true)); RadioGroup group=new RadioGroup(this); RadioButton normal=new RadioButton(this),leave=new RadioButton(this),rest=new RadioButton(this),annual=new RadioButton(this); normal.setText(WorkLanguage.text(R.string.wh_text_056));leave.setText(WorkLanguage.text(R.string.wh_text_106));rest.setText(WorkLanguage.text(R.string.wh_text_107));annual.setText("Paid annual leave");group.addView(normal);group.addView(leave);group.addView(annual);group.addView(rest);box.addView(group);
        if(getAnnualLeaveFraction(date)>0)annual.setChecked(true);else if(isLeave(date))leave.setChecked(true);else if(isManualRest(date)||(!configured&&!hasOverride))rest.setChecked(true);else normal.setChecked(true);
        CheckBox halfAnnual=new CheckBox(this);halfAnnual.setText("Half-day annual leave (50% pay)");halfAnnual.setChecked(getAnnualLeaveFraction(date)==0.5f);box.addView(halfAnnual);
         EditText annualEnd=new EditText(this);annualEnd.setSingleLine(true);annualEnd.setHint("End date YYYY-MM-DD (blank: same day)");annualEnd.setInputType(InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_DATE);box.addView(annualEnd);UiStyle.input(this,annualEnd);
         TextView reasonLabel=text(WorkLanguage.text(R.string.wh_text_109),14,false);reasonLabel.setPadding(0,dp(8),0,0);box.addView(reasonLabel);EditText reason=new EditText(this);reason.setMinLines(2);reason.setMaxLines(4);reason.setText(getLeaveNote(date));box.addView(reason);UiStyle.input(this,reason);reason.setHint(WorkLanguage.text(R.string.wh_text_139));
        TextView timeTitle=text(WorkLanguage.text(R.string.wh_text_140),14,true);timeTitle.setPadding(0,dp(12),0,dp(6));box.addView(timeTitle);LinearLayout tr=horizontal();Button startButton=button(currentStart),endButton=button(currentEnd);tr.addView(startButton,new LinearLayout.LayoutParams(0,dp(50),1));TextView to=text(WorkLanguage.text(R.string.wh_text_007),14,false);to.setGravity(Gravity.CENTER);tr.addView(to,new LinearLayout.LayoutParams(dp(38),dp(50)));tr.addView(endButton,new LinearLayout.LayoutParams(0,dp(50),1));box.addView(tr);
        TextView breakLabel=text(WorkLanguage.text(R.string.wh_text_141),14,false);breakLabel.setPadding(0,dp(10),0,0);box.addView(breakLabel);EditText breakInput=new EditText(this);breakInput.setSingleLine(true);breakInput.setInputType(InputType.TYPE_CLASS_NUMBER);breakInput.setText(String.valueOf(currentBreak));UiStyle.input(this,breakInput);box.addView(breakInput);

        TextView otTitle=text(WorkLanguage.text(R.string.wh_text_142),14,true);otTitle.setPadding(0,dp(16),0,dp(4));box.addView(otTitle);CheckBox overtimeCheck=new CheckBox(this);overtimeCheck.setText(WorkLanguage.text(R.string.wh_text_143));overtimeCheck.setChecked(hasOt);box.addView(overtimeCheck);
        LinearLayout otr=horizontal();Button otStartButton=button(currentOtStart),otEndButton=button(currentOtEnd);otr.addView(otStartButton,new LinearLayout.LayoutParams(0,dp(50),1));TextView otTo=text(WorkLanguage.text(R.string.wh_text_007),14,false);otTo.setGravity(Gravity.CENTER);otr.addView(otTo,new LinearLayout.LayoutParams(dp(38),dp(50)));otr.addView(otEndButton,new LinearLayout.LayoutParams(0,dp(50),1));box.addView(otr);
        TextView wageTitle=text(WorkLanguage.text(R.string.wh_text_144),14,true);wageTitle.setPadding(0,dp(16),0,dp(2));box.addView(wageTitle);
        CheckBox wageDeductCheck=new CheckBox(this);wageDeductCheck.setText(WorkLanguage.text(R.string.wh_text_145));wageDeductCheck.setChecked(prefs.getBoolean(wageDeductKey(date),false));box.addView(wageDeductCheck);
        TextView noteLabel=text(WorkLanguage.text(R.string.wh_text_146),14,true);noteLabel.setPadding(0,dp(14),0,dp(4));box.addView(noteLabel);
        EditText dayNoteInput=createDayNoteInput(date);box.addView(dayNoteInput);
        TextView calculated=text("",15,true);calculated.setPadding(0,dp(10),0,0);box.addView(calculated);
        final String[] ss={currentStart},se={currentEnd},os={currentOtStart},oe={currentOtEnd};
        Runnable update=()->{float base=0,ot=0;if(normal.isChecked()){Integer b=parseBreakMinutes(breakInput.getText().toString());Float h=calculateHours(ss[0],se[0],b==null?-1:b);if(h!=null)base=h;}if(normal.isChecked()&&overtimeCheck.isChecked()){Float h=calculateHours(os[0],oe[0],0);if(h!=null)ot=h;}calculated.setText(WorkLanguage.text(R.string.wh_text_147)+formatDurationHours(base)+WorkLanguage.text(R.string.wh_text_148)+formatDurationHours(ot)+WorkLanguage.text(R.string.wh_text_149)+formatDurationHours(base+ot));};
        startButton.setOnClickListener(v->showTimePicker(ss[0],x->{ss[0]=x;startButton.setText(x);update.run();})); endButton.setOnClickListener(v->showTimePicker(se[0],x->{se[0]=x;endButton.setText(x);if(!hasOt&&!overtimeCheck.isChecked()){os[0]=x;oe[0]=x;otStartButton.setText(x);otEndButton.setText(x);}update.run();}));
        otStartButton.setOnClickListener(v->showTimePicker(os[0],x->{os[0]=x;otStartButton.setText(x);update.run();}));otEndButton.setOnClickListener(v->showTimePicker(oe[0],x->{oe[0]=x;otEndButton.setText(x);update.run();}));
        Runnable controls=()->{boolean n=normal.isChecked(),l=leave.isChecked(),o=n&&overtimeCheck.isChecked();halfAnnual.setVisibility(annual.isChecked()?View.VISIBLE:View.GONE);annualEnd.setVisibility(annual.isChecked()?View.VISIBLE:View.GONE);overtimeCheck.setEnabled(n);startButton.setEnabled(n);endButton.setEnabled(n);breakInput.setEnabled(n);reasonLabel.setVisibility(l?View.VISIBLE:View.GONE);reason.setVisibility(l?View.VISIBLE:View.GONE);reason.setEnabled(l);otStartButton.setEnabled(o);otEndButton.setEnabled(o);update.run();};group.setOnCheckedChangeListener((g,id)->controls.run());overtimeCheck.setOnCheckedChangeListener((b,c)->controls.run());
        breakInput.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence t,int start,int count,int after){}public void onTextChanged(CharSequence t,int start,int before,int count){update.run();}public void afterTextChanged(android.text.Editable t){}});controls.run();

        DateTimeFormatter tf=DateTimeFormatter.ofPattern(WorkLanguage.text(R.string.wh_text_150), WorkLanguage.locale()); AlertDialog dialog=new AlertDialog.Builder(this).setTitle(date.format(tf)).setView(sc).setPositiveButton(WorkLanguage.text(R.string.wh_text_151),null).setNeutralButton(WorkLanguage.text(R.string.wh_text_152),null).setNegativeButton(WorkLanguage.text(R.string.wh_text_024),null).create();
        dialog.setOnShowListener(x->{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String note=reason.getText().toString().trim();String dayNote=dayNoteInput.getText().toString().trim();float base=0,ot=0;int br=0;if(normal.isChecked()){Integer b=parseBreakMinutes(breakInput.getText().toString());if(b==null||b<0||b>=1440){breakInput.setError(WorkLanguage.text(R.string.wh_text_153));return;}br=b;Float h=calculateHours(ss[0],se[0],br);if(h==null){Toast.makeText(this,WorkLanguage.text(R.string.wh_text_154),Toast.LENGTH_SHORT).show();return;}base=h;}if(normal.isChecked()&&overtimeCheck.isChecked()){Float h=calculateHours(os[0],oe[0],0);if(h==null||h<=0){Toast.makeText(this,WorkLanguage.text(R.string.wh_text_155),Toast.LENGTH_SHORT).show();return;}ot=h;}final float fBase=base,fOt=ot;LocalDate annualUntil=date;if(annual.isChecked()&&!annualEnd.getText().toString().trim().isEmpty()){try{annualUntil=LocalDate.parse(annualEnd.getText().toString().trim());}catch(Exception ex){annualEnd.setError("YYYY-MM-DD");return;}if(annualUntil.isBefore(date)||annualUntil.isAfter(date.plusYears(2))){annualEnd.setError("End date must be within two years");return;}}final LocalDate annualLast=annualUntil;final int fBr=br;String target=annual.isChecked()?"Paid annual leave":leave.isChecked()?WorkLanguage.text(R.string.wh_text_053):rest.isChecked()?WorkLanguage.text(R.string.wh_text_054):WorkLanguage.text(R.string.wh_text_056);String msg=WorkLanguage.text(R.string.wh_text_156)+date.format(tf)+WorkLanguage.text(R.string.wh_text_157)+target+(normal.isChecked()?WorkLanguage.text(R.string.wh_text_158)+ss[0]+WorkLanguage.text(R.string.wh_text_159)+se[0]+WorkLanguage.text(R.string.wh_text_160)+fBr+WorkLanguage.text(R.string.wh_text_076):"")+(overtimeCheck.isChecked()?WorkLanguage.text(R.string.wh_text_148)+os[0]+"–"+oe[0]+"（"+formatDurationHours(fOt)+"）":"")+WorkLanguage.text(R.string.wh_text_035)+formatDurationHours(fBase+fOt)+(wageDeductCheck.isChecked()?WorkLanguage.text(R.string.wh_text_161):"")+(dayNote.isEmpty()?"":WorkLanguage.text(R.string.wh_text_135)+dayNote);
            new AlertDialog.Builder(this).setTitle(WorkLanguage.text(R.string.wh_text_162)).setMessage(msg).setNegativeButton(WorkLanguage.text(R.string.wh_text_024),null).setPositiveButton(WorkLanguage.text(R.string.wh_text_163),(d,w)->{SharedPreferences.Editor e=prefs.edit();if(annual.isChecked()){for(LocalDate day=date;!day.isAfter(annualLast);day=day.plusDays(1)){if(isBankHoliday(day)||!isConfiguredWorkDay(day))continue;e.putFloat(ANNUAL_LEAVE_PREFIX+day,halfAnnual.isChecked()?0.5f:1f).remove(leaveKey(day)).remove(leaveNoteKey(day)).remove(restKey(day)).remove(overrideKey(day)).remove(overtimeStartKey(day)).remove(overtimeEndKey(day)).remove(wageDeductKey(day));}}else if(leave.isChecked()){e.remove(ANNUAL_LEAVE_PREFIX+date);e.putBoolean(leaveKey(date),true).remove(restKey(date)).remove(overrideKey(date)).remove(dayStartKey(date)).remove(dayEndKey(date)).remove(dayBreakKey(date));if(note.isEmpty())e.remove(leaveNoteKey(date));else e.putString(leaveNoteKey(date),note);}else if(rest.isChecked()){e.remove(ANNUAL_LEAVE_PREFIX+date);e.putBoolean(restKey(date),true).remove(leaveKey(date)).remove(leaveNoteKey(date)).remove(overrideKey(date)).remove(dayStartKey(date)).remove(dayEndKey(date)).remove(dayBreakKey(date));}else if(normal.isChecked()){e.remove(ANNUAL_LEAVE_PREFIX+date).remove(leaveKey(date)).remove(leaveNoteKey(date)).remove(restKey(date));boolean same=configured&&ss[0].equals(defaultStart)&&se[0].equals(defaultEnd)&&fBr==defaultBreak&&Math.abs(fBase-daily)<0.0001f;if(same)e.remove(overrideKey(date)).remove(dayStartKey(date)).remove(dayEndKey(date)).remove(dayBreakKey(date));else e.putFloat(overrideKey(date),fBase).putString(dayStartKey(date),ss[0]).putString(dayEndKey(date),se[0]).putInt(dayBreakKey(date),fBr);}if(normal.isChecked()&&overtimeCheck.isChecked())e.putString(overtimeStartKey(date),os[0]).putString(overtimeEndKey(date),oe[0]);else e.remove(overtimeStartKey(date)).remove(overtimeEndKey(date));if(!annual.isChecked()&&wageDeductCheck.isChecked())e.putBoolean(wageDeductKey(date),true);else e.remove(wageDeductKey(date));writeDayNote(e,date,dayNote);e.apply();WorkAlarmManager.forceSync(this);dialog.dismiss();refreshAll();Toast.makeText(this,WorkLanguage.text(R.string.wh_text_164),Toast.LENGTH_SHORT).show();}).show();});
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->new AlertDialog.Builder(this).setTitle(WorkLanguage.text(R.string.wh_text_165)).setMessage(WorkLanguage.text(R.string.wh_text_166)).setNegativeButton(WorkLanguage.text(R.string.wh_text_024),null).setPositiveButton(WorkLanguage.text(R.string.wh_text_167),(d,w)->{prefs.edit().remove(overrideKey(date)).remove(dayStartKey(date)).remove(dayEndKey(date)).remove(dayBreakKey(date)).remove(overtimeStartKey(date)).remove(overtimeEndKey(date)).remove(leaveKey(date)).remove(leaveNoteKey(date)).remove(restKey(date)).remove(wageDeductKey(date)).remove(ANNUAL_LEAVE_PREFIX+date).apply();WorkAlarmManager.forceSync(this);dialog.dismiss();refreshAll();}).show());});
        dialog.show();
    }

    private String getDayNote(LocalDate date) { return prefs.getString(DAY_NOTE_PREFIX+date,""); }
    private void writeDayNote(SharedPreferences.Editor editor, LocalDate date, String note) {
        if (note.isEmpty()) editor.remove(DAY_NOTE_PREFIX+date); else editor.putString(DAY_NOTE_PREFIX+date,note);
    }
    private EditText createDayNoteInput(LocalDate date) {
        EditText input=new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setGravity(Gravity.TOP | Gravity.START);input.setMinLines(2);input.setMaxLines(5);
        UiStyle.input(this,input);input.setHint(WorkLanguage.text(R.string.wh_text_168));input.setText(getDayNote(date));return input;
    }
    private void showHolidayNoteDialog(LocalDate date) {
        LinearLayout box=vertical();box.setPadding(dp(22),dp(8),dp(22),dp(8));
        box.addView(text(getBankHolidayName(date)+WorkLanguage.text(R.string.wh_text_169),14,true));
        EditText input=createDayNoteInput(date);box.addView(input);
        new AlertDialog.Builder(this).setTitle(date+WorkLanguage.text(R.string.wh_text_170)).setView(box).setNegativeButton(WorkLanguage.text(R.string.wh_text_024),null)
            .setPositiveButton(WorkLanguage.text(R.string.wh_text_151),(dialog,which)->{SharedPreferences.Editor editor=prefs.edit();writeDayNote(editor,date,input.getText().toString().trim());editor.apply();refreshAll();}).show();
    }

    private void chooseWorkWeek(){LocalDate initial=displayedWeekStart,today=LocalDate.now(),ws=getWorkStartDate();DatePickerDialog d=new DatePickerDialog(this,(v,y,m,day)->{LocalDate picked=LocalDate.of(y,m+1,day);displayedWeekStart=mondayOf(picked);refreshWeek();},initial.getYear(),initial.getMonthValue()-1,initial.getDayOfMonth());d.getDatePicker().setMaxDate(System.currentTimeMillis());if(ws!=null)d.getDatePicker().setMinDate(ws.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());d.show();}
    private void chooseWorkMonth(){LocalDate ws=getWorkStartDate();int minYear=ws==null?Math.max(2000,displayedMonth.getYear()-20):ws.getYear(),maxYear=Math.max(displayedMonth.getYear(),YearMonth.now().plusYears(10).getYear());LinearLayout box=horizontal();box.setPadding(dp(24),dp(12),dp(24),dp(4));box.setGravity(Gravity.CENTER);NumberPicker yp=new NumberPicker(this);yp.setMinValue(minYear);yp.setMaxValue(maxYear);yp.setValue(Math.max(minYear,Math.min(maxYear,displayedMonth.getYear())));box.addView(yp,new LinearLayout.LayoutParams(0,-2,1f));NumberPicker mp=new NumberPicker(this);mp.setMinValue(1);mp.setMaxValue(12);mp.setDisplayedValues(new String[]{WorkLanguage.text(R.string.wh_text_011),WorkLanguage.text(R.string.wh_text_012),WorkLanguage.text(R.string.wh_text_013),WorkLanguage.text(R.string.wh_text_014),WorkLanguage.text(R.string.wh_text_015),WorkLanguage.text(R.string.wh_text_016),WorkLanguage.text(R.string.wh_text_017),WorkLanguage.text(R.string.wh_text_018),WorkLanguage.text(R.string.wh_text_019),WorkLanguage.text(R.string.wh_text_020),WorkLanguage.text(R.string.wh_text_021),WorkLanguage.text(R.string.wh_text_022)});mp.setValue(displayedMonth.getMonthValue());box.addView(mp,new LinearLayout.LayoutParams(0,-2,1f));AlertDialog dialog=new AlertDialog.Builder(this).setTitle(WorkLanguage.text(R.string.wh_text_023)).setView(box).setNegativeButton(WorkLanguage.text(R.string.wh_text_024),null).setPositiveButton(WorkLanguage.text(R.string.wh_text_025),null).create();dialog.setOnShowListener(x->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{YearMonth picked=YearMonth.of(yp.getValue(),mp.getValue()),first=ws==null?null:YearMonth.from(ws);if(first!=null&&picked.isBefore(first)){Toast.makeText(this,WorkLanguage.text(R.string.wh_text_027),Toast.LENGTH_SHORT).show();return;}displayedMonth=picked;refreshMonth();dialog.dismiss();}));dialog.show();}
    private void showDatePicker(boolean startPicker){LocalDate initial=startPicker?rangeStart:rangeEnd,today=LocalDate.now(),ws=getWorkStartDate();if(ws!=null&&initial.isBefore(ws))initial=ws;DatePickerDialog d=new DatePickerDialog(this,(v,y,m,day)->{LocalDate s=LocalDate.of(y,m+1,day);if(s.isAfter(today))s=today;if(ws!=null&&s.isBefore(ws))s=ws;if(startPicker){rangeStart=s;if(rangeEnd.isBefore(rangeStart))rangeEnd=rangeStart;}else{rangeEnd=s;if(rangeStart.isAfter(rangeEnd))rangeStart=rangeEnd;}updateRangeButtons();calculateRange();},initial.getYear(),initial.getMonthValue()-1,initial.getDayOfMonth());d.getDatePicker().setMaxDate(System.currentTimeMillis());if(ws!=null)d.getDatePicker().setMinDate(ws.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());d.show();}
    private void updateRangeButtons(){DateTimeFormatter f=DateTimeFormatter.ofPattern("yyyy-MM-dd");rangeStartButton.setText(WorkLanguage.text(R.string.wh_text_029)+rangeStart.format(f));rangeEndButton.setText(WorkLanguage.text(R.string.wh_text_030)+rangeEnd.format(f));}
    private void calculateRange(){if(rangeDetailsContainer==null)return;rangeDetailsContainer.removeAllViews();LocalDate today=LocalDate.now(),ws=getWorkStartDate(),start=rangeStart,end=rangeEnd.isAfter(today)?today:rangeEnd;if(ws!=null&&start.isBefore(ws))start=ws;if(start.isAfter(end)){rangeSummaryText.setText(WorkLanguage.text(R.string.wh_text_171));return;}Stats s=collectStats(start,end);rangeSummaryText.setText(start+WorkLanguage.text(R.string.wh_text_007)+end+WorkLanguage.text(R.string.wh_text_035)+formatDurationHours(s.totalHours)+WorkLanguage.text(R.string.wh_text_116)+formatDurationHours(s.overtimeHours)+"）\n"+StatusStatsFormatter.format(s.workDays,s.leaveDays,s.holidayDays,s.restDays));addPeriodDetails(rangeDetailsContainer,start,end,false,true);}
    private Stats collectStats(LocalDate start,LocalDate end){Stats s=new Stats();if(start==null||end==null||start.isAfter(end))return s;float daily=getConfiguredDailyHours();LocalDate ws=getWorkStartDate();for(LocalDate d=start;!d.isAfter(end);d=d.plusDays(1)){if(ws!=null&&d.isBefore(ws))continue;boolean h=isBankHoliday(d),l=!h&&isLeave(d),r=!h&&!l&&isManualRest(d),c=isConfiguredWorkDay(d)&&!h,o=!h&&!l&&!r&&hasOverride(d),a=!h&&!l&&!r&&!o&&!c;float base=getBaseHoursForDate(d,daily,c),ot=getOvertimeHours(d);s.totalHours+=base+ot;s.overtimeHours+=ot;if(base+ot>0)s.workDays++;if(l)s.leaveDays++;if(getAnnualLeaveFraction(d)>0)s.annualLeaveDays+=getAnnualLeaveFraction(d);if(h)s.holidayDays++;if(r||a)s.restDays++;if(o)s.overrideDays++;}return s;}
    private static class Stats{float totalHours,overtimeHours;int workDays,leaveDays,holidayDays,restDays,overrideDays;float annualLeaveDays;}

    private interface TimeSelectedListener{void onSelected(String value);} private void showTimePicker(String initial,TimeSelectedListener l){LocalTime t=parseTime(initial);if(t==null)t=LocalTime.of(9,0);new TimePickerDialog(this,(v,h,m)->l.onSelected(String.format(Locale.US,"%02d:%02d",h,m)),t.getHour(),t.getMinute(),true).show();}
    private Integer parseBreakMinutes(String raw){try{return Integer.parseInt(raw.trim());}catch(Exception e){return null;}}
    private Float calculateHours(String s,String e,int br){if(br<0||br>=1440)return null;LocalTime a=parseTime(s),b=parseTime(e);if(a==null||b==null)return null;long m=Duration.between(a,b).toMinutes();if(m<=0)m+=1440;long w=m-br;return w<0?null:w/60f;}
    private boolean hasOvertime(LocalDate d){return prefs.contains(overtimeStartKey(d))&&prefs.contains(overtimeEndKey(d));}
    private float getOvertimeHours(LocalDate d){if(getAnnualLeaveFraction(d)>0)return 0f;if(!hasOvertime(d))return 0f;Float h=calculateHours(prefs.getString(overtimeStartKey(d),""),prefs.getString(overtimeEndKey(d),""),0);return h==null?0f:h;}
    private String getOvertimeTimeSummary(LocalDate d){return hasOvertime(d)?prefs.getString(overtimeStartKey(d),"")+"–"+prefs.getString(overtimeEndKey(d),""):"";}
    private String getDayTimeSummary(LocalDate d){if(!prefs.contains(dayStartKey(d))||!prefs.contains(dayEndKey(d)))return "";return prefs.getString(dayStartKey(d),"")+"–"+prefs.getString(dayEndKey(d),"")+WorkLanguage.text(R.string.wh_text_172)+prefs.getInt(dayBreakKey(d),0)+WorkLanguage.text(R.string.wh_text_058);}
    private boolean isConfiguredWorkDay(LocalDate d){
        if("monthly".equals(prefs.getString(REST_RULE_MODE_KEY,"weekly"))) return !getMonthlyRestDays().contains(d.getDayOfMonth());
        int i=d.getDayOfWeek().getValue()-1; return prefs.getBoolean("day_"+i,i<5);
    }
    private Set<Integer> getMonthlyRestDays(){Set<Integer>s=new HashSet<>();String raw=prefs.getString(MONTHLY_REST_DAYS_KEY,"");if(raw==null||raw.trim().isEmpty())return s;for(String p:raw.replace('，',',').split(",")){try{int v=Integer.parseInt(p.trim());if(v>=1&&v<=31)s.add(v);}catch(Exception ignored){}}return s;}
    private float getConfiguredDailyHours(){LocalTime s=parseTime(prefs.getString(START_TIME_KEY,"09:00")),e=parseTime(prefs.getString(END_TIME_KEY,"17:30"));int br=prefs.getInt(BREAK_MINUTES_KEY,30);if(s==null||e==null)return prefs.getFloat("daily_hours",8f);long m=Duration.between(s,e).toMinutes();if(m<=0)m+=1440;return Math.max(0,m-br)/60f;}
    private LocalTime parseTime(String r){try{return LocalTime.parse(r,DateTimeFormatter.ofPattern("HH:mm"));}catch(Exception e){return null;}}
    private LocalDate getWorkStartDate(){String s=prefs.getString(WORK_START_DATE_KEY,"");try{return s==null||s.isEmpty()?null:LocalDate.parse(s);}catch(Exception e){return null;}}
    private LocalDate mondayOf(LocalDate d){return d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));}
    private float getBaseHoursForDate(LocalDate d,float daily,boolean configured){LocalDate ws=getWorkStartDate();if(ws!=null&&d.isBefore(ws))return 0;if(isBankHoliday(d)||isLeave(d)||isManualRest(d)||getAnnualLeaveFraction(d)>0)return 0;return prefs.getFloat(overrideKey(d),configured?daily:0);}
    private float getAnnualLeaveFraction(LocalDate d){return prefs.getFloat(ANNUAL_LEAVE_PREFIX+d,0f);} private boolean hasOverride(LocalDate d){return prefs.contains(overrideKey(d));} private boolean isLeave(LocalDate d){return prefs.getBoolean(leaveKey(d),false);} private boolean isManualRest(LocalDate d){return prefs.getBoolean(restKey(d),false);} private String getLeaveNote(LocalDate d){return prefs.getString(leaveNoteKey(d),"");}
    private String overrideKey(LocalDate d){return OVERRIDE_PREFIX+d;} private String dayStartKey(LocalDate d){return DAY_START_PREFIX+d;} private String dayEndKey(LocalDate d){return DAY_END_PREFIX+d;} private String dayBreakKey(LocalDate d){return DAY_BREAK_PREFIX+d;} private String overtimeStartKey(LocalDate d){return OVERTIME_START_PREFIX+d;} private String overtimeEndKey(LocalDate d){return OVERTIME_END_PREFIX+d;} private String leaveKey(LocalDate d){return LEAVE_PREFIX+d;} private String wageDeductKey(LocalDate d){return WAGE_DEDUCT_PREFIX+d;} private String leaveNoteKey(LocalDate d){return LEAVE_NOTE_PREFIX+d;} private String restKey(LocalDate d){return REST_PREFIX+d;}
    private boolean isBankHoliday(LocalDate d){return HolidayCalendar.isHoliday(prefs,d);}
    private String getBankHolidayName(LocalDate d){return HolidayCalendar.getHolidayName(prefs,d);}
    private LocalDate observedDate(LocalDate d){if(d.getDayOfWeek()==DayOfWeek.SATURDAY)return d.plusDays(2);if(d.getDayOfWeek()==DayOfWeek.SUNDAY)return d.plusDays(1);return d;}
    private LocalDate easterSunday(int y){int a=y%19,b=y/100,c=y%100,d=b/4,e=b%4,f=(b+8)/25,g=(b-f+1)/3,h=(19*a+b-d-g+15)%30,i=c/4,k=c%4,l=(32+2*e+2*i-h-k)%7,m=(a+11*h+22*l)/451,mo=(h+l-7*m+114)/31,da=((h+l-7*m+114)%31)+1;return LocalDate.of(y,mo,da);}
    private String formatDurationHours(float h){int m=Math.round(h*60),hh=m/60,mm=m%60;if(mm==0)return hh+WorkLanguage.text(R.string.wh_text_173);if(hh==0)return mm+WorkLanguage.text(R.string.wh_text_076);return hh+WorkLanguage.text(R.string.wh_text_174)+mm+WorkLanguage.text(R.string.wh_text_076);} private String shortHours(float h){int m=Math.round(h*60);return m%60==0?(m/60)+"h":String.format(Locale.US,"%.1fh",h);}
    private TextView statLineText(){TextView v=text("",15,true);v.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);v.setSingleLine(true);v.setPadding(dp(4),dp(2),dp(4),dp(2));return v;}
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;} private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;} private LinearLayout card(){LinearLayout l=vertical();l.setPadding(dp(16),dp(15),dp(16),dp(15));UiStyle.card(this,l);return l;} private Button button(String s){Button b=new Button(this);b.setText(s);UiStyle.button(this,b,false);return b;} private TextView text(String s,int sp,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(sp);v.setTextColor(UiStyle.TEXT);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
    private GridLayout.LayoutParams gridParams(){GridLayout.LayoutParams p=new GridLayout.LayoutParams();p.width=0;p.height=dp(58);p.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);p.setMargins(dp(1),dp(1),dp(1),dp(1));return p;} private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
}
