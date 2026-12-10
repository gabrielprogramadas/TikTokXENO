package cat.narezany.margyt;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;

/** A one-time guide that points to Xeno in TikTok settings. */
final class Tutorial {
    private static final String DONE = "tutorial_done_v2";
    private static WeakReference<Dialog> open = new WeakReference<Dialog>(null);
    private static WeakReference<Activity> owner = new WeakReference<Activity>(null);

    private Tutorial() {}

    static void maybeShow(Activity activity) {
        String name = activity.getClass().getName();
        if (!"com.ss.android.ugc.aweme.main.MainActivity".equals(name)
                && !SettingsRow.SETTINGS_ACTIVITY.equals(name)) return;
        if (finished(activity)) return;

        WeakReference<Activity> target = new WeakReference<Activity>(activity);
        activity.getWindow().getDecorView().postDelayed(() -> {
            Activity current = target.get();
            if (current == null || current != Screen.now() || current.isFinishing()
                    || current.isDestroyed() || !current.getWindow().getDecorView().hasWindowFocus()) return;
            show(current);
        }, 900L);
    }

    private static boolean finished(Activity activity) {
        return activity.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE)
                .getBoolean(DONE, false);
    }

    private static void show(Activity activity) {
        Dialog previous = open.get();
        if (previous != null && previous.isShowing()) return;
        if (activity.isFinishing() || activity.isDestroyed()) return;

        Skin skin = Skin.remembered(activity);
        Panel panel = Panel.with(activity, skin, null);
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        int space = Math.round(12 * activity.getResources().getDisplayMetrics().density);

        TextView title = new TextView(activity);
        title.setText(Text.TUTORIAL_TITLE);
        title.setTextColor(skin.text);
        title.setTextSize(24);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
        title.setPadding(0, space, 0, space);

        TextView body = new TextView(activity);
        body.setText(Text.TUTORIAL_BODY);
        body.setTextColor(skin.text);
        body.setTextSize(16);
        body.setLineSpacing(0, 1.15f);
        content.addView(title);
        content.addView(body);
        panel.view(content);

        TextView done = panel.action(Text.TUTORIAL_DONE, true);
        done.setOnClickListener(v -> {
            finish(activity);
            panel.close();
        });
        Dialog dialog = panel.dialog();
        dialog.setOnCancelListener(d -> finish(activity));
        dialog.setOnDismissListener(d -> {
            if (open.get() == dialog) {
                open.clear();
                owner.clear();
            }
        });
        open = new WeakReference<Dialog>(dialog);
        owner = new WeakReference<Activity>(activity);
        panel.show();
    }

    private static void finish(Activity activity) {
        activity.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(DONE, true).apply();
    }

    static void paused(Activity activity) {
        if (owner.get() != activity) return;
        Dialog dialog = open.get();
        open.clear();
        owner.clear();
        if (dialog != null) dialog.dismiss();
    }
}
