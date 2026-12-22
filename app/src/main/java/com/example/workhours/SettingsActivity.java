package com.example.workhours;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.media.RingtoneManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class SettingsActivity extends LocalizedActivity {

    // Unified settings-page typography and sizing.
    private static final int UI_PAGE_TITLE_SP = 22;
    private static final int UI_SECTION_TITLE_SP = 16;
    private static final int UI_LABEL_SP = 15;
    private static final int UI_VALUE_SP = 14;
    private static final int UI_BODY_SP = 13;
    private static final int UI_ROW_DP = 42;
    private static final int UI_ACTION_DP = 46;
    private static final int UI_PRIMARY_MENU_DP = 52;

    private static final String PREFS = "work_hours_prefs";
    private static final String START_TIME_KEY = "start_time";
    private static final String END_TIME_KEY = "end_time";
    private static final String BREAK_MINUTES_KEY = "break_minutes";
    private static final String WORK_START_DATE_KEY = "work_start_date";
    private static final String MONTHLY_REST_DAYS_KEY = "monthly_rest_days";
    private static final String REST_RULE_MODE_KEY = "rest_rule_mode";
    private static final String WAGE_MODE_KEY = "wage_mode";
    private static final String HOURLY_RATE_KEY = "hourly_rate";
    private static final String MONTHLY_SALARY_KEY = "monthly_salary";
    private static final String WAGE_HISTORY_KEY = "wage_history";
    private static final int REQUEST_EXPORT = 2001;
    private static final int REQUEST_IMPORT = 2002;
    private static final int REQUEST_RINGTONE = 2003;
    private static final int BACKUP_FORMAT_VERSION = 1;

    private SharedPreferences prefs;
    private EditText startInput;
    private EditText endInput;
    private EditText breakInput;
    private EditText monthlyRestInput;
    private Button monthlyRestButton;
    private Button weeklyRestModeButton;
    private Button monthlyRestModeButton;
    private LinearLayout weeklyRestGroup;
    private LinearLayout monthlyRestGroup;
    private GridLayout monthlyRestCalendarGrid;
    private TextView monthlyRestMonthTitle;
    private java.time.YearMonth displayedRestMonth;
    private String restRuleMode = "weekly";
    private String holidayRegion = HolidayCalendar.DEFAULT_REGION;
    private Button holidayRegionButton;
    private CheckBox publicHolidayPaidCheck;
    private LinearLayout holidayHistoryContainer;
    private LinearLayout alarmOptionsGroup;
    private TextView previewText;
    private Button workStartDateButton;
    private CheckBox workAlarmCheck;
    private CheckBox alarmFollowWorkTimeCheck;
    private EditText alarmTimeInput;
    private LinearLayout alarmTimeGroup;
    private EditText alarmUpdateTimeInput;
    private Button alarmRingtoneButton;
    private CheckBox alarmVibrateCheck;
    private Button vibrationPatternButton;
    private Button fadeButton;
    private Button autoStopButton;
    private CheckBox snoozeEnabledCheck;
    private Button snoozeMinutesButton;
    private Button snoozeMaxButton;
    private Button alarmKeyActionButton;
    private Button alarmBackActionButton;
    private LocalDate workStartDate;
    private TextView currentWageText;
    private LinearLayout wageHistoryContainer;
    private Button themeModeButton;
    private boolean appliedDarkTheme;
    private boolean loadingSettings = false;
    private final Button[] restDayButtons = new Button[7];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        appliedDarkTheme = AppThemeManager.apply(this);
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        setContentView(buildUi());
        AppThemeManager.applySystemBars(this);
        loadSettings();
        setupInstantSave();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (appliedDarkTheme != AppThemeManager.isDark(this)) { recreate(); return; }
        if (prefs != null && prefs.getBoolean(WorkAlarmManager.ENABLED_KEY, false)) {
            WorkAlarmManager.sync(this);
        }
    }

    private ScrollView buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(20), dp(18), dp(24));
        scroll.addView(root);
        UiStyle.page(scroll);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(top);

        Button back = new Button(this);
        back.setText("‹");
        back.setTextSize(24);
        UiStyle.navButton(this, back);
        back.setOnClickListener(v -> finish());
        top.addView(back, new LinearLayout.LayoutParams(dp(58), dp(48)));
        TextView title = text(WorkLanguage.text(R.string.wh_text_175), UI_PAGE_TITLE_SP, true);
        top.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView info = text(WorkLanguage.text(R.string.wh_text_176), UI_BODY_SP, false);
        info.setPadding(0, dp(18), 0, dp(18));
        root.addView(info);

        LinearLayout appearanceSection = createCollapsibleSection(root, WorkLanguage.text(R.string.wh_text_177), false);
        TextView appearanceInfo = text(WorkLanguage.text(R.string.wh_text_178), UI_BODY_SP, false);
        appearanceInfo.setPadding(0, 0, 0, dp(8));
        appearanceSection.addView(appearanceInfo);
        themeModeButton = optionButton();
        themeModeButton.setOnClickListener(v -> chooseThemeMode());
        LinearLayout themeRow = settingInputRow(WorkLanguage.text(R.string.wh_text_179), dp(180));
        themeRow.addView(themeModeButton, compactInputParams(dp(180)));
        appearanceSection.addView(themeRow);
        refreshThemeButton();
        Button languageButton = optionButton();
        LinearLayout languageRow = settingInputRow(WorkLanguage.text(R.string.language_title), dp(180));
        languageRow.addView(languageButton, compactInputParams(dp(180)));
        appearanceSection.addView(languageRow);
        String[] choices = {"system", "zh-Hans", "zh-Hant", "en"};
        String[] labels = {WorkLanguage.text(R.string.follow_system),
                WorkLanguage.text(R.string.language_zh_hans),
                WorkLanguage.text(R.string.language_zh_hant),
                WorkLanguage.text(R.string.language_en)};
        com.yagay.common.sdk.locale.YLocaleManager languages = WorkLanguage.manager(this);
        int currentLanguage = java.util.Arrays.asList(choices).indexOf(languages.localChoice());
        languageButton.setText(labels[Math.max(0, currentLanguage)]);
        languageButton.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.language_title)
                .setSingleChoiceItems(labels, Math.max(0, currentLanguage), (dialog, which) -> {
                    dialog.dismiss();
                    languages.setLocalChoice(choices[which]);
                    // Same effective language (e.g. system -> English) still needs a refreshed setting label.
                    if (WorkLanguage.locale(this).toLanguageTag().equals(
                            getResources().getConfiguration().getLocales().get(0).toLanguageTag())) {
                        languageButton.setText(labels[which]);
                    }
                }).setNegativeButton(R.string.wh_text_024, null).show());


        LinearLayout basicSection = createCollapsibleSection(root, WorkLanguage.text(R.string.wh_text_180), true);
        basicSection.addView(text(WorkLanguage.text(R.string.wh_text_181), UI_SECTION_TITLE_SP, true));
        TextView startDateInfo = text(WorkLanguage.text(R.string.wh_text_182), UI_BODY_SP, false);
        startDateInfo.setPadding(0, dp(4), 0, dp(8));
        basicSection.addView(startDateInfo);

        LinearLayout dateRow = new LinearLayout(this);
        dateRow.setOrientation(LinearLayout.HORIZONTAL);
        basicSection.addView(dateRow);
        workStartDateButton = new Button(this);
        UiStyle.button(this, workStartDateButton, false);
        workStartDateButton.setOnClickListener(v -> chooseWorkStartDate());
        dateRow.addView(workStartDateButton, new LinearLayout.LayoutParams(0, dp(UI_ACTION_DP), 1f));
        Button clearDate = new Button(this);
        UiStyle.button(this, clearDate, false);
        clearDate.setText(WorkLanguage.text(R.string.wh_text_183));
        clearDate.setOnClickListener(v -> confirmClearWorkStartDate());
        LinearLayout.LayoutParams clearParams = new LinearLayout.LayoutParams(dp(86), dp(UI_ACTION_DP));
        clearParams.leftMargin = dp(8);
        dateRow.addView(clearDate, clearParams);

        TextView timeTitle = text(WorkLanguage.text(R.string.wh_text_184), UI_SECTION_TITLE_SP, true);
        timeTitle.setPadding(0, dp(24), 0, dp(8));
        basicSection.addView(timeTitle);
        LinearLayout startRow = settingInputRow(WorkLanguage.text(R.string.wh_text_185), dp(126));
        startInput = input("09:00", InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME);
        startRow.addView(startInput, compactInputParams(dp(126)));
        basicSection.addView(startRow);

        LinearLayout endRow = settingInputRow(WorkLanguage.text(R.string.wh_text_186), dp(126));
        endInput = input("17:30", InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME);
        endRow.addView(endInput, compactInputParams(dp(126)));
        basicSection.addView(endRow);

        LinearLayout breakRow = settingInputRow(WorkLanguage.text(R.string.wh_text_187), dp(126));
        breakInput = input("30", InputType.TYPE_CLASS_NUMBER);
        breakRow.addView(breakInput, compactInputParams(dp(126)));
        basicSection.addView(breakRow);

        LinearLayout alarmSection = createCollapsibleSection(root, WorkLanguage.text(R.string.wh_text_073), false);
        TextView alarmInfo = text(WorkLanguage.text(R.string.wh_text_188), UI_BODY_SP, false);
        alarmInfo.setPadding(0, 0, 0, dp(4));
        alarmSection.addView(alarmInfo);
        workAlarmCheck = new CheckBox(this);
        workAlarmCheck.setText(WorkLanguage.text(R.string.wh_text_189));
        workAlarmCheck.setTextSize(UI_LABEL_SP);
        workAlarmCheck.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (alarmOptionsGroup != null) alarmOptionsGroup.setVisibility(
                    isChecked ? android.view.View.VISIBLE : android.view.View.GONE);
            if (loadingSettings) return;
            if (isChecked) { WorkAlarmNotification.requestPermissionIfNeeded(this); WorkAlarmManager.requestAlarmPermissions(this); }
            persistSettings(false, false);
        });
        alarmSection.addView(workAlarmCheck);

        alarmOptionsGroup = new LinearLayout(this);
        alarmOptionsGroup.setOrientation(LinearLayout.VERTICAL);
        alarmSection.addView(alarmOptionsGroup);

        alarmFollowWorkTimeCheck = new CheckBox(this);
        alarmFollowWorkTimeCheck.setText(WorkLanguage.text(R.string.wh_text_190));
        alarmFollowWorkTimeCheck.setTextSize(UI_LABEL_SP);
        alarmOptionsGroup.addView(alarmFollowWorkTimeCheck);

        alarmTimeGroup = settingInputRow(WorkLanguage.text(R.string.wh_text_191), dp(126));
        alarmTimeInput = input("07:30", InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME);
        alarmTimeGroup.addView(alarmTimeInput, compactInputParams(dp(126)));
        alarmOptionsGroup.addView(alarmTimeGroup);

        Runnable updateAlarmTimeVisibility = () -> alarmTimeGroup.setVisibility(
                alarmFollowWorkTimeCheck.isChecked() ? android.view.View.GONE : android.view.View.VISIBLE);
        alarmFollowWorkTimeCheck.setOnCheckedChangeListener((buttonView, isChecked) -> {
            updateAlarmTimeVisibility.run();
            if (!loadingSettings) persistSettings(false, false);
        });

        LinearLayout updateTimeRow = settingInputRow(WorkLanguage.text(R.string.wh_text_192), dp(126));
        alarmUpdateTimeInput = input("12:00", InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME);
        updateTimeRow.addView(alarmUpdateTimeInput, compactInputParams(dp(126)));
        alarmOptionsGroup.addView(updateTimeRow);
        TextView updateTimeInfo = text(WorkLanguage.text(R.string.wh_text_193), UI_BODY_SP, false);
        updateTimeInfo.setPadding(0, dp(4), 0, 0);
        alarmOptionsGroup.addView(updateTimeInfo);

        LinearLayout alarmBehaviorSection = alarmOptionsGroup;
        TextView alarmBehaviorTitle = text(WorkLanguage.text(R.string.wh_text_194), UI_SECTION_TITLE_SP, true);
        alarmBehaviorTitle.setPadding(0, dp(18), 0, dp(6));
        alarmBehaviorSection.addView(alarmBehaviorTitle);
        TextView behaviorInfo = text(WorkLanguage.text(R.string.wh_text_195), UI_BODY_SP, false);
        behaviorInfo.setPadding(0, 0, 0, dp(8));
        alarmBehaviorSection.addView(behaviorInfo);

        alarmRingtoneButton = new Button(this);
        UiStyle.button(this, alarmRingtoneButton, false);
        alarmRingtoneButton.setOnClickListener(v -> chooseAlarmRingtone());
        LinearLayout ringtoneRow = settingInputRow(WorkLanguage.text(R.string.wh_text_196), dp(180));
        ringtoneRow.addView(alarmRingtoneButton, compactInputParams(dp(180)));
        alarmBehaviorSection.addView(ringtoneRow);

        alarmVibrateCheck = new CheckBox(this);
        alarmVibrateCheck.setText(WorkLanguage.text(R.string.wh_text_197)); alarmVibrateCheck.setTextSize(UI_LABEL_SP);
        alarmBehaviorSection.addView(alarmVibrateCheck);

        vibrationPatternButton = optionButton();
        vibrationPatternButton.setOnClickListener(v -> chooseOption(WorkLanguage.text(R.string.wh_text_198), vibrationPatternButton,
                new String[]{WorkLanguage.text(R.string.wh_text_199),WorkLanguage.text(R.string.wh_text_200),WorkLanguage.text(R.string.wh_text_201)}, new String[]{"normal","strong","pulse"}));
        LinearLayout vibrationRow = settingInputRow(WorkLanguage.text(R.string.wh_text_198), dp(150));
        vibrationRow.addView(vibrationPatternButton, compactInputParams(dp(150))); alarmBehaviorSection.addView(vibrationRow);

        fadeButton = optionButton();
        fadeButton.setOnClickListener(v -> chooseIntOption(WorkLanguage.text(R.string.wh_text_202), fadeButton,
                new String[]{WorkLanguage.text(R.string.wh_text_203),WorkLanguage.text(R.string.wh_text_204),WorkLanguage.text(R.string.wh_text_205),WorkLanguage.text(R.string.wh_text_206)}, new int[]{0,15,30,60}, WorkAlarmOptions.FADE_SECONDS_KEY));
        LinearLayout fadeRow = settingInputRow(WorkLanguage.text(R.string.wh_text_202), dp(150)); fadeRow.addView(fadeButton, compactInputParams(dp(150))); alarmBehaviorSection.addView(fadeRow);

        autoStopButton = optionButton();
        autoStopButton.setOnClickListener(v -> chooseIntOption(WorkLanguage.text(R.string.wh_text_207), autoStopButton,
                new String[]{WorkLanguage.text(R.string.wh_text_208),WorkLanguage.text(R.string.wh_text_209),WorkLanguage.text(R.string.wh_text_210),WorkLanguage.text(R.string.wh_text_211),WorkLanguage.text(R.string.wh_text_212)}, new int[]{0,5,10,15,30}, WorkAlarmOptions.AUTO_STOP_MINUTES_KEY));
        LinearLayout autoStopRow = settingInputRow(WorkLanguage.text(R.string.wh_text_207), dp(150)); autoStopRow.addView(autoStopButton, compactInputParams(dp(150))); alarmBehaviorSection.addView(autoStopRow);

        snoozeEnabledCheck = new CheckBox(this); snoozeEnabledCheck.setText(WorkLanguage.text(R.string.wh_text_213)); snoozeEnabledCheck.setTextSize(UI_LABEL_SP); alarmBehaviorSection.addView(snoozeEnabledCheck);
        snoozeMinutesButton = optionButton();
        snoozeMinutesButton.setOnClickListener(v -> chooseIntOption(WorkLanguage.text(R.string.wh_text_214), snoozeMinutesButton,
                new String[]{WorkLanguage.text(R.string.wh_text_209),WorkLanguage.text(R.string.wh_text_210),WorkLanguage.text(R.string.wh_text_211),WorkLanguage.text(R.string.wh_text_215)}, new int[]{5,10,15,20}, WorkAlarmOptions.SNOOZE_MINUTES_KEY));
        LinearLayout snoozeRow = settingInputRow(WorkLanguage.text(R.string.wh_text_214), dp(150)); snoozeRow.addView(snoozeMinutesButton, compactInputParams(dp(150))); alarmBehaviorSection.addView(snoozeRow);

        snoozeMaxButton = optionButton();
        snoozeMaxButton.setOnClickListener(v -> chooseIntOption(WorkLanguage.text(R.string.wh_text_216), snoozeMaxButton,
                new String[]{WorkLanguage.text(R.string.wh_text_217),WorkLanguage.text(R.string.wh_text_218),WorkLanguage.text(R.string.wh_text_219),WorkLanguage.text(R.string.wh_text_220),WorkLanguage.text(R.string.wh_text_221)}, new int[]{1,2,3,5,99}, WorkAlarmOptions.SNOOZE_MAX_KEY));
        LinearLayout snoozeMaxRow = settingInputRow(WorkLanguage.text(R.string.wh_text_216), dp(150)); snoozeMaxRow.addView(snoozeMaxButton, compactInputParams(dp(150))); alarmBehaviorSection.addView(snoozeMaxRow);

        alarmKeyActionButton = optionButton();
        alarmKeyActionButton.setOnClickListener(v -> chooseOption(WorkLanguage.text(R.string.wh_text_222), alarmKeyActionButton,
                new String[]{WorkLanguage.text(R.string.wh_text_223),WorkLanguage.text(R.string.wh_text_077),WorkLanguage.text(R.string.wh_text_224)}, new String[]{"snooze","stop","volume"}));
        LinearLayout keyRow = settingInputRow(WorkLanguage.text(R.string.wh_text_225), dp(180)); keyRow.addView(alarmKeyActionButton, compactInputParams(dp(180))); alarmBehaviorSection.addView(keyRow);

        alarmBackActionButton = optionButton();
        alarmBackActionButton.setOnClickListener(v -> chooseOption(WorkLanguage.text(R.string.wh_text_226), alarmBackActionButton,
                new String[]{WorkLanguage.text(R.string.wh_text_223),WorkLanguage.text(R.string.wh_text_077),WorkLanguage.text(R.string.wh_text_227)}, new String[]{"snooze","stop","none"}));
        LinearLayout backRow = settingInputRow(WorkLanguage.text(R.string.wh_text_228), dp(150)); backRow.addView(alarmBackActionButton, compactInputParams(dp(150))); alarmBehaviorSection.addView(backRow);

        Button testAlarm = actionRow(WorkLanguage.text(R.string.wh_text_229));
        LinearLayout.LayoutParams testParams = new LinearLayout.LayoutParams(-1, dp(UI_ROW_DP));
        testParams.topMargin = dp(8);
        alarmBehaviorSection.addView(testAlarm, testParams);
        testAlarm.setOnClickListener(v -> testAlarmNow());

        TextView permissionState = text(WorkLanguage.text(R.string.wh_text_230), 12, false);
        permissionState.setPadding(0,dp(8),0,0); alarmBehaviorSection.addView(permissionState);

        LinearLayout dailyHoursRow = settingInputRow(WorkLanguage.text(R.string.wh_text_231), dp(126));
        previewText = text("", 16, true);
        previewText.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        dailyHoursRow.addView(previewText, compactInputParams(dp(126)));
        alarmSection.addView(dailyHoursRow);
        TextWatcher hoursWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { updatePreview(false); }
            @Override public void afterTextChanged(Editable s) { }
        };
        startInput.addTextChangedListener(hoursWatcher);
        endInput.addTextChangedListener(hoursWatcher);
        breakInput.addTextChangedListener(hoursWatcher);

        LinearLayout restHolidaySection = createCollapsibleSection(root, WorkLanguage.text(R.string.wh_text_232), true);
        LinearLayout holidaySection = restHolidaySection;
        TextView holidayTitle = text(WorkLanguage.text(R.string.wh_text_125), UI_SECTION_TITLE_SP, true);
        holidayTitle.setPadding(0, 0, 0, dp(6));
        holidaySection.addView(holidayTitle);
        TextView holidayInfo = text(WorkLanguage.text(R.string.wh_text_233), UI_BODY_SP, false);
        holidayInfo.setPadding(0, 0, 0, dp(8));
        holidaySection.addView(holidayInfo);
        holidayRegionButton = new Button(this);
        UiStyle.button(this, holidayRegionButton, false);
        holidayRegionButton.setOnClickListener(v -> chooseHolidayRegion());
        holidaySection.addView(holidayRegionButton, new LinearLayout.LayoutParams(-1, dp(UI_ACTION_DP)));

        LinearLayout holidayPayRow = settingInputRow(WorkLanguage.text(R.string.wh_text_234), dp(52));
        publicHolidayPaidCheck = new CheckBox(this);
        publicHolidayPaidCheck.setText("");
        publicHolidayPaidCheck.setGravity(Gravity.CENTER);
        publicHolidayPaidCheck.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (loadingSettings) return;
            prefs.edit().putBoolean(HolidayCalendar.PAID_KEY, isChecked).apply();
        });
        holidayPayRow.addView(publicHolidayPaidCheck, compactInputParams(dp(52)));
        holidaySection.addView(holidayPayRow);

        TextView holidayHistoryTitle = text(WorkLanguage.text(R.string.wh_text_235), 14, true);
        holidayHistoryTitle.setPadding(0, dp(10), 0, dp(5));
        holidaySection.addView(holidayHistoryTitle);
        holidayHistoryContainer = new LinearLayout(this);
        holidayHistoryContainer.setOrientation(LinearLayout.VERTICAL);
        holidaySection.addView(holidayHistoryContainer);

        LinearLayout restSection = restHolidaySection;
        TextView restTitle = text(WorkLanguage.text(R.string.wh_text_236), UI_SECTION_TITLE_SP, true);
        restTitle.setPadding(0, dp(20), 0, dp(6));
        restSection.addView(restTitle);
        TextView restRuleInfo = text(WorkLanguage.text(R.string.wh_text_237), UI_BODY_SP, false);
        restRuleInfo.setPadding(0, 0, 0, dp(8));
        restSection.addView(restRuleInfo);

        weeklyRestModeButton = optionButton();
        weeklyRestModeButton.setOnClickListener(v -> chooseRestRuleMode());
        LinearLayout restModeRow = settingInputRow(WorkLanguage.text(R.string.wh_text_238), dp(190));
        restModeRow.addView(weeklyRestModeButton, compactInputParams(dp(190)));
        restSection.addView(restModeRow);
        monthlyRestModeButton = null;

        weeklyRestGroup = new LinearLayout(this);
        weeklyRestGroup.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams wrgp = new LinearLayout.LayoutParams(-1, -2);
        wrgp.topMargin = dp(12);
        restSection.addView(weeklyRestGroup, wrgp);
        TextView weeklyInfo = text(WorkLanguage.text(R.string.wh_text_239), UI_BODY_SP, false);
        weeklyInfo.setPadding(0, 0, 0, dp(8));
        weeklyRestGroup.addView(weeklyInfo);
        String[] names = {WorkLanguage.text(R.string.wh_text_240), WorkLanguage.text(R.string.wh_text_241), WorkLanguage.text(R.string.wh_text_242), WorkLanguage.text(R.string.wh_text_243), WorkLanguage.text(R.string.wh_text_244), WorkLanguage.text(R.string.wh_text_245), WorkLanguage.text(R.string.wh_text_246)};
        LinearLayout restRow1 = new LinearLayout(this);
        restRow1.setOrientation(LinearLayout.HORIZONTAL);
        weeklyRestGroup.addView(restRow1);
        LinearLayout restRow2 = new LinearLayout(this);
        restRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams restRow2Params = new LinearLayout.LayoutParams(-1, -2);
        restRow2Params.topMargin = dp(8);
        weeklyRestGroup.addView(restRow2, restRow2Params);
        for (int i = 0; i < 7; i++) {
            Button day = new Button(this);
            day.setText(names[i]); day.setTextSize(14); day.setAllCaps(false); day.setMinHeight(0); day.setMinWidth(0); day.setPadding(dp(6),0,dp(6),0);
            day.setOnClickListener(v -> {
                day.setSelected(!day.isSelected());
                updateRestDayButtonStyle(day);
                if (!loadingSettings) persistSettings(false, false);
            });
            restDayButtons[i] = day;
            LinearLayout target = i < 4 ? restRow1 : restRow2;
            LinearLayout.LayoutParams dayParams = new LinearLayout.LayoutParams(0, dp(44), 1f);
            if ((i < 4 && i > 0) || (i >= 4 && i > 4)) dayParams.leftMargin = dp(8);
            target.addView(day, dayParams);
            updateRestDayButtonStyle(day);
        }

        monthlyRestGroup = new LinearLayout(this);
        monthlyRestGroup.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mrgp = new LinearLayout.LayoutParams(-1, -2);
        mrgp.topMargin = dp(12);
        restSection.addView(monthlyRestGroup, mrgp);
        TextView monthlyInfo = text(WorkLanguage.text(R.string.wh_text_247), UI_BODY_SP, false);
        monthlyInfo.setPadding(0, 0, 0, dp(8));
        monthlyRestGroup.addView(monthlyInfo);
        monthlyRestInput = input("", InputType.TYPE_CLASS_TEXT);
        monthlyRestInput.setVisibility(android.view.View.GONE);
        monthlyRestGroup.addView(monthlyRestInput);

        LinearLayout monthNav = new LinearLayout(this);
        monthNav.setOrientation(LinearLayout.HORIZONTAL); monthNav.setGravity(Gravity.CENTER_VERTICAL);
        monthlyRestGroup.addView(monthNav, new LinearLayout.LayoutParams(-1, dp(54)));
        Button prevRestMonth = new Button(this); prevRestMonth.setText("‹"); prevRestMonth.setTextSize(24); UiStyle.navButton(this, prevRestMonth);
        prevRestMonth.setOnClickListener(v -> { displayedRestMonth = displayedRestMonth.minusMonths(1); rebuildMonthlyRestCalendar(); });
        monthNav.addView(prevRestMonth, new LinearLayout.LayoutParams(dp(58), dp(48)));
        monthlyRestMonthTitle = text("", 18, true); monthlyRestMonthTitle.setGravity(Gravity.CENTER);
        monthNav.addView(monthlyRestMonthTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        Button nextRestMonth = new Button(this); nextRestMonth.setText("›"); nextRestMonth.setTextSize(24); UiStyle.navButton(this, nextRestMonth);
        nextRestMonth.setOnClickListener(v -> { displayedRestMonth = displayedRestMonth.plusMonths(1); rebuildMonthlyRestCalendar(); });
        monthNav.addView(nextRestMonth, new LinearLayout.LayoutParams(dp(58), dp(48)));

        monthlyRestCalendarGrid = new GridLayout(this);
        monthlyRestCalendarGrid.setColumnCount(7); monthlyRestCalendarGrid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
        monthlyRestGroup.addView(monthlyRestCalendarGrid);
        monthlyRestButton = new Button(this); monthlyRestButton.setVisibility(android.view.View.GONE); monthlyRestGroup.addView(monthlyRestButton);

        LinearLayout wageSection = createCollapsibleSection(root, WorkLanguage.text(R.string.wh_text_248), false);
        TextView wageInfo = text(WorkLanguage.text(R.string.wh_text_249), UI_BODY_SP, false);
        wageInfo.setPadding(0, 0, 0, dp(10));
        wageSection.addView(wageInfo);

        LinearLayout currentWageCard = new LinearLayout(this);
        currentWageCard.setOrientation(LinearLayout.VERTICAL);
        currentWageCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        currentWageCard.setBackground(UiStyle.roundRect(this, UiStyle.CARD_BG, 16, UiStyle.BORDER, 1));
        currentWageCard.addView(text(WorkLanguage.text(R.string.wh_text_250), UI_BODY_SP, false));
        currentWageText = text(WorkLanguage.text(R.string.wh_text_251), 20, true);
        currentWageText.setPadding(0, dp(4), 0, dp(2));
        currentWageCard.addView(currentWageText);
        TextView currentHint = text(WorkLanguage.text(R.string.wh_text_252), 12, false);
        currentWageCard.addView(currentHint);
        wageSection.addView(currentWageCard);

        Button addWageChange = actionRow(WorkLanguage.text(R.string.wh_text_253));
        LinearLayout.LayoutParams addWageParams = new LinearLayout.LayoutParams(-1, dp(UI_ROW_DP));
        addWageParams.topMargin = dp(8);
        wageSection.addView(addWageChange, addWageParams);
        addWageChange.setOnClickListener(v -> showAddWageChangeDialog());

        TextView historyTitle = text(WorkLanguage.text(R.string.wh_text_254), 15, true);
        historyTitle.setPadding(0, dp(14), 0, dp(6));
        wageSection.addView(historyTitle);
        wageHistoryContainer = new LinearLayout(this);
        wageHistoryContainer.setOrientation(LinearLayout.VERTICAL);
        wageSection.addView(wageHistoryContainer);

        LinearLayout backupSection = createCollapsibleSection(root, WorkLanguage.text(R.string.wh_text_255), false);
        TextView backupInfo = text(WorkLanguage.text(R.string.wh_text_256), UI_BODY_SP, false);
        backupInfo.setPadding(0, 0, 0, dp(8));
        backupSection.addView(backupInfo);

        Button export = actionRow(WorkLanguage.text(R.string.wh_text_257));
        export.setOnClickListener(v -> exportBackup());
        backupSection.addView(export, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(UI_ROW_DP)));

        Button importButton = actionRow(WorkLanguage.text(R.string.wh_text_258));
        LinearLayout.LayoutParams importParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(UI_ROW_DP));
        importParams.topMargin = dp(6);
        backupSection.addView(importButton, importParams);
        importButton.setOnClickListener(v -> importBackup());

        TextView warning = text(WorkLanguage.text(R.string.wh_text_259), 13, true);
        warning.setPadding(0, dp(8), 0, 0);
        backupSection.addView(warning);

        return scroll;
    }

    private void confirmClearWorkStartDate() {
        if (workStartDate == null) {
            Toast.makeText(this, WorkLanguage.text(R.string.wh_text_260), Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(WorkLanguage.text(R.string.wh_text_261))
                .setMessage(WorkLanguage.text(R.string.wh_text_262))
                .setNegativeButton(WorkLanguage.text(R.string.wh_text_024), null)
                .setPositiveButton(WorkLanguage.text(R.string.wh_text_263), (dialog, which) -> {
                    workStartDate = null;
                    updateWorkStartDateButton();
                    persistSettings(false, false);
                    Toast.makeText(this, WorkLanguage.text(R.string.wh_text_264), Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void exportBackup() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        intent.putExtra(Intent.EXTRA_TITLE, "WorkHoursApp-backup-" + date + ".json");
        startActivityForResult(intent, REQUEST_EXPORT);
    }

    private void importBackup() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        startActivityForResult(intent, REQUEST_IMPORT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        if (requestCode == REQUEST_RINGTONE) {
            Uri picked = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            prefs.edit().putString(WorkAlarmOptions.RINGTONE_URI_KEY, picked == null ? "" : picked.toString()).apply();
            updateRingtoneButton();
            return;
        }
        if (data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQUEST_EXPORT) writeBackup(uri);
        else if (requestCode == REQUEST_IMPORT) readBackupForImport(uri);
    }

    private void writeBackup(Uri uri) {
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new IllegalStateException(WorkLanguage.text(R.string.wh_text_265));
            JSONObject backup = createBackupJson();
            out.write(backup.toString(2).getBytes(StandardCharsets.UTF_8));
            out.flush();
            Toast.makeText(this, WorkLanguage.text(R.string.wh_text_266), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, WorkLanguage.text(R.string.wh_text_267) + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private JSONObject createBackupJson() throws JSONException {
        JSONObject root = new JSONObject();
        root.put("app", "WorkHoursApp");
        root.put("formatVersion", BACKUP_FORMAT_VERSION);
        root.put("exportedAt", LocalDateTime.now().toString());

        JSONObject values = new JSONObject();
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
            Object value = entry.getValue();
            JSONObject item = new JSONObject();
            if (value instanceof String) {
                item.put("type", "string");
                item.put("value", value);
            } else if (value instanceof Boolean) {
                item.put("type", "boolean");
                item.put("value", value);
            } else if (value instanceof Integer) {
                item.put("type", "int");
                item.put("value", value);
            } else if (value instanceof Long) {
                item.put("type", "long");
                item.put("value", value);
            } else if (value instanceof Float) {
                item.put("type", "float");
                item.put("value", ((Float) value).doubleValue());
            } else if (value instanceof Set) {
                item.put("type", "stringSet");
                JSONArray array = new JSONArray();
                for (Object element : (Set<?>) value) array.put(String.valueOf(element));
                item.put("value", array);
            } else {
                continue;
            }
            values.put(entry.getKey(), item);
        }
        root.put("data", values);
        return root;
    }

    private void readBackupForImport(Uri uri) {
        try {
            String json = readText(uri);
            JSONObject backup = new JSONObject(json);
            validateBackup(backup);
            JSONObject values = backup.getJSONObject("data");
            int count = values.length();
            String exportedAt = backup.optString("exportedAt", WorkLanguage.text(R.string.wh_text_268));

            new AlertDialog.Builder(this)
                    .setTitle(WorkLanguage.text(R.string.wh_text_269))
                    .setMessage(WorkLanguage.text(R.string.wh_text_270) + exportedAt
                            + WorkLanguage.text(R.string.wh_text_271) + count
                            + WorkLanguage.text(R.string.wh_text_272))
                    .setNegativeButton(WorkLanguage.text(R.string.wh_text_024), null)
                    .setPositiveButton(WorkLanguage.text(R.string.wh_text_273), (dialog, which) -> applyBackup(values))
                    .show();
        } catch (Exception e) {
            Toast.makeText(this, WorkLanguage.text(R.string.wh_text_274) + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String readText(Uri uri) throws Exception {
        StringBuilder builder = new StringBuilder();
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IllegalStateException(WorkLanguage.text(R.string.wh_text_275));
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append('\n');
                if (builder.length() > 5 * 1024 * 1024) {
                    throw new IllegalArgumentException(WorkLanguage.text(R.string.wh_text_276));
                }
            }
        }
        return builder.toString();
    }

    private void validateBackup(JSONObject backup) throws JSONException {
        if (!"WorkHoursApp".equals(backup.optString("app"))) {
            throw new JSONException(WorkLanguage.text(R.string.wh_text_277));
        }
        int version = backup.optInt("formatVersion", -1);
        if (version < 1 || version > BACKUP_FORMAT_VERSION) {
            throw new JSONException(WorkLanguage.text(R.string.wh_text_278) + version);
        }
        if (!backup.has("data") || !(backup.get("data") instanceof JSONObject)) {
            throw new JSONException(WorkLanguage.text(R.string.wh_text_279));
        }

        JSONObject data = backup.getJSONObject("data");
        java.util.Iterator<String> keys = data.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            JSONObject item = data.getJSONObject(key);
            String type = item.getString("type");
            if (!item.has("value")) throw new JSONException(WorkLanguage.text(R.string.wh_text_280) + key);
            switch (type) {
                case "string": item.getString("value"); break;
                case "boolean": item.getBoolean("value"); break;
                case "int": item.getInt("value"); break;
                case "long": item.getLong("value"); break;
                case "float": item.getDouble("value"); break;
                case "stringSet": item.getJSONArray("value"); break;
                default: throw new JSONException(WorkLanguage.text(R.string.wh_text_281) + type);
            }
        }
    }

    private void applyBackup(JSONObject values) {
        try {
            SharedPreferences.Editor editor = prefs.edit().clear();
            java.util.Iterator<String> keys = values.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                JSONObject item = values.getJSONObject(key);
                String type = item.getString("type");
                switch (type) {
                    case "string":
                        editor.putString(key, item.getString("value"));
                        break;
                    case "boolean":
                        editor.putBoolean(key, item.getBoolean("value"));
                        break;
                    case "int":
                        editor.putInt(key, item.getInt("value"));
                        break;
                    case "long":
                        editor.putLong(key, item.getLong("value"));
                        break;
                    case "float":
                        editor.putFloat(key, (float) item.getDouble("value"));
                        break;
                    case "stringSet":
                        JSONArray array = item.getJSONArray("value");
                        Set<String> set = new LinkedHashSet<>();
                        for (int i = 0; i < array.length(); i++) set.add(array.getString(i));
                        editor.putStringSet(key, set);
                        break;
                }
            }
            if (!editor.commit()) throw new IllegalStateException(WorkLanguage.text(R.string.wh_text_282));
            loadSettings();
            Toast.makeText(this, WorkLanguage.text(R.string.wh_text_283), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, WorkLanguage.text(R.string.wh_text_284) + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private boolean isPublicHolidayPaidSetting() {
        if (prefs.contains(HolidayCalendar.PAID_KEY)) {
            return prefs.getBoolean(HolidayCalendar.PAID_KEY, false);
        }
        JSONObject current = findWageRule(LocalDate.now(), readWageHistory());
        if (current != null) return "monthly".equals(current.optString("mode", "hourly"));
        return "monthly".equals(prefs.getString(WAGE_MODE_KEY, "hourly"));
    }

    private JSONArray readHolidayHistory() {
        String raw = prefs.getString(HolidayCalendar.HISTORY_KEY, "");
        if (raw == null || raw.trim().isEmpty()) return new JSONArray();
        try { return new JSONArray(raw); }
        catch (Exception e) { return new JSONArray(); }
    }

    private void ensureHolidayHistoryMigrated() {
        JSONArray existing = readHolidayHistory();
        if (existing.length() > 0) return;
        String region = prefs.getString(HolidayCalendar.REGION_KEY, HolidayCalendar.DEFAULT_REGION);
        if (region == null) region = HolidayCalendar.DEFAULT_REGION;
        String start = prefs.getString(WORK_START_DATE_KEY, "");
        if (start == null || start.isEmpty()) start = "1970-01-01";
        try {
            JSONArray arr = new JSONArray();
            JSONObject item = new JSONObject();
            item.put("effectiveDate", start);
            item.put("region", region);
            arr.put(item);
            prefs.edit().putString(HolidayCalendar.HISTORY_KEY, arr.toString()).apply();
        } catch (Exception ignored) { }
    }

    private void chooseHolidayRegion() {
        String[] regions = HolidayCalendar.regions();
        String[] labels = HolidayCalendar.labels();
        String current = HolidayCalendar.regionForDate(prefs, LocalDate.now());
        int selected = 0;
        for (int i=0;i<regions.length;i++) if (regions[i].equals(current)) { selected=i; break; }
        final int[] choice = {selected};
        new AlertDialog.Builder(this)
                .setTitle(WorkLanguage.text(R.string.wh_text_285))
                .setSingleChoiceItems(labels, selected, (dialog, which) -> choice[0] = which)
                .setNegativeButton(WorkLanguage.text(R.string.wh_text_024), null)
                .setPositiveButton(WorkLanguage.text(R.string.wh_text_286), (dialog, which) -> chooseHolidayEffectiveDate(regions[choice[0]]))
                .show();
    }

    private void chooseHolidayEffectiveDate(String region) {
        LocalDate initial = LocalDate.now();
        DatePickerDialog picker = new DatePickerDialog(this, (view, y, m, d) -> {
            LocalDate effective = LocalDate.of(y, m + 1, d);
            saveHolidayRule(effective, region);
        }, initial.getYear(), initial.getMonthValue()-1, initial.getDayOfMonth());
        LocalDate ws = getSavedWorkStartDate();
        if (ws != null) picker.getDatePicker().setMinDate(ws.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
        picker.setTitle(WorkLanguage.text(R.string.wh_text_287));
        picker.show();
    }

    private void saveHolidayRule(LocalDate effective, String region) {
        JSONArray arr = readHolidayHistory();
        JSONArray out = new JSONArray();
        for (int i=0;i<arr.length();i++) {
            JSONObject old = arr.optJSONObject(i);
            if (old == null || effective.toString().equals(old.optString("effectiveDate", ""))) continue;
            out.put(old);
        }
        try {
            JSONObject item = new JSONObject();
            item.put("effectiveDate", effective.toString());
            item.put("region", region);
            out.put(item);
        } catch (Exception e) { return; }
        prefs.edit().putString(HolidayCalendar.HISTORY_KEY, out.toString()).putString(HolidayCalendar.REGION_KEY, region).apply();
        holidayRegion = HolidayCalendar.regionForDate(prefs, LocalDate.now());
        updateHolidayRegionButton();
        refreshHolidayHistoryUi();
        WorkAlarmManager.forceSync(this);
        Toast.makeText(this, WorkLanguage.text(R.string.wh_text_288) + effective + WorkLanguage.text(R.string.wh_text_289), Toast.LENGTH_LONG).show();
    }

    private void refreshHolidayHistoryUi() {
        if (holidayHistoryContainer == null) return;
        ensureHolidayHistoryMigrated();
        JSONArray arr = readHolidayHistory();
        java.util.ArrayList<JSONObject> rows = new java.util.ArrayList<>();
        for (int i=0;i<arr.length();i++) { JSONObject o=arr.optJSONObject(i); if(o!=null) rows.add(o); }
        rows.sort((a,b)->b.optString("effectiveDate","").compareTo(a.optString("effectiveDate","")));
        holidayHistoryContainer.removeAllViews();
        for (JSONObject item: rows) {
            String date=item.optString("effectiveDate","");
            String region=item.optString("region",HolidayCalendar.DEFAULT_REGION);
            LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(11),dp(8),dp(8),dp(8)); row.setBackground(UiStyle.roundRect(this,UiStyle.CARD_BG,12,UiStyle.BORDER,1));
            LinearLayout info=new LinearLayout(this); info.setOrientation(LinearLayout.VERTICAL);
            info.addView(text(HolidayCalendar.label(region),14,true));
            info.addView(text(date+WorkLanguage.text(R.string.wh_text_289),12,false));
            row.addView(info,new LinearLayout.LayoutParams(0,-2,1f));
            Button del=new Button(this); del.setText(WorkLanguage.text(R.string.wh_text_290)); del.setTextSize(12); UiStyle.button(this,del,false);
            del.setOnClickListener(v->confirmDeleteHolidayRule(date));
            row.addView(del,new LinearLayout.LayoutParams(dp(70),dp(40)));
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2); rp.bottomMargin=dp(6); holidayHistoryContainer.addView(row,rp);
        }
    }

    private void confirmDeleteHolidayRule(String date) {
        JSONArray arr=readHolidayHistory();
        if(arr.length()<=1){Toast.makeText(this,WorkLanguage.text(R.string.wh_text_291),Toast.LENGTH_SHORT).show();return;}
        new AlertDialog.Builder(this).setTitle(WorkLanguage.text(R.string.wh_text_292)).setMessage(date+WorkLanguage.text(R.string.wh_text_293))
                .setNegativeButton(WorkLanguage.text(R.string.wh_text_024),null).setPositiveButton(WorkLanguage.text(R.string.wh_text_290),(d,w)->{
                    JSONArray out=new JSONArray();
                    for(int i=0;i<arr.length();i++){JSONObject o=arr.optJSONObject(i);if(o!=null&&!date.equals(o.optString("effectiveDate","")))out.put(o);}
                    prefs.edit().putString(HolidayCalendar.HISTORY_KEY,out.toString()).apply();
                    holidayRegion=HolidayCalendar.regionForDate(prefs,LocalDate.now()); updateHolidayRegionButton(); refreshHolidayHistoryUi(); WorkAlarmManager.forceSync(this);
                }).show();
    }

    private void updateHolidayRegionButton() {
        if (holidayRegionButton != null) holidayRegionButton.setText(WorkLanguage.text(R.string.wh_text_294) + HolidayCalendar.label(HolidayCalendar.regionForDate(prefs, LocalDate.now())) + "  ›");
    }

    private void setRestRuleMode(String mode) {
        restRuleMode = "monthly".equals(mode) ? "monthly" : "weekly";
        boolean monthly = "monthly".equals(restRuleMode);
        if (weeklyRestGroup != null) weeklyRestGroup.setVisibility(monthly ? android.view.View.GONE : android.view.View.VISIBLE);
        if (monthlyRestGroup != null) monthlyRestGroup.setVisibility(monthly ? android.view.View.VISIBLE : android.view.View.GONE);
        if (weeklyRestModeButton != null) {
            weeklyRestModeButton.setTag(restRuleMode);
            weeklyRestModeButton.setText((monthly ? WorkLanguage.text(R.string.wh_text_295) : WorkLanguage.text(R.string.wh_text_296)) + "  ›");
        }
        if (monthly && monthlyRestCalendarGrid != null) rebuildMonthlyRestCalendar();
        if (!loadingSettings) persistSettings(false, false);
    }

    private void updateRestModeButtonStyle(Button button, boolean selected) {
        button.setTextColor(selected ? android.graphics.Color.WHITE : UiStyle.TEXT);
        button.setBackground(UiStyle.roundRect(this, selected ? UiStyle.PRIMARY : UiStyle.CARD_BG, 14, selected ? UiStyle.PRIMARY : UiStyle.BORDER, 1));
    }

    private Set<Integer> selectedMonthlyRestDays() {
        Set<Integer> out = new LinkedHashSet<>();
        if (monthlyRestInput == null) return out;
        String raw = monthlyRestInput.getText().toString().trim();
        if (raw.isEmpty()) return out;
        for (String part : raw.replace('，', ',').split(",")) {
            try { int d = Integer.parseInt(part.trim()); if (d >= 1 && d <= 31) out.add(d); } catch (Exception ignored) { }
        }
        return out;
    }

    private void writeSelectedMonthlyRestDays(Set<Integer> days) {
        StringBuilder out = new StringBuilder();
        for (int d = 1; d <= 31; d++) if (days.contains(d)) { if (out.length() > 0) out.append(", "); out.append(d); }
        monthlyRestInput.setText(out.toString());
        updateMonthlyRestButton();
        if (!loadingSettings) persistSettings(false, false);
    }

    private void rebuildMonthlyRestCalendar() {
        if (monthlyRestCalendarGrid == null || displayedRestMonth == null) return;
        monthlyRestCalendarGrid.removeAllViews();
        monthlyRestMonthTitle.setText(WorkLanguage.month(displayedRestMonth));
        String[] heads = {WorkLanguage.text(R.string.wh_text_091),WorkLanguage.text(R.string.wh_text_092),WorkLanguage.text(R.string.wh_text_093),WorkLanguage.text(R.string.wh_text_094),WorkLanguage.text(R.string.wh_text_095),WorkLanguage.text(R.string.wh_text_096),WorkLanguage.text(R.string.wh_text_097)};
        for (int i=0;i<7;i++) {
            TextView h=text(heads[i],13,true); h.setGravity(Gravity.CENTER);
            if (i>=5) h.setTextColor(UiStyle.WEEKEND_TEXT);
            GridLayout.LayoutParams hp=new GridLayout.LayoutParams(); hp.width=0; hp.height=dp(34); hp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);
            monthlyRestCalendarGrid.addView(h,hp);
        }
        int leading=displayedRestMonth.atDay(1).getDayOfWeek().getValue()-1;
        Set<Integer> selected=selectedMonthlyRestDays();
        int cells=((leading+displayedRestMonth.lengthOfMonth()+6)/7)*7;
        for(int i=0;i<cells;i++) {
            int day=i-leading+1;
            if(day<1||day>displayedRestMonth.lengthOfMonth()) {
                TextView blank=text("",13,false); GridLayout.LayoutParams bp=new GridLayout.LayoutParams(); bp.width=0; bp.height=dp(46); bp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f); monthlyRestCalendarGrid.addView(blank,bp); continue;
            }
            java.time.LocalDate date=displayedRestMonth.atDay(day);
            boolean weekend=date.getDayOfWeek()==java.time.DayOfWeek.SATURDAY||date.getDayOfWeek()==java.time.DayOfWeek.SUNDAY;
            Button b=new Button(this); b.setText(String.valueOf(day)); b.setTextSize(13); b.setAllCaps(false); b.setMinWidth(0); b.setMinHeight(0); b.setPadding(0,0,0,0);
            boolean sel=selected.contains(day);
            b.setTextColor(sel ? android.graphics.Color.WHITE : (weekend ? UiStyle.WEEKEND_TEXT : UiStyle.TEXT));
            b.setBackground(UiStyle.roundRect(this, sel ? UiStyle.PRIMARY : (weekend ? UiStyle.CAL_WEEKEND_BG : UiStyle.CARD_BG), 10, sel ? UiStyle.PRIMARY : UiStyle.BORDER, 1));
            b.setOnClickListener(v -> { Set<Integer> cur=selectedMonthlyRestDays(); if(cur.contains(day))cur.remove(day);else cur.add(day); writeSelectedMonthlyRestDays(cur); rebuildMonthlyRestCalendar(); });
            GridLayout.LayoutParams gp=new GridLayout.LayoutParams(); gp.width=0; gp.height=dp(46); gp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f); gp.setMargins(dp(2),dp(2),dp(2),dp(2));
            monthlyRestCalendarGrid.addView(b,gp);
        }
    }

    private void updateRestDayButtonStyle(Button button) {
        boolean rest = button.isSelected();
        button.setTextColor(rest ? android.graphics.Color.WHITE : UiStyle.TEXT);
        button.setBackground(UiStyle.roundRect(this,
                rest ? UiStyle.PRIMARY : UiStyle.CARD_BG,
                14, rest ? UiStyle.PRIMARY : UiStyle.BORDER, 1));
    }

    private void updateMonthlyRestButton() {
        if (monthlyRestButton == null || monthlyRestInput == null) return;
        String raw = monthlyRestInput.getText().toString().trim();
        monthlyRestButton.setText(raw.isEmpty() ? WorkLanguage.text(R.string.wh_text_297) : WorkLanguage.text(R.string.wh_text_298) + raw);
    }

    private void showMonthlyRestPicker() {
        final boolean[] selected = new boolean[32];
        String raw = monthlyRestInput.getText().toString().trim();
        if (!raw.isEmpty()) {
            for (String part : raw.replace('，', ',').split(",")) {
                try { int d = Integer.parseInt(part.trim()); if (d >= 1 && d <= 31) selected[d] = true; }
                catch (Exception ignored) { }
            }
        }
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(7);
        grid.setPadding(dp(12), dp(8), dp(12), dp(8));
        Button[] buttons = new Button[32];
        for (int d = 1; d <= 31; d++) {
            final int day = d;
            Button b = new Button(this);
            buttons[d] = b;
            b.setText(String.valueOf(d));
            b.setTextSize(UI_VALUE_SP);
            b.setMinWidth(0); b.setMinHeight(0); b.setPadding(0,0,0,0);
            Runnable paint = () -> {
                b.setTextColor(selected[day] ? android.graphics.Color.WHITE : UiStyle.TEXT);
                b.setBackground(UiStyle.roundRect(this, selected[day] ? UiStyle.PRIMARY : UiStyle.CARD_BG,
                        12, selected[day] ? UiStyle.PRIMARY : UiStyle.BORDER, 1));
            };
            b.setOnClickListener(v -> { selected[day] = !selected[day]; paint.run(); });
            paint.run();
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = 0; gp.height = dp(44); gp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            gp.setMargins(dp(3), dp(3), dp(3), dp(3));
            grid.addView(b, gp);
        }
        new AlertDialog.Builder(this)
                .setTitle(WorkLanguage.text(R.string.wh_text_295))
                .setView(grid)
                .setNegativeButton(WorkLanguage.text(R.string.wh_text_024), null)
                .setNeutralButton(WorkLanguage.text(R.string.wh_text_299), (d,w) -> { monthlyRestInput.setText(""); updateMonthlyRestButton(); })
                .setPositiveButton(WorkLanguage.text(R.string.wh_text_025), (d,w) -> {
                    StringBuilder out = new StringBuilder();
                    for (int i=1;i<=31;i++) if (selected[i]) { if (out.length()>0) out.append(", "); out.append(i); }
                    monthlyRestInput.setText(out.toString());
                    updateMonthlyRestButton();
                }).show();
    }

    private Button optionButton() {
        Button b=new Button(this);
        UiStyle.button(this,b,false);
        b.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        b.setTextSize(UI_VALUE_SP);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(8),0,dp(10),0);
        return b;
    }

    private Button actionRow(String label) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(label + "  ›");
        b.setTextSize(UI_LABEL_SP);
        b.setTextColor(UiStyle.TEXT);
        b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(14), 0, dp(12), 0);
        b.setBackground(UiStyle.roundRect(this, UiStyle.CARD_BG, 12, UiStyle.BORDER, 1));
        return b;
    }

    private void chooseAlarmRingtone() {
        Intent i=new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM);
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
        String saved=prefs.getString(WorkAlarmOptions.RINGTONE_URI_KEY,"");
        Uri existing=saved==null||saved.isEmpty()?RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM):Uri.parse(saved);
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,existing);
        startActivityForResult(i,REQUEST_RINGTONE);
    }

    private void updateRingtoneButton() {
        if(alarmRingtoneButton==null)return;
        String saved=prefs.getString(WorkAlarmOptions.RINGTONE_URI_KEY,"");
        Uri uri=saved==null||saved.isEmpty()?RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM):Uri.parse(saved);
        try { android.media.Ringtone r=RingtoneManager.getRingtone(this,uri); String title=r==null?WorkLanguage.text(R.string.wh_text_300):r.getTitle(this); alarmRingtoneButton.setText(title + "  ›"); }
        catch(Exception e){alarmRingtoneButton.setText(WorkLanguage.text(R.string.wh_text_301));}
    }

    private void showCompactSingleChoice(String title, String[] labels, int checked, android.content.DialogInterface.OnClickListener listener) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(8), dp(2), dp(8), dp(4));
        final AlertDialog[] holder = new AlertDialog[1];
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            RadioButton item = new RadioButton(this);
            item.setText(labels[i]);
            item.setTextSize(UI_LABEL_SP);
            item.setTextColor(UiStyle.TEXT);
            item.setChecked(i == checked);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(8), 0, dp(8), 0);
            item.setMinHeight(0);
            item.setMinimumHeight(0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(40));
            box.addView(item, lp);
            item.setOnClickListener(v -> {
                if (holder[0] != null) {
                    listener.onClick(holder[0], index);
                }
            });
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(box)
                .setNegativeButton(WorkLanguage.text(R.string.wh_text_024), null)
                .create();
        holder[0] = dialog;
        dialog.show();
    }

    private void chooseOption(String title, Button button, String[] labels, String[] values) {
        String current = button.getTag() == null ? "" : String.valueOf(button.getTag());
        int checked = 0; for (int i=0;i<values.length;i++) if (values[i].equals(current)) { checked=i; break; }
        showCompactSingleChoice(title, labels, checked, (d,w)->{
            d.dismiss();
            button.setTag(values[w]); button.setText(labels[w] + "  ›");
            String key = button==vibrationPatternButton ? WorkAlarmOptions.VIBRATE_PATTERN_KEY : button==alarmKeyActionButton ? WorkAlarmOptions.KEY_ACTION_KEY : WorkAlarmOptions.BACK_ACTION_KEY;
            prefs.edit().putString(key,values[w]).apply();
        });
    }

    private void chooseIntOption(String title, Button button, String[] labels, int[] values, String key) {
        int current = button.getTag() instanceof Integer ? (Integer)button.getTag() : values[0];
        int checked = 0; for (int i=0;i<values.length;i++) if (values[i]==current) { checked=i; break; }
        showCompactSingleChoice(title, labels, checked, (d,w)->{
            d.dismiss();
            button.setTag(values[w]);button.setText(labels[w] + "  ›");prefs.edit().putInt(key,values[w]).apply();
        });
    }

    private void setOptionButton(Button button,String value,String[] labels,String[] values){
        int found=0;for(int i=0;i<values.length;i++)if(values[i].equals(value)){found=i;break;}button.setTag(values[found]);button.setText(labels[found] + "  ›");
    }
    private void setIntOptionButton(Button button,int value,String[] labels,int[] values){
        int found=0;for(int i=0;i<values.length;i++)if(values[i]==value){found=i;break;}button.setTag(values[found]);button.setText(labels[found] + "  ›");
    }

    private void testAlarmNow() {
        WorkAlarmNotification.requestPermissionIfNeeded(this);
        WorkAlarmManager.requestAlarmPermissions(this);
        Intent i=new Intent(this,WorkAlarmRingService.class).setAction(WorkAlarmRingService.ACTION_START);
        i.putExtra(WorkAlarmRingService.EXTRA_SNOOZE_COUNT,0);
        try { startForegroundService(i); Toast.makeText(this,WorkLanguage.text(R.string.wh_text_302),Toast.LENGTH_SHORT).show(); }
        catch(Exception e){ Toast.makeText(this,WorkLanguage.text(R.string.wh_text_303)+e.getMessage(),Toast.LENGTH_LONG).show(); }
    }

    private void setAppTheme(String mode) {
        if (mode.equals(AppThemeManager.mode(this))) return;
        AppThemeManager.setMode(this, mode);
        recreate();
    }

    private void refreshThemeButton() {
        if (themeModeButton == null) return;
        themeModeButton.setText(AppThemeManager.label(AppThemeManager.mode(this)) + "  ›");
    }

    private void chooseThemeMode() {
        String[] labels = {WorkLanguage.text(R.string.follow_system), WorkLanguage.text(R.string.wh_text_305), WorkLanguage.text(R.string.wh_text_306)};
        String[] values = {AppThemeManager.SYSTEM, AppThemeManager.LIGHT, AppThemeManager.DARK};
        String current = AppThemeManager.mode(this);
        int checked = AppThemeManager.LIGHT.equals(current) ? 1 : AppThemeManager.DARK.equals(current) ? 2 : 0;
        showCompactSingleChoice(WorkLanguage.text(R.string.wh_text_179), labels, checked, (dialog, which) -> {
            dialog.dismiss();
            setAppTheme(values[which]);
        });
    }

    private void chooseRestRuleMode() {
        String[] labels = {WorkLanguage.text(R.string.wh_text_296), WorkLanguage.text(R.string.wh_text_295)};
        int checked = "monthly".equals(restRuleMode) ? 1 : 0;
        showCompactSingleChoice(WorkLanguage.text(R.string.wh_text_236), labels, checked, (dialog, which) -> {
            dialog.dismiss();
            setRestRuleMode(which == 1 ? "monthly" : "weekly");
        });
    }

    private LinearLayout createCollapsibleSection(LinearLayout root, String title, boolean expanded) {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams wrapperParams = new LinearLayout.LayoutParams(-1, -2);
        wrapperParams.topMargin = dp(9);
        root.addView(wrapper, wrapperParams);

        Button header = new Button(this);
        header.setAllCaps(false);
        header.setTextSize(UI_SECTION_TITLE_SP);
        header.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), 0, dp(14), 0);
        header.setTextColor(UiStyle.PRIMARY);
        header.setBackground(UiStyle.roundRect(this, UiStyle.PRIMARY_SOFT, 16, UiStyle.BORDER, 1));
        wrapper.addView(header, new LinearLayout.LayoutParams(-1, dp(UI_PRIMARY_MENU_DP)));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(10), dp(7), dp(6), dp(5));
        wrapper.addView(content, new LinearLayout.LayoutParams(-1, -2));

        final boolean[] open = {expanded};
        Runnable paint = () -> {
            content.setVisibility(open[0] ? android.view.View.VISIBLE : android.view.View.GONE);
            header.setText((open[0] ? "▼  " : "▶  ") + title);
        };
        header.setOnClickListener(v -> { open[0] = !open[0]; paint.run(); });
        paint.run();
        return content;
    }

    private LinearLayout settingInputRow(String label, int inputWidth) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(UI_ROW_DP));
        row.setPadding(0, dp(1), 0, dp(1));
        TextView title = text(label, UI_LABEL_SP, true);
        row.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private LinearLayout.LayoutParams compactInputParams(int width) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, dp(UI_ROW_DP));
        params.leftMargin = dp(12);
        return params;
    }

    private EditText input(String hint, int type) {
        EditText view = new EditText(this);
        view.setSingleLine(true);
        view.setInputType(type);
        view.setTextSize(UI_LABEL_SP);
        view.setHint(hint);
        UiStyle.input(this, view);
        view.setPadding(dp(12), dp(4), dp(12), dp(4));
        return view;
    }

    private void loadSettings() {
        loadingSettings = true;
        startInput.setText(prefs.getString(START_TIME_KEY, "09:00"));
        endInput.setText(prefs.getString(END_TIME_KEY, "17:30"));
        breakInput.setText(String.valueOf(prefs.getInt(BREAK_MINUTES_KEY, 30)));
        monthlyRestInput.setText(prefs.getString(MONTHLY_REST_DAYS_KEY, ""));
        restRuleMode = prefs.getString(REST_RULE_MODE_KEY, "weekly");
        ensureHolidayHistoryMigrated();
        holidayRegion = HolidayCalendar.regionForDate(prefs, LocalDate.now());
        if (!"monthly".equals(restRuleMode)) restRuleMode = "weekly";
        displayedRestMonth = java.time.YearMonth.now();
        workAlarmCheck.setChecked(prefs.getBoolean(WorkAlarmManager.ENABLED_KEY, false));
        alarmFollowWorkTimeCheck.setChecked(prefs.getBoolean(WorkAlarmManager.FOLLOW_WORK_TIME_KEY, true));
        alarmTimeInput.setText(prefs.getString(WorkAlarmManager.ALARM_TIME_KEY, "07:30"));
        alarmUpdateTimeInput.setText(prefs.getString(WorkAlarmUpdateScheduler.UPDATE_TIME_KEY, "12:00"));
        alarmVibrateCheck.setChecked(prefs.getBoolean(WorkAlarmOptions.VIBRATE_KEY, WorkAlarmOptions.DEFAULT_VIBRATE));
        snoozeEnabledCheck.setChecked(prefs.getBoolean(WorkAlarmOptions.SNOOZE_ENABLED_KEY, WorkAlarmOptions.DEFAULT_SNOOZE_ENABLED));
        setOptionButton(vibrationPatternButton, prefs.getString(WorkAlarmOptions.VIBRATE_PATTERN_KEY, WorkAlarmOptions.DEFAULT_VIBRATE_PATTERN), new String[]{WorkLanguage.text(R.string.wh_text_199),WorkLanguage.text(R.string.wh_text_200),WorkLanguage.text(R.string.wh_text_201)}, new String[]{"normal","strong","pulse"});
        setIntOptionButton(fadeButton, prefs.getInt(WorkAlarmOptions.FADE_SECONDS_KEY, WorkAlarmOptions.DEFAULT_FADE_SECONDS), new String[]{WorkLanguage.text(R.string.wh_text_203),WorkLanguage.text(R.string.wh_text_204),WorkLanguage.text(R.string.wh_text_205),WorkLanguage.text(R.string.wh_text_206)}, new int[]{0,15,30,60});
        setIntOptionButton(autoStopButton, prefs.getInt(WorkAlarmOptions.AUTO_STOP_MINUTES_KEY, WorkAlarmOptions.DEFAULT_AUTO_STOP_MINUTES), new String[]{WorkLanguage.text(R.string.wh_text_208),WorkLanguage.text(R.string.wh_text_209),WorkLanguage.text(R.string.wh_text_210),WorkLanguage.text(R.string.wh_text_211),WorkLanguage.text(R.string.wh_text_212)}, new int[]{0,5,10,15,30});
        setIntOptionButton(snoozeMinutesButton, prefs.getInt(WorkAlarmOptions.SNOOZE_MINUTES_KEY, WorkAlarmOptions.DEFAULT_SNOOZE_MINUTES), new String[]{WorkLanguage.text(R.string.wh_text_209),WorkLanguage.text(R.string.wh_text_210),WorkLanguage.text(R.string.wh_text_211),WorkLanguage.text(R.string.wh_text_215)}, new int[]{5,10,15,20});
        setIntOptionButton(snoozeMaxButton, prefs.getInt(WorkAlarmOptions.SNOOZE_MAX_KEY, WorkAlarmOptions.DEFAULT_SNOOZE_MAX), new String[]{WorkLanguage.text(R.string.wh_text_217),WorkLanguage.text(R.string.wh_text_218),WorkLanguage.text(R.string.wh_text_219),WorkLanguage.text(R.string.wh_text_220),WorkLanguage.text(R.string.wh_text_221)}, new int[]{1,2,3,5,99});
        setOptionButton(alarmKeyActionButton, prefs.getString(WorkAlarmOptions.KEY_ACTION_KEY, WorkAlarmOptions.DEFAULT_KEY_ACTION), new String[]{WorkLanguage.text(R.string.wh_text_223),WorkLanguage.text(R.string.wh_text_077),WorkLanguage.text(R.string.wh_text_224)}, new String[]{"snooze","stop","volume"});
        setOptionButton(alarmBackActionButton, prefs.getString(WorkAlarmOptions.BACK_ACTION_KEY, WorkAlarmOptions.DEFAULT_BACK_ACTION), new String[]{WorkLanguage.text(R.string.wh_text_223),WorkLanguage.text(R.string.wh_text_077),WorkLanguage.text(R.string.wh_text_227)}, new String[]{"snooze","stop","none"});
        updateRingtoneButton();
        alarmTimeGroup.setVisibility(alarmFollowWorkTimeCheck.isChecked()
                ? android.view.View.GONE : android.view.View.VISIBLE);
        alarmOptionsGroup.setVisibility(workAlarmCheck.isChecked()
                ? android.view.View.VISIBLE : android.view.View.GONE);
        updateMonthlyRestButton();
        updateHolidayRegionButton();
        refreshHolidayHistoryUi();
        setRestRuleMode(restRuleMode);
        rebuildMonthlyRestCalendar();
        ensureWageHistoryMigrated();
        if (publicHolidayPaidCheck != null) publicHolidayPaidCheck.setChecked(isPublicHolidayPaidSetting());
        refreshWageHistoryUi();

        workStartDate = null;
        String savedStartDate = prefs.getString(WORK_START_DATE_KEY, "");
        if (!savedStartDate.isEmpty()) {
            try { workStartDate = LocalDate.parse(savedStartDate); }
            catch (DateTimeParseException ignored) { workStartDate = null; }
        }
        updateWorkStartDateButton();

        for (int i = 0; i < 7; i++) {
            boolean wasWorkDay = prefs.getBoolean("day_" + i, i < 5);
            restDayButtons[i].setSelected(!wasWorkDay);
            updateRestDayButtonStyle(restDayButtons[i]);
        }
        updatePreview(false);
        loadingSettings = false;
    }

    private JSONArray readWageHistory() {
        String raw = prefs.getString(WAGE_HISTORY_KEY, "");
        if (raw == null || raw.trim().isEmpty()) return new JSONArray();
        try { return new JSONArray(raw); }
        catch (JSONException e) { return new JSONArray(); }
    }

    private void ensureWageHistoryMigrated() {
        JSONArray existing = readWageHistory();
        if (existing.length() > 0) return;
        String mode = prefs.getString(WAGE_MODE_KEY, "hourly");
        float amount = "monthly".equals(mode)
                ? prefs.getFloat(MONTHLY_SALARY_KEY, 0f)
                : prefs.getFloat(HOURLY_RATE_KEY, 0f);
        if (amount <= 0f) return;
        String start = prefs.getString(WORK_START_DATE_KEY, "");
        if (start == null || start.isEmpty()) start = "1970-01-01";
        try {
            JSONArray arr = new JSONArray();
            JSONObject item = new JSONObject();
            item.put("effectiveDate", start);
            item.put("mode", "monthly".equals(mode) ? "monthly" : "hourly");
            item.put("amount", amount);
            arr.put(item);
            prefs.edit().putString(WAGE_HISTORY_KEY, arr.toString()).apply();
        } catch (JSONException ignored) { }
    }

    private void refreshWageHistoryUi() {
        if (currentWageText == null || wageHistoryContainer == null) return;
        ensureWageHistoryMigrated();
        JSONArray arr = readWageHistory();
        wageHistoryContainer.removeAllViews();
        JSONObject current = findWageRule(LocalDate.now(), arr);
        if (current == null) currentWageText.setText(WorkLanguage.text(R.string.wh_text_251));
        else currentWageText.setText(formatWageRule(current));

        if (arr.length() == 0) {
            TextView empty = text(WorkLanguage.text(R.string.wh_text_307), UI_BODY_SP, false);
            empty.setPadding(0, dp(4), 0, dp(8));
            wageHistoryContainer.addView(empty);
            return;
        }

        java.util.ArrayList<JSONObject> rows = new java.util.ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) rows.add(o);
        }
        rows.sort((a, b) -> b.optString("effectiveDate", "").compareTo(a.optString("effectiveDate", "")));
        for (JSONObject item : rows) {
            String date = item.optString("effectiveDate", "");
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(10), dp(8), dp(10));
            row.setBackground(UiStyle.roundRect(this, UiStyle.CARD_BG, 14, UiStyle.BORDER, 1));

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            TextView amount = text(formatWageRule(item), 15, true);
            TextView dateText = text(date + WorkLanguage.text(R.string.wh_text_289), 12, false);
            dateText.setPadding(0, dp(2), 0, 0);
            info.addView(amount);
            info.addView(dateText);
            row.addView(info, new LinearLayout.LayoutParams(0, -2, 1f));

            Button delete = new Button(this);
            delete.setText(WorkLanguage.text(R.string.wh_text_290));
            delete.setTextSize(13);
            UiStyle.button(this, delete, false);
            delete.setOnClickListener(v -> confirmDeleteWageRule(date));
            row.addView(delete, new LinearLayout.LayoutParams(dp(72), dp(42)));

            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.bottomMargin = dp(7);
            wageHistoryContainer.addView(row, rp);
        }
    }

    private JSONObject findWageRule(LocalDate date, JSONArray arr) {
        JSONObject best = null;
        LocalDate bestDate = null;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject item = arr.optJSONObject(i);
            if (item == null) continue;
            try {
                LocalDate d = LocalDate.parse(item.optString("effectiveDate", ""));
                if (d.isAfter(date)) continue;
                if (bestDate == null || d.isAfter(bestDate)) { bestDate = d; best = item; }
            } catch (Exception ignored) { }
        }
        return best;
    }

    private String formatWageRule(JSONObject item) {
        String mode = item.optString("mode", "hourly");
        double amount = item.optDouble("amount", 0d);
        return "monthly".equals(mode)
                ? String.format(Locale.UK, WorkLanguage.text(R.string.wh_text_308), amount)
                : String.format(Locale.UK, WorkLanguage.text(R.string.wh_text_309), amount);
    }

    private void showAddWageChangeDialog() {
        final LocalDate[] effective = {LocalDate.now()};
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);

        TextView dateLabel = text(WorkLanguage.text(R.string.wh_text_310), 14, true);
        box.addView(dateLabel);
        Button dateButton = new Button(this);
        UiStyle.button(this, dateButton, false);
        Runnable updateDate = () -> dateButton.setText(effective[0].format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        updateDate.run();
        dateButton.setOnClickListener(v -> {
            LocalDate initial = effective[0];
            DatePickerDialog picker = new DatePickerDialog(this, (view, y, m, d) -> {
                effective[0] = LocalDate.of(y, m + 1, d);
                updateDate.run();
            }, initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth());
            LocalDate ws = getSavedWorkStartDate();
            if (ws != null) picker.getDatePicker().setMinDate(ws.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
            picker.show();
        });
        LinearLayout.LayoutParams dpv = new LinearLayout.LayoutParams(-1, dp(48));
        dpv.bottomMargin = dp(12);
        box.addView(dateButton, dpv);

        TextView modeLabel = text(WorkLanguage.text(R.string.wh_text_311), 14, true);
        box.addView(modeLabel);
        RadioGroup modes = new RadioGroup(this);
        modes.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton hourly = new RadioButton(this); hourly.setText(WorkLanguage.text(R.string.wh_text_312)); hourly.setChecked(true);
        RadioButton monthly = new RadioButton(this); monthly.setText(WorkLanguage.text(R.string.wh_text_313));
        modes.addView(hourly, new RadioGroup.LayoutParams(0, -2, 1f));
        modes.addView(monthly, new RadioGroup.LayoutParams(0, -2, 1f));
        box.addView(modes);

        TextView amountLabel = text(WorkLanguage.text(R.string.wh_text_314), 14, true);
        amountLabel.setPadding(0, dp(8), 0, 0);
        box.addView(amountLabel);
        EditText amount = input(WorkLanguage.text(R.string.wh_text_315), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(amount, new LinearLayout.LayoutParams(-1, dp(UI_ACTION_DP)));

        TextView hint = text(WorkLanguage.text(R.string.wh_text_316), 12, false);
        hint.setPadding(0, dp(8), 0, 0);
        box.addView(hint);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(WorkLanguage.text(R.string.wh_text_317))
                .setView(box)
                .setNegativeButton(WorkLanguage.text(R.string.wh_text_024), null)
                .setPositiveButton(WorkLanguage.text(R.string.wh_text_151), null)
                .create();
        dialog.setOnShowListener(x -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            float value;
            try { value = Float.parseFloat(amount.getText().toString().trim()); }
            catch (Exception e) { amount.setError(WorkLanguage.text(R.string.wh_text_318)); return; }
            if (value < 0f || value > 10000000f) { amount.setError(WorkLanguage.text(R.string.wh_text_318)); return; }
            saveWageRule(effective[0], monthly.isChecked() ? "monthly" : "hourly", value);
            dialog.dismiss();
        }));
        dialog.show();
    }

    private LocalDate getSavedWorkStartDate() {
        String raw = prefs.getString(WORK_START_DATE_KEY, "");
        try { return raw == null || raw.isEmpty() ? null : LocalDate.parse(raw); }
        catch (Exception e) { return null; }
    }

    private void saveWageRule(LocalDate date, String mode, float amount) {
        JSONArray arr = readWageHistory();
        JSONArray out = new JSONArray();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject old = arr.optJSONObject(i);
            if (old == null || date.toString().equals(old.optString("effectiveDate", ""))) continue;
            out.put(old);
        }
        try {
            JSONObject item = new JSONObject();
            item.put("effectiveDate", date.toString());
            item.put("mode", "monthly".equals(mode) ? "monthly" : "hourly");
            item.put("amount", amount);
            out.put(item);
        } catch (JSONException e) {
            Toast.makeText(this, WorkLanguage.text(R.string.wh_text_319), Toast.LENGTH_SHORT).show();
            return;
        }

        SharedPreferences.Editor editor = prefs.edit().putString(WAGE_HISTORY_KEY, out.toString());
        JSONObject latest = findLatestWageRule(out);
        if (latest != null) {
            String latestMode = latest.optString("mode", "hourly");
            float latestAmount = (float) latest.optDouble("amount", 0d);
            editor.putString(WAGE_MODE_KEY, latestMode);
            if ("monthly".equals(latestMode)) editor.putFloat(MONTHLY_SALARY_KEY, latestAmount);
            else editor.putFloat(HOURLY_RATE_KEY, latestAmount);
        }
        editor.apply();
        refreshWageHistoryUi();
        Toast.makeText(this, WorkLanguage.text(R.string.wh_text_320), Toast.LENGTH_SHORT).show();
    }

    private JSONObject findLatestWageRule(JSONArray arr) {
        JSONObject best = null;
        String bestDate = "";
        for (int i = 0; i < arr.length(); i++) {
            JSONObject item = arr.optJSONObject(i);
            if (item == null) continue;
            String d = item.optString("effectiveDate", "");
            if (d.compareTo(bestDate) > 0) { bestDate = d; best = item; }
        }
        return best;
    }

    private void confirmDeleteWageRule(String effectiveDate) {
        new AlertDialog.Builder(this)
                .setTitle(WorkLanguage.text(R.string.wh_text_321))
                .setMessage(effectiveDate + WorkLanguage.text(R.string.wh_text_322))
                .setNegativeButton(WorkLanguage.text(R.string.wh_text_024), null)
                .setPositiveButton(WorkLanguage.text(R.string.wh_text_290), (d, w) -> {
                    JSONArray arr = readWageHistory();
                    JSONArray out = new JSONArray();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject item = arr.optJSONObject(i);
                        if (item == null || effectiveDate.equals(item.optString("effectiveDate", ""))) continue;
                        out.put(item);
                    }
                    SharedPreferences.Editor editor = prefs.edit().putString(WAGE_HISTORY_KEY, out.toString());
                    JSONObject latest = findLatestWageRule(out);
                    if (latest != null) {
                        String mode = latest.optString("mode", "hourly");
                        float value = (float) latest.optDouble("amount", 0d);
                        editor.putString(WAGE_MODE_KEY, mode);
                        if ("monthly".equals(mode)) editor.putFloat(MONTHLY_SALARY_KEY, value);
                        else editor.putFloat(HOURLY_RATE_KEY, value);
                    }
                    editor.apply();
                    refreshWageHistoryUi();
                }).show();
    }

    private void chooseWorkStartDate() {
        LocalDate initial = workStartDate != null ? workStartDate : LocalDate.now();
        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    workStartDate = LocalDate.of(year, month + 1, dayOfMonth);
                    updateWorkStartDateButton();
                    if (!loadingSettings) persistSettings(false, false);
                }, initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth());
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void updateWorkStartDateButton() {
        workStartDateButton.setText(workStartDate == null ? WorkLanguage.text(R.string.wh_text_323)
                : workStartDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
    }

    private boolean persistSettings(boolean showError, boolean showToast) {
        if (loadingSettings) return false;
        Float dailyHours = calculate(showError);
        if (dailyHours == null) return false;
        String monthlyRestDays = normalizeMonthlyRestDays(showError);
        if (monthlyRestDays == null) return false;

        int breakMinutes;
        try { breakMinutes = Integer.parseInt(breakInput.getText().toString().trim()); }
        catch (Exception e) { if (showError) breakInput.setError(WorkLanguage.text(R.string.wh_text_324)); return false; }
        String start = normalizeTime(startInput.getText().toString());
        String end = normalizeTime(endInput.getText().toString());
        boolean followWorkTime = alarmFollowWorkTimeCheck.isChecked();
        String alarmTime = normalizeTime(alarmTimeInput.getText().toString());
        if (workAlarmCheck.isChecked() && !followWorkTime && parseTime(alarmTime) == null) {
            if (showError) alarmTimeInput.setError(WorkLanguage.text(R.string.wh_text_325));
            return false;
        }
        if (parseTime(alarmTime) == null) alarmTime = "07:30";
        String alarmUpdateTime = normalizeTime(alarmUpdateTimeInput.getText().toString());
        if (workAlarmCheck.isChecked() && parseTime(alarmUpdateTime) == null) {
            if (showError) alarmUpdateTimeInput.setError(WorkLanguage.text(R.string.wh_text_326));
            return false;
        }
        if (parseTime(alarmUpdateTime) == null) alarmUpdateTime = "12:00";

        SharedPreferences.Editor editor = prefs.edit()
                .putString(START_TIME_KEY, start)
                .putString(END_TIME_KEY, end)
                .putInt(BREAK_MINUTES_KEY, breakMinutes)
                .putFloat("daily_hours", dailyHours)
                .putString(MONTHLY_REST_DAYS_KEY, monthlyRestDays)
                .putString(REST_RULE_MODE_KEY, restRuleMode)
                .putString(HolidayCalendar.REGION_KEY, holidayRegion)
                .putBoolean(WorkAlarmManager.ENABLED_KEY, workAlarmCheck.isChecked())
                .putBoolean(WorkAlarmManager.FOLLOW_WORK_TIME_KEY, followWorkTime)
                .putString(WorkAlarmManager.ALARM_TIME_KEY, alarmTime)
                .putString(WorkAlarmUpdateScheduler.UPDATE_TIME_KEY, alarmUpdateTime)
                .putBoolean(WorkAlarmOptions.VIBRATE_KEY, alarmVibrateCheck.isChecked())
                .putBoolean(WorkAlarmOptions.SNOOZE_ENABLED_KEY, snoozeEnabledCheck.isChecked());

        if (workStartDate == null) editor.remove(WORK_START_DATE_KEY);
        else editor.putString(WORK_START_DATE_KEY, workStartDate.toString());
        for (int i = 0; i < 7; i++) editor.putBoolean("day_" + i, !restDayButtons[i].isSelected());
        editor.apply();

        if (workAlarmCheck.isChecked()) {
            WorkAlarmUpdateScheduler.schedule(this);
            WorkAlarmManager.forceSync(this);
        } else {
            WorkAlarmManager.cancel(this);
            WorkAlarmUpdateScheduler.cancel(this);
        }

        loadingSettings = true;
        startInput.setText(start);
        endInput.setText(end);
        alarmTimeInput.setText(alarmTime);
        alarmUpdateTimeInput.setText(alarmUpdateTime);
        monthlyRestInput.setText(monthlyRestDays);
        loadingSettings = false;
        updateMonthlyRestButton();
        updatePreview(false);
        if (showToast) Toast.makeText(this, WorkLanguage.text(R.string.wh_text_327), Toast.LENGTH_SHORT).show();
        return true;
    }

    private void setupInstantSave() {
        android.view.View.OnFocusChangeListener saver = (v, hasFocus) -> {
            if (!hasFocus && !loadingSettings) persistSettings(true, false);
        };
        startInput.setOnFocusChangeListener(saver);
        endInput.setOnFocusChangeListener(saver);
        breakInput.setOnFocusChangeListener(saver);
        alarmTimeInput.setOnFocusChangeListener(saver);
        alarmUpdateTimeInput.setOnFocusChangeListener(saver);

        alarmVibrateCheck.setOnCheckedChangeListener((b, checked) -> {
            if (!loadingSettings) persistSettings(false, false);
        });
        snoozeEnabledCheck.setOnCheckedChangeListener((b, checked) -> {
            if (!loadingSettings) persistSettings(false, false);
        });
    }

    private String normalizeMonthlyRestDays(boolean showError) {
        String raw = monthlyRestInput.getText().toString().trim();
        if (raw.isEmpty()) return "";
        String[] parts = raw.replace('，', ',').split(",");
        Set<Integer> values = new LinkedHashSet<>();
        for (String part : parts) {
            String value = part.trim();
            if (value.isEmpty()) continue;
            try {
                int day = Integer.parseInt(value);
                if (day < 1 || day > 31) {
                    if (showError) monthlyRestInput.setError(WorkLanguage.text(R.string.wh_text_328));
                    return null;
                }
                values.add(day);
            } catch (NumberFormatException e) {
                if (showError) monthlyRestInput.setError(WorkLanguage.text(R.string.wh_text_329));
                return null;
            }
        }
        StringBuilder result = new StringBuilder();
        for (int value : values) {
            if (result.length() > 0) result.append(", ");
            result.append(value);
        }
        return result.toString();
    }

    private void updatePreview(boolean showError) {
        Float value = calculate(showError);
        if (value != null) previewText.setText(formatDurationHours(value));
    }

    private Float calculate(boolean showError) {
        LocalTime start = parseTime(startInput.getText().toString());
        if (start == null) {
            if (showError) startInput.setError(WorkLanguage.text(R.string.wh_text_330));
            return null;
        }
        LocalTime end = parseTime(endInput.getText().toString());
        if (end == null) {
            if (showError) endInput.setError(WorkLanguage.text(R.string.wh_text_331));
            return null;
        }
        int breakMinutes;
        try { breakMinutes = Integer.parseInt(breakInput.getText().toString().trim()); }
        catch (NumberFormatException e) {
            if (showError) breakInput.setError(WorkLanguage.text(R.string.wh_text_324));
            return null;
        }
        if (breakMinutes < 0 || breakMinutes >= 24 * 60) {
            if (showError) breakInput.setError(WorkLanguage.text(R.string.wh_text_332));
            return null;
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes <= 0) minutes += 24 * 60;
        long work = minutes - breakMinutes;
        if (work < 0) {
            if (showError) breakInput.setError(WorkLanguage.text(R.string.wh_text_333));
            return null;
        }
        return work / 60f;
    }

    private LocalTime parseTime(String raw) {
        try { return LocalTime.parse(normalizeTime(raw), DateTimeFormatter.ofPattern("HH:mm")); }
        catch (DateTimeParseException | IllegalArgumentException e) { return null; }
    }

    private String normalizeTime(String raw) {
        String value = raw.trim();
        if (value.matches("\\d{1,2}:\\d{2}")) {
            String[] parts = value.split(":");
            try { return String.format(Locale.US, "%02d:%02d",
                    Integer.parseInt(parts[0]), Integer.parseInt(parts[1])); }
            catch (NumberFormatException ignored) { }
        }
        return value;
    }

    private String formatDurationHours(float hours) {
        int totalMinutes = Math.round(hours * 60f);
        int h = totalMinutes / 60, m = totalMinutes % 60;
        if (m == 0) return h + WorkLanguage.text(R.string.wh_text_173);
        if (h == 0) return m + WorkLanguage.text(R.string.wh_text_076);
        return h + WorkLanguage.text(R.string.wh_text_174) + m + WorkLanguage.text(R.string.wh_text_076);
    }

    private TextView text(String value, int sp, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(UiStyle.TEXT);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
