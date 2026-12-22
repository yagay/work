package com.example.workhours;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import com.yagay.common.sdk.locale.YLocaleManager;

/** Wrap resources before inflating native views and refresh an active screen on language changes. */
public abstract class LocalizedActivity extends Activity {
    private AutoCloseable subscription;
    private String renderedTag;

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(WorkLanguage.wrap(base));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        renderedTag = WorkLanguage.locale(this).toLanguageTag();
        YLocaleManager languages = WorkLanguage.manager(this);
        subscription = languages.observe(this::refreshLanguage);
    }

    private void refreshLanguage() {
        String tag = WorkLanguage.locale(this).toLanguageTag();
        if (!isFinishing() && !isDestroyed() && !tag.equals(renderedTag)) {
            renderedTag = tag;
            recreate();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        refreshLanguage();
    }

    @Override protected void onDestroy() {
        if (subscription != null) try { subscription.close(); } catch (Exception ignored) {}
        super.onDestroy();
    }
}
