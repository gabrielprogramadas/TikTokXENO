package cat.narezany.margyt;

import android.text.SpannableStringBuilder;
import android.view.View;
import android.widget.TextView;

import com.ss.android.ugc.aweme.profile.model.User;
import com.ss.android.ugc.profile.platform.base.data.UserProfileInfo;

/** Keeps the existing profile-name gradient; account badge rendering was removed. */
public final class ProfileNames {
    private static final int WATCHED = 0x584E4F31;
    private static volatile String lastName;
    private static volatile String lastUid;
    private static volatile long lastAt;

    private ProfileNames() {}

    public static String getNickname(User user) {
        if (user == null) return null;
        String name = user.getNickname();
        try { return marked(name, user.getUid(), false); }
        catch (Throwable ignored) { return name; }
    }

    public static String nickname(User user) {
        if (user == null) return null;
        String name = user.nickname;
        if (!Version.LITE) return name;
        try { return marked(name, user.getUid(), false); }
        catch (Throwable ignored) { return name; }
    }

    public static String getNickname(UserProfileInfo user) {
        if (user == null) return null;
        String name = user.getNickname();
        try { return marked(name, user.getUid(), true); }
        catch (Throwable ignored) { return name; }
    }

    public static String getDisplayName(Object contact) { return chatName(contact, "getDisplayName"); }
    public static String getNickName(Object contact) { return chatName(contact, "getNickName"); }

    private static String chatName(Object contact, String method) {
        if (contact == null) return null;
        String name = null;
        try {
            Object value = contact.getClass().getMethod(method).invoke(contact);
            name = value instanceof String ? (String) value : null;
            Object id = contact.getClass().getMethod("getUid").invoke(contact);
            return name == null || !(id instanceof String) ? name : marked(name, (String) id, false);
        } catch (Throwable ignored) { return name; }
    }

    private static String marked(String name, String uid, boolean fromProfile) {
        if (name == null || name.length() == 0) return name;
        try {
            String clean = strip(name);
            String mark = Looks.mark(uid);
            if (fromProfile && uid != null && Looks.of(uid) != null) {
                lastName = clean;
                lastUid = uid;
                lastAt = android.os.SystemClock.uptimeMillis();
            }
            return mark.length() == 0 ? clean : clean + '\u2009' + mark;
        } catch (Throwable ignored) { return name; }
    }

    /** Reapply the gradient mark after TikTok replaces the loaded profile name. */
    public static void rewrite(View root) {
        String name = lastName;
        String uid = lastUid;
        if (root == null || name == null || uid == null
                || android.os.SystemClock.uptimeMillis() - lastAt > 3000L) return;
        walk(root, 0, name, uid, new int[]{4000});
    }

    private static void walk(View view, int depth, String name, String uid, int[] budget) {
        if (view == null || depth > 40 || budget[0]-- <= 0) return;
        String type = view.getClass().getName();
        if (type.contains("RecyclerView") || type.contains("ListView") || type.contains("ViewPager")) return;
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            CharSequence showing = text.getText();
            if (showing != null && name.contentEquals(showing)) setText(text, marked(name, uid, false));
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
                walk(group.getChildAt(i), depth + 1, name, uid, budget);
        }
    }

    public static void setText(TextView view, CharSequence text) {
        if (view == null) return;
        Fonts.apply(view);
        if (view instanceof android.widget.EditText) {
            view.setText(strip(text == null ? null : text.toString()));
            watch(view);
            return;
        }
        CharSequence out = marked(view, text);
        view.setText(out, out != text ? TextView.BufferType.SPANNABLE : TextView.BufferType.NORMAL);
    }

    public static void setText(TextView view, CharSequence text, TextView.BufferType type) {
        if (view == null) return;
        Fonts.apply(view);
        if (view instanceof android.widget.EditText) {
            view.setText(strip(text == null ? null : text.toString()), type);
            watch(view);
            return;
        }
        CharSequence out = marked(view, text);
        view.setText(out, out != text ? TextView.BufferType.SPANNABLE : type);
    }

    private static CharSequence marked(TextView view, CharSequence text) {
        if (text == null) return null;
        Looks.clear(view);
        boolean hasMark = false;
        for (int i = text.length() - 1; i >= 0; i--) {
            if (Looks.isMark(text.charAt(i))) { hasMark = true; break; }
        }
        if (!hasMark) return text;
        try {
            SpannableStringBuilder clean = new SpannableStringBuilder(text);
            int[] colours = null;
            for (int i = clean.length() - 1; i >= 0; i--) {
                char c = clean.charAt(i);
                if (!Looks.isMark(c)) continue;
                if (colours == null) colours = Looks.colours(c);
                clean.delete(i, i + 1);
            }
            if (colours != null) Looks.paint(view, colours);
            return clean;
        } catch (Throwable ignored) { return strip(text.toString()); }
    }

    private static String strip(String value) {
        if (value == null) return null;
        StringBuilder clean = null;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < '\uE000' || c > '\uF8FF') {
                if (clean != null) clean.append(c);
                continue;
            }
            if (clean == null) { clean = new StringBuilder(value.length()); clean.append(value, 0, i); }
        }
        return clean == null ? value : clean.toString();
    }

    private static void watch(TextView view) {
        if (Boolean.TRUE.equals(view.getTag(WATCHED))) return;
        try {
            view.setTag(WATCHED, Boolean.TRUE);
            view.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                public void onTextChanged(CharSequence s, int start, int before, int count) {}
                public void afterTextChanged(android.text.Editable text) {
                    for (int i = text.length() - 1; i >= 0; i--) {
                        char c = text.charAt(i);
                        if (c >= '\uE000' && c <= '\uF8FF') text.delete(i, i + 1);
                    }
                }
            });
        } catch (Throwable ignored) {}
    }
}
