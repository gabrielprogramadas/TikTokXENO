package cat.narezany.margyt;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

/**
 * Xeno's settings screen, grouped into focused categories and using the
 * existing in-app controls so it can run inside the prebuilt TikTok package.
 *
 * The Material Components library cannot be linked into a prebuilt apk: its
 * widgets resolve com.google.android.material.R at runtime, and those
 * resources are not in TikTok's table.  The shapes, the switch and the glyphs
 * therefore live in this mod; the colours are read from TikTok's own settings
 * screen so the page follows the theme the phone is already in.
 */
public final class SettingsActivity extends Activity {

    private static final int SP = TypedValue.COMPLEX_UNIT_SP;
    private static final String[] TABS = {"Feed", "Comments", "Advanced", "Appearance"};
    private static final String[] TAB_ICONS = {"play_circle", "chat", "tune", "palette"};

    private Skin skin;
    private LinearLayout pageContent;
    private LinearLayout pageColumn;
    private View reloadBanner;
    private int systemTopInset;
    private int systemBottomInset;
    private TextView[] tabButtons;
    private int selectedTab;

    private M3Switch regionToggle;
    private Expressive.Badge regionBadge;
    private boolean regionLit;
    private TextView regionDetail;
    private TextView flagView;
    private TextView countryName;
    private TextView countryDetail;
    private TextView iconValue;
    private TextView accentValue;
    private ImageView iconPreview;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Margy.attach(this);
        skin = Skin.remembered(this);
        dressTheWindow();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(skin.page);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(skin.page);
        scroll.setClipToPadding(false);
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final LinearLayout column = new LinearLayout(this);
        pageColumn = column;
        column.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(column, new ScrollView.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        reloadBanner = reloadBanner();
        FrameLayout.LayoutParams bannerParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        bannerParams.setMargins(dp(12), 0, dp(12), dp(12));
        root.addView(reloadBanner, bannerParams);
        setContentView(root);

        // Android 15+ draws every window edge to edge; the bars are transparent
        // above, so their height has to be added here or the header sits under
        // the clock.
        scroll.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                systemTopInset = insets.getSystemWindowInsetTop();
                systemBottomInset = insets.getSystemWindowInsetBottom();
                updateReloadBannerLayout();
                return insets;
            }
        });
        scroll.requestApplyInsets();

        column.addView(backArrow());
        column.addView(hero());
        column.addView(tabBar());
        pageContent = new LinearLayout(this);
        pageContent.setOrientation(LinearLayout.VERTICAL);
        column.addView(pageContent, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        showTab(0);

        refresh();
    }

    // ------------------------------------------------------------- window

    private void dressTheWindow() {
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 29) {
            getWindow().setNavigationBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            android.view.WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                int mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(skin.dark() ? 0 : mask, mask);
            }
        } else {
            int bars = 0;
            if (!skin.dark()) {
                bars |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    bars |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            }
            getWindow().getDecorView().setSystemUiVisibility(bars);
        }
    }

    // ------------------------------------------------------------- header

    private View backArrow() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12), dp(8), dp(16), dp(4));

        // A round tonal button that turns into a rounded square under the finger.
        View button = Expressive.roundButton(this,
                SettingsGlyph.make("arrow_forward", skin.text), skin.card,
                Accent.colour(), skin.text, 48);
        ((ViewGroup) button).getChildAt(0).setScaleX(-1f);
        bar.addView(button);

        TextView name = new TextView(this);
        name.setText("Xeno");
        name.setTextColor(skin.muted());
        name.setTextSize(SP, 14);
        name.setTypeface(medium());
        name.setPadding(dp(12), 0, 0, 0);
        bar.addView(name);

        bar.setContentDescription("Back");
        bar.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        Motion.touch(bar);
        return bar;
    }

    /** A compact brand header gives Xeno's settings their own identity. */
    private View hero() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        GradientDrawable surface = new GradientDrawable();
        surface.setColor(skin.card);
        surface.setCornerRadius(dp(24));
        surface.setStroke(dp(1), (skin.muted() & 0x00FFFFFF) | 0x33000000);
        card.setBackground(surface);

        ImageView mark = new ImageView(this);
        mark.setImageDrawable(SettingsGlyph.make("flare", Accent.colour()));
        GradientDrawable markSurface = new GradientDrawable();
        markSurface.setColor(skin.page);
        markSurface.setCornerRadius(dp(18));
        markSurface.setStroke(dp(1), (skin.muted() & 0x00FFFFFF) | 0x55000000);
        mark.setBackground(markSurface);
        int markSize = dp(52);
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(markSize, markSize);
        markParams.rightMargin = dp(16);
        card.addView(mark, markParams);

        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView brand = label("XENO");
        brand.setTextSize(SP, 22);
        brand.setLetterSpacing(0.12f);
        brand.setTextColor(skin.text);
        words.addView(brand);
        TextView subtitle = detail(Text.XENO_SUBTITLE);
        subtitle.setPadding(0, dp(3), 0, 0);
        words.addView(subtitle);
        card.addView(words, grow());

        LinearLayout.LayoutParams outer = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        outer.setMargins(dp(16), dp(8), dp(16), dp(8));
        card.setLayoutParams(outer);
        return card;
    }

    private View section(String value) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(accentInk());
        view.setTextSize(SP, 13);
        view.setTypeface(medium());
        view.setLetterSpacing(0.04f);
        view.setPadding(dp(28), dp(24), dp(16), dp(8));
        return view;
    }

    // ---------------------------------------------------------- categories

    private View tabBar() {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(12), dp(2), dp(12), dp(4));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabButtons = new TextView[TABS.length];
        for (int i = 0; i < TABS.length; i++) {
            final int index = i;
            TextView button = new TextView(this);
            button.setText(TABS[i]);
            button.setTextSize(SP, 14);
            button.setTypeface(medium());
            button.setGravity(Gravity.CENTER);
            button.setPadding(dp(16), dp(10), dp(16), dp(10));
            button.setCompoundDrawablePadding(dp(6));
            android.graphics.drawable.Drawable glyph = SettingsGlyph.make(TAB_ICONS[i], skin.muted());
            if (glyph != null) {
                int size = dp(16);
                glyph.setBounds(0, 0, size, size);
                button.setCompoundDrawablesRelative(glyph, null, null, null);
            }
            button.setFocusable(true);
            button.setClickable(true);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMargins(dp(4), dp(4), dp(4), dp(4));
            tabs.addView(button, params);
            tabButtons[i] = button;
            button.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showTab(index); }
            });
        }
        scroll.addView(tabs, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    private void showTab(int index) {
        selectedTab = index;
        if (tabButtons != null) {
            for (int i = 0; i < tabButtons.length; i++) {
                boolean selected = i == index;
                GradientDrawable background = new GradientDrawable();
                background.setCornerRadius(dp(24));
                background.setColor(selected ? accentTonal() : skin.card);
                tabButtons[i].setBackground(background);
                tabButtons[i].setTextColor(selected ? onAccent() : skin.text);
                android.graphics.drawable.Drawable glyph = SettingsGlyph.make(
                        TAB_ICONS[i], selected ? onAccent() : skin.muted());
                if (glyph != null) {
                    int size = dp(16);
                    glyph.setBounds(0, 0, size, size);
                    tabButtons[i].setCompoundDrawablesRelative(glyph, null, null, null);
                }
                tabButtons[i].setSelected(selected);
            }
        }
        if (pageContent == null) return;

        pageContent.removeAllViews();
        pageContent.addView(section(TABS[index]));
        pageContent.addView(wrap(features(index)));
        if (index == 2) pageContent.addView(note());
        refresh();
    }

    // -------------------------------------------------------------- lists

    private Expressive.Group features(int tab) {
        Expressive.Group group = new Expressive.Group(this, skin.card,
                Accent.colour());
        if (tab == 0) {
            group.addView(toggleRow("block", "Hide ads", Feed.isEnabled(),
                    new Setting() {
                        @Override public void set(boolean on) { Feed.setEnabled(on); }
                    }));
            group.addView(toggleRow("visibility_off", "Hide live streams",
                    Feed.hides(Feed.KEY_LIVE), new Setting() {
                        @Override public void set(boolean on) { Feed.setHides(Feed.KEY_LIVE, on); }
                    }));
            group.addView(toggleRow("image", "Hide photo posts",
                    Feed.hides(Feed.KEY_PHOTOS), new Setting() {
                        @Override public void set(boolean on) { Feed.setHides(Feed.KEY_PHOTOS, on); }
                    }));
            group.addView(toggleRow("visibility_off", "Hide stories",
                    Feed.hides(Feed.KEY_STORIES), new Setting() {
                        @Override public void set(boolean on) { Feed.setHides(Feed.KEY_STORIES, on); }
                    }));
            group.addView(toggleRow("person_off", "Hide suggested posts",
                    Feed.hides(Feed.KEY_SUGGESTIONS), new Setting() {
                        @Override public void set(boolean on) { Feed.setHides(Feed.KEY_SUGGESTIONS, on); }
                    }));
        } else if (tab == 1) {
            group.addView(toggleRow("chat", "New comment layout",
                    Comments.isNewUiEnabled(), new Setting() {
                        @Override public void set(boolean on) { Comments.setNewUiEnabled(on); }
                    }));
        } else if (tab == 2) {
            group.addView(toggleRow("download", Text.DOWNLOAD_WINDOW,
                    VideoActions.windowOn(), new Setting() {
                        @Override public void set(boolean on) { VideoActions.setWindow(on); }
                    }));
            group.addView(toggleRow("download", Text.DOWNLOAD_ALWAYS,
                    Download.isAlways(), new Setting() {
                        @Override public void set(boolean on) { Download.setAlways(on); }
                    }));
            group.addView(toggleRow("download", Text.DOWNLOAD_NO_WATERMARK,
                    Download.isEnabled(), new Setting() {
                        @Override public void set(boolean on) {
                            Download.setEnabled(on);
                        }
                    }));
            group.addView(toggleRow("account_circle", Text.AVATAR_BUTTON,
                    Avatars.isEnabled(), new Setting() {
                        @Override public void set(boolean on) { Avatars.setEnabled(on); }
                    }));
            group.addView(regionRow());
            group.addView(countryRow());
        } else {
            group.addView(accentRow());
            group.addView(iconRow());
            group.addView(toggleRow("tune", Text.NAV_CAPSULE,
                    NavBar.isEnabled(), new Setting() {
                        @Override public void set(boolean on) { NavBar.setEnabled(on); }
                    }));
            group.addView(toggleRow("play_circle", Text.MD3_FEED,
                    Md3.isOn(Md3.KEY_FEED), new Setting() {
                        @Override public void set(boolean on) { Md3.set(Md3.KEY_FEED, on); }
                    }));
            group.addView(toggleRow("account_circle", Text.MD3_PROFILE,
                    Md3.isOn(Md3.KEY_PROFILE), new Setting() {
                        @Override public void set(boolean on) { Md3.set(Md3.KEY_PROFILE, on); }
                    }));
            group.addView(toggleRow("chat", Text.MD3_INBOX,
                    Md3.isOn(Md3.KEY_INBOX), new Setting() {
                        @Override public void set(boolean on) { Md3.set(Md3.KEY_INBOX, on); }
                    }));
            group.addView(toggleRow("tune", Text.MD3_ICONS,
                    Md3.isOn(Md3.KEY_ICONS), new Setting() {
                        @Override public void set(boolean on) { Md3.set(Md3.KEY_ICONS, on); }
                    }));
        }
        return group;
    }

    private View regionRow() {
        LinearLayout row = row();
        final Expressive.Badge lead = (Expressive.Badge) icon("language", true, 40);
        regionBadge = lead;
        regionLit = Margy.isEnabled();
        lead.set(regionLit, false);
        row.addView(lead);

        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(0, dp(2), 0, dp(2));
        words.addView(label("Change region"));
        regionDetail = detail("");
        regionDetail.setPadding(0, dp(2), 0, 0);
        words.addView(regionDetail);
        row.addView(words, grow());

        regionToggle = new M3Switch(this);
        regionToggle.colours(Accent.colour(), skin.muted(), skin.card);
        regionToggle.setContentDescription("Change region");
        regionToggle.setChecked(Margy.isEnabled());
        regionToggle.setOnChanged(new M3Switch.OnChanged() {
            @Override public void onChanged(boolean checked) {
                Margy.setEnabled(checked);
                setRegionLit(checked, true);
                refresh();
                restartNotice();
            }
        });
        row.addView(regionToggle);

        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { regionToggle.performClick(); }
        });
        return sized(row, 64);
    }

    private View countryRow() {
        LinearLayout row = row();

        flagView = new TextView(this);
        flagView.setTextSize(SP, 22);
        flagView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams flagSize = new LinearLayout.LayoutParams(
                dp(34), ViewGroup.LayoutParams.WRAP_CONTENT);
        flagSize.rightMargin = dp(10);
        row.addView(flagView, flagSize);

        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(0, dp(2), 0, dp(2));
        countryName = label("");
        words.addView(countryName);
        countryDetail = detail("");
        countryDetail.setPadding(0, dp(2), 0, 0);
        words.addView(countryDetail);
        row.addView(words, grow());

        row.addView(chevron());
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickCountry(); }
        });
        return sized(row, 64);
    }

    private View toggleRow(String glyph, String title, boolean on, final Setting setting) {
        LinearLayout row = row();
        final View lead = icon(glyph, true, 40);
        if (lead instanceof Expressive.Badge) {
            ((Expressive.Badge) lead).set(on, false);
        }
        row.addView(lead);
        row.addView(label(title), grow());

        final M3Switch toggle = new M3Switch(this);
        toggle.colours(Accent.colour(), skin.muted(), skin.card);
        toggle.setContentDescription(title);
        toggle.setChecked(on);
        toggle.setOnChanged(new M3Switch.OnChanged() {
            @Override public void onChanged(boolean checked) {
                if (lead instanceof Expressive.Badge) {
                    ((Expressive.Badge) lead).set(checked, true);
                }
                setting.set(checked);
                restartNotice();
            }
        });
        row.addView(toggle);

        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggle.performClick(); }
        });
        return sized(row, 56);
    }

    private View iconRow() {
        LinearLayout row = row();

        iconPreview = new ImageView(this);
        iconPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iconPreview.setPadding(dp(3), dp(3), dp(3), dp(3));
        GradientDrawable frame = new GradientDrawable();
        frame.setColor(skin.card);
        frame.setCornerRadius(dp(12));
        iconPreview.setBackground(frame);
        LinearLayout.LayoutParams artSize = new LinearLayout.LayoutParams(dp(40), dp(40));
        artSize.rightMargin = dp(16);
        row.addView(iconPreview, artSize);

        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(0, dp(2), 0, dp(2));
        words.addView(label("App icon"));
        iconValue = detail("");
        iconValue.setPadding(0, dp(2), 0, 0);
        words.addView(iconValue);
        row.addView(words, grow());

        row.addView(chevron());
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickIcon(); }
        });
        return sized(row, 64);
    }

    private View accentRow() {
        LinearLayout row = row();
        row.addView(icon("palette", false, 40));

        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(0, dp(2), 0, dp(2));
        words.addView(label("Color Accent"));
        accentValue = detail("");
        accentValue.setPadding(0, dp(2), 0, 0);
        words.addView(accentValue);
        row.addView(words, grow());
        row.addView(chevron());
        row.setContentDescription("Color Accent");
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickAccent(); }
        });
        return sized(row, 64);
    }

    private void pickAccent() {
        Panel panel = Panel.with(this, skin, "Color Accent").compact();
        final int[] palette = Accent.palette();
        final String[] names = {
                "Ash gray", "Amethyst", "Blue", "Teal", "Green", "Amber", "Red", "Berry"
        };
        for (int i = 0; i < palette.length; i++) {
            final int colour = palette[i];
            String title = names[i] + "  ·  #"
                    + String.format(Locale.ROOT, "%06X", colour & 0xFFFFFF);
            panel.colorOption(title, colour, colour == Accent.colour(), false, new Panel.Click() {
                @Override public void on() {
                    boolean changed = Accent.colour() != colour;
                    Accent.setCustom(colour);
                    showTab(selectedTab);
                    if (changed) restartNotice();
                }
            });
        }
        panel.quiet("Cancel", null).show();
    }

    private View note() {
        TextView view = new TextView(this);
        view.setText("Region changes take effect after you restart TikTok.");
        view.setTextColor(skin.muted());
        view.setTextSize(SP, 13);
        view.setLineSpacing(0, 1.15f);
        view.setPadding(dp(28), dp(16), dp(28), dp(28));
        return view;
    }

    // ------------------------------------------------------------- state

    private void refresh() {
        boolean on = Margy.isEnabled();
        if (regionToggle != null && regionToggle.isChecked() != on) {
            regionToggle.setChecked(on);
        }
        setRegionLit(on, false);
        if (regionDetail != null) {
            regionDetail.setText(on ? "TikTok will use the selected country"
                                   : "TikTok will use your actual region");
        }

        String[] country = Margy.row(Margy.iso());
        String iso = country[Margy.ISO];
        if (flagView != null) flagView.setText(flag(iso));
        if (countryName != null) countryName.setText(name(country));
        if (countryDetail != null) {
            countryDetail.setText(country[Margy.CARRIER] + "  \u00B7  "
                    + country[Margy.MCCMNC] + "  \u00B7  "
                    + iso.toUpperCase(Locale.ROOT));
        }

        String which = Launcher.chosen();
        if (iconValue != null) iconValue.setText(iconName(which));
        if (accentValue != null) {
            accentValue.setText(String.format(Locale.ROOT, "#%06X", Accent.colour() & 0xFFFFFF));
        }
        if (iconPreview != null) {
            Bitmap art = Launcher.preview(which);
            if (art != null) {
                iconPreview.setImageBitmap(
                        Bitmap.createScaledBitmap(art, dp(34), dp(34), true));
            } else {
                iconPreview.setImageDrawable(SettingsGlyph.make("star", skin.muted()));
            }
        }
    }

    private void setRegionLit(boolean on, boolean animate) {
        if (regionBadge == null) return;
        if (animate) {
            regionLit = on;
            regionBadge.set(on, true);
        } else if (regionLit != on) {
            regionLit = on;
            regionBadge.set(on, false);
        }
    }

    private void pickCountry() {
        Panel panel = Panel.with(this, skin, "Country").compact();
        final String current = Margy.iso();
        for (String[] country : Margy.COUNTRIES) {
            final String iso = country[Margy.ISO];
            panel.option(name(country) + "  \u00B7  " + iso.toUpperCase(Locale.ROOT),
                    iso.equals(current), false, new Panel.Click() {
                        @Override public void on() {
                            boolean changed = !iso.equals(Margy.iso());
                            Margy.setIso(iso);
                            refresh();
                            if (changed) restartNotice();
                        }
                    });
        }
        panel.quiet("Cancel", null).show();
    }

    private void pickIcon() {
        final String current = Launcher.chosen();
        LinearLayout tiles = new LinearLayout(this);
        tiles.setOrientation(LinearLayout.HORIZONTAL);
        tiles.setPadding(dp(2), dp(4), dp(2), dp(4));

        final Panel panel = Panel.with(this, skin, "App icon").compact().view(tiles);
        for (final String key : Shots.KEYS) {
            View tile = iconTile(key, key.equals(current), new Runnable() {
                @Override public void run() {
                    boolean changed = !key.equals(Launcher.chosen());
                    Launcher.choose(SettingsActivity.this, key);
                    refresh();
                    panel.close();
                    if (changed) restartNotice();
                }
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            params.setMargins(dp(5), 0, dp(5), 0);
            tiles.addView(tile, params);
        }
        panel.quiet("Cancel", null).show();
    }

    private View iconTile(final String key, boolean selected, final Runnable action) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setPadding(dp(8), dp(12), dp(8), dp(10));

        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(22));
        background.setColor(selected ? accentTonal() : skin.card);
        if (selected) background.setStroke(dp(2), Accent.colour());
        tile.setBackground(background);
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setContentDescription(iconName(key));

        ImageView art = new ImageView(this);
        art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Bitmap bitmap = Launcher.preview(key);
        if (bitmap != null) {
            art.setImageBitmap(Bitmap.createScaledBitmap(bitmap, dp(84), dp(84), true));
        }
        tile.addView(art, new LinearLayout.LayoutParams(dp(84), dp(84)));

        TextView name = new TextView(this);
        name.setText(iconName(key));
        name.setTextColor(selected ? onAccent() : skin.text);
        name.setTextSize(SP, 13);
        name.setTypeface(medium());
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(8), 0, 0);
        tile.addView(name);

        Motion.press(tile);
        tile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        return tile;
    }

    // ------------------------------------------------------------- pieces

    private View icon(String name, boolean toggle, int sizeDp) {
        Drawable vector = SettingsGlyph.make(name, 0xFFFFFFFF);
        if (vector == null) vector = SettingsGlyph.make("star", 0xFFFFFFFF);
        int accent = Accent.colour();
        int tonal = skin.card;
        int ink = Accent.colour();
        Expressive.Badge badge = toggle
                ? new Expressive.Badge(this, shapeFor(name), vector, sizeDp,
                        Expressive.mix(skin.card, skin.text, 0.14f), accent,
                        skin.muted(), onAccent())
                : new Expressive.Badge(this, shapeFor(name), vector, sizeDp,
                        tonal, tonal, ink, ink);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        size.rightMargin = dp(16);
        badge.setLayoutParams(size);
        return badge;
    }

    private static int shapeFor(String name) {
        if ("language".equals(name)) return Expressive.COOKIE9;
        if ("block".equals(name)) return Expressive.CLOVER4;
        if ("visibility_off".equals(name)) return Expressive.SUNNY;
        if ("image".equals(name)) return Expressive.FLOWER6;
        if ("star".equals(name)) return Expressive.PENTAGON;
        return (name.hashCode() & 0x7FFFFFFF) % Expressive.KINDS;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(4), dp(20), dp(4));
        row.setMinimumHeight(dp(56));
        Motion.press(row);
        return row;
    }

    private TextView label(String value) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(skin.text);
        view.setTextSize(SP, 16);
        view.setIncludeFontPadding(false);
        view.setPadding(0, 0, dp(12), 0);
        return view;
    }

    private TextView detail(String value) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(skin.muted());
        view.setTextSize(SP, 13);
        view.setIncludeFontPadding(false);
        return view;
    }

    private LinearLayout.LayoutParams grow() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private View sized(View view, int height) {
        view.setMinimumHeight(dp(Math.max(56, height)));
        view.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return view;
    }

    private View wrap(View card) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), 0, dp(12), dp(6));
        if (!(card instanceof Expressive.Group)) {
            LinearLayout single = new Expressive.Group(this, skin.card,
                    Accent.colour());
            single.addView(card);
            card = single;
        }
        box.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return box;
    }

    private View chevron() {
        ImageView view = new ImageView(this);
        view.setImageDrawable(SettingsGlyph.make("chevron_right", skin.muted()));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(24), dp(24));
        params.leftMargin = dp(8);
        view.setLayoutParams(params);
        return view;
    }

    private int accentInk() {
        return Accent.colour();
    }

    private int accentTonal() {
        return Accent.colour();
    }

    private View reloadBanner() {
        LinearLayout banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.HORIZONTAL);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        banner.setPadding(dp(16), dp(10), dp(10), dp(10));
        GradientDrawable background = new GradientDrawable();
        background.setColor(skin.card);
        background.setCornerRadius(dp(20));
        background.setStroke(dp(1), (skin.muted() & 0x00FFFFFF) | 0x55000000);
        banner.setBackground(background);
        banner.setElevation(dp(8));

        TextView message = new TextView(this);
        message.setText("Reinicie o aplicativo para aplicar completamente as alterações.");
        message.setTextColor(skin.text);
        message.setTextSize(SP, 13);
        message.setIncludeFontPadding(false);
        LinearLayout.LayoutParams messageParams = grow();
        messageParams.rightMargin = dp(10);
        banner.addView(message, messageParams);

        TextView reload = new TextView(this);
        reload.setText("Reload");
        reload.setTextColor(onAccent());
        reload.setTextSize(SP, 14);
        reload.setTypeface(medium());
        reload.setGravity(Gravity.CENTER);
        reload.setPadding(dp(16), dp(10), dp(16), dp(10));
        reload.setContentDescription("Reload the app to apply settings");
        GradientDrawable button = new GradientDrawable();
        button.setColor(Accent.colour());
        button.setCornerRadius(dp(16));
        reload.setBackground(button);
        Motion.press(reload);
        reload.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { reloadApp(); }
        });
        banner.addView(reload);
        banner.setVisibility(View.GONE);
        return banner;
    }

    private void updateReloadBannerLayout() {
        boolean visible = reloadBanner != null && reloadBanner.getVisibility() == View.VISIBLE;
        if (pageColumn != null) {
            pageColumn.setPadding(0, systemTopInset, 0,
                    systemBottomInset + (visible ? dp(84) : 0));
        }
        if (reloadBanner != null
                && reloadBanner.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams params =
                    (FrameLayout.LayoutParams) reloadBanner.getLayoutParams();
            params.bottomMargin = systemBottomInset + dp(12);
            reloadBanner.setLayoutParams(params);
        }
    }

    private void restartNotice() {
        if (reloadBanner == null) return;
        reloadBanner.setVisibility(View.VISIBLE);
        updateReloadBannerLayout();
    }

    private void reloadApp() {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
            if (launch == null) {
                recreate();
                return;
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            int flags = PendingIntent.FLAG_CANCEL_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent restart = PendingIntent.getActivity(this, 0, launch, flags);
            AlarmManager alarm = (AlarmManager) getSystemService(ALARM_SERVICE);
            if (alarm == null) {
                startActivity(launch);
                finishAffinity();
                return;
            }
            alarm.set(AlarmManager.ELAPSED_REALTIME,
                    SystemClock.elapsedRealtime() + 600L, restart);
            finishAffinity();
            android.os.Process.killProcess(android.os.Process.myPid());
        } catch (Throwable error) {
            Diary.note("reload: " + error);
            try { recreate(); } catch (Throwable ignored) {}
        }
    }

    private int onAccent() {
        int colour = Accent.colour();
        int red = (colour >> 16) & 0xFF, green = (colour >> 8) & 0xFF, blue = colour & 0xFF;
        int brightness = (red * 299 + green * 587 + blue * 114) / 1000;
        return brightness > 150 ? 0xFF1C2C24 : 0xFFFFFFFF;
    }

    private static Typeface medium() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static String iconName(String key) {
        if (key == null || key.length() == 0) return "TikTok";
        if ("night".equals(key)) return "Dark";
        if ("light".equals(key)) return "Light";
        return "Xeno";
    }

    private static String name(String[] country) {
        try {
            Locale englishUS = Locale.US;
            Locale where = new Locale("", country[Margy.ISO].toUpperCase(Locale.ROOT));
            String translated = where.getDisplayCountry(englishUS);
            if (translated != null && !translated.isEmpty()) return translated;
        } catch (Throwable ignored) {
            // fall through to the table's own name
        }
        return country[Margy.LABEL];
    }

    /** The country in flag emoji, from its two letters. */
    private static String flag(String iso) {
        String upper = iso.toUpperCase(Locale.ROOT);
        if (upper.length() != 2) return "\uD83C\uDF10";
        int first = 0x1F1E6 + (upper.charAt(0) - 'A');
        int second = 0x1F1E6 + (upper.charAt(1) - 'A');
        return new String(Character.toChars(first)) + new String(Character.toChars(second));
    }

    // ------------------------------------------------- called by dead template code

    /** AccountAppearance asks the screen on top to redraw; this screen has nothing to redraw. */
    public void accountAppearanceChanged() {}

    /** What a switch row changes. */
    private interface Setting {
        void set(boolean on);
    }
}
