package cat.narezany.margyt;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

/**
 * A single lifecycle callback tracks the active screen and applies optional
 * screen-level customizations.
 */
public final class Watch implements Application.ActivityLifecycleCallbacks {

    private Watch() {}

    /** The screen on top, for anything that has to ask about TikTok's own. */
    private static volatile java.lang.ref.WeakReference<Activity> here =
            new java.lang.ref.WeakReference<Activity>(null);

    public static Activity here() {
        return here.get();
    }

    public static void start(Application application) {
        try {
            application.registerActivityLifecycleCallbacks(new Watch());
        } catch (Throwable error) {
            Diary.note("watch: " + error);
        }
    }

    @Override
    public void onActivityResumed(Activity activity) {
        here = new java.lang.ref.WeakReference<Activity>(activity);
        try {
            Tester.mark(activity);
        } catch (Throwable ignored) {
        }
        // what follows dresses TikTok's own screens, and Lite's are not those
        if (!Version.LITE) {
            Ghost.resumed(activity);
            // TabBadges.attach(activity); // disabled by Xeno preference review
            NavBar.attach(activity);
            Md3.attach(activity);
            CommentStyle.attach(activity);
            ChatM3.attach(activity);
        }
    }

    @Override
    public void onActivityPaused(Activity activity) {
        if (!Version.LITE) Ghost.paused(activity);
        if (here.get() == activity) {
            here = new java.lang.ref.WeakReference<Activity>(null);
        }
    }

    @Override public void onActivityCreated(Activity activity, Bundle state) { LiteLogin.created(activity); }
    @Override public void onActivityStarted(Activity activity) {}
    @Override public void onActivityStopped(Activity activity) {}
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle out) {}
    @Override public void onActivityDestroyed(Activity activity) {}
}
