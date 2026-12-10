package cat.narezany.margyt;

import android.view.View;

/** The optional MargyT music tab is not part of Xeno's current navigation. */
final class MusicTab {
    private MusicTab() {}
    static boolean isTab(View tab) { return false; }
    static boolean chosen(View tab) { return tab != null && (tab.isSelected() || tab.isActivated()); }
    static void click(View tab) { if (tab != null) tab.performClick(); }
}
