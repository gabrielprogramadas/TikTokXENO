package cat.narezany.margyt;

import org.json.JSONObject;

import java.util.concurrent.atomic.AtomicBoolean;

/** On-demand profile-gradient data; does not load or render account badges. */
final class ProfileStyles {
    static final String SERVER = "https://margy.narez.xyz/api";

    private static final AtomicBoolean loading = new AtomicBoolean();
    private static volatile String tag;

    private ProfileStyles() {}

    /** The legacy response also contains badges; only its gradient map is read. */
    static void refresh() {
        if (!loading.compareAndSet(false, true)) return;
        Net.away("profile-gradients", () -> {
            try {
                Net.Answer answer = Net.fetch(SERVER + "/badges", tag);
                if (answer == null || answer.unchanged || answer.body == null) return;
                JSONObject root = new JSONObject(new String(answer.body, "UTF-8"));
                Looks.learn(root);
                tag = answer.tag;
            } catch (Throwable error) {
                Diary.note("profile gradients: " + error);
            } finally {
                loading.set(false);
            }
        });
    }
}
