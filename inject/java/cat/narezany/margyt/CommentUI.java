package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.text.Editable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.ImageSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Locale;

/**
 * The refined comments screen.
 *
 * TikTok's cells are kept: they carry the real reply, like and author taps,
 * and replacing them would replace those taps too.  This only changes what
 * they look like, and adds the two things the cells do not have: the little
 * time beside the name and a share button.  The input is native as well; it is
 * dressed as a pill and the red send button is left where TikTok put it.
 */
final class CommentUI {

    private CommentUI() {}

    private static final int TAG_PLUS = 0x43554950;      // C U I P
    private static final int TAG_PLUS_STATE = 0x43554951;
    private static final int TAG_CELL = 0x43554943;
    private static final int TAG_MORE_TEXT = 0x4355494D;
    private static final int TAG_MORE_ICON = 0x4355494E;
    private static final int TAG_MORE_HIDE = 0x43554948;
    private static final int TAG_MORE_HIDE_ICON = 0x4355494A;
    private static final int TAG_MORE_DIVIDER = 0x43554942;
    private static final int TAG_TOOLBAR = 0x43554954;
    private static final int TAG_HEADER_TITLE = 0x43554957;
    private static final int TAG_HEADER_FILTER = 0x43554946;
    private static final int TAG_DETACH = 0x43554944;
    private static final int TAG_WATCH = 0x43554941;
    private static final int TAG_SHARE = 0x43554953;
    private static final int TAG_MORE_INLINE = 0x4355494F;
    private static final int TAG_MORE_LABEL = 0x4355494C;
    private static final int TAG_MORE_ARROW = 0x43554952;
    private static final int TAG_MORE_NATIVE = 0x4355494B;
    private static final int TAG_SEPARATOR = 0x43554956;
    private static final int TAG_INPUT_BG = 0x43554958;
    private static final int TAG_FIT_PENDING = 0x43554959;
    private static final int TAG_FIT_DONE = 0x4355495B;
    private static final int TAG_PLUS_CLICK = 0x4355495C;
    private static final int TAG_MORE_CLICK = 0x4355495D;
    private static final int TAG_DECOR_CLEAN = 0x4355495E;
    private static final int TAG_INPUT_LOOK = 0x4355495A;

    private static WeakReference<View> compactInput = new WeakReference<View>(null);
    private static WeakReference<View> expandedInput = new WeakReference<View>(null);
    private static WeakReference<View> sendButton = new WeakReference<View>(null);
    private static WeakReference<View> moreList = new WeakReference<View>(null);
    private static WeakReference<View> installedRoot = new WeakReference<View>(null);
    private static ViewTreeObserver.OnGlobalLayoutListener layoutListener;
    private static boolean refreshQueued;
    private static final HashMap<String, Integer> ids = new HashMap<String, Integer>();

    /** The input and header sit past the list, which is too deep for a walk. */
    private static View byId(View root, String name) {
        if (root == null) return null;
        try {
            Integer known = ids.get(name);
            int id = known == null ? 0 : known.intValue();
            if (id == 0) {
                Context context = root.getContext();
                id = context.getResources().getIdentifier(name, "id",
                        context.getPackageName());
                ids.put(name, Integer.valueOf(id));
            }
            return id == 0 ? null : root.findViewById(id);
        } catch (Throwable ignored) {
            return null;
        }
    }

    static void apply(View cell, Object model) {
        if (cell == null) return;
        Context context = cell.getContext();
        Skin skin;
        int accent;
        try {
            skin = Skin.remembered(context);
            accent = Accent.colour();
        } catch (Throwable error) {
            Diary.note("comment ui colours: " + error);
            return;
        }
        try {
            styleCell(cell, model, context, skin, accent);
        } catch (Throwable error) {
            Diary.note("comment ui cell: " + error);
        }
        try {
            attach(cell, context);
        } catch (Throwable error) {
            Diary.note("comment ui input: " + error);
        }
    }

    // ------------------------------------------------------------- the cell

    private static void styleCell(View cell, Object model, Context context, Skin skin, int accent) {
        int text = skin.text;
        int muted = skin.muted();
        int card = skin.card;
        int tonal = Expressive.mix(card, text, 0.10f);
        int line = Expressive.mix(card, text, 0.18f);
        int ripple = accent;

        View title = find(cell, "title", 24, 160);
        View date = find(cell, "eow", 24, 160);
        if (title instanceof TextView) {
            TextView name = (TextView) title;
            name.setTextColor(text);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            name.setAllCaps(false);
            name.setIncludeFontPadding(false);
            if (date instanceof TextView) {
                CharSequence time = ((TextView) date).getText();
                String clock = time == null ? "" : time.toString().trim();
                CharSequence currentText = name.getText();
                String current = currentText == null ? "" : currentText.toString();
                if (clock.length() > 0) {
                    String tail = "  " + clock;
                    if (!current.endsWith(tail)) {
                        SpannableStringBuilder shown = new SpannableStringBuilder(
                                currentText == null ? "" : currentText);
                        int at = shown.length();
                        shown.append(tail);
                        shown.setSpan(new ForegroundColorSpan(muted), at + 2, shown.length(),
                                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                        shown.setSpan(new RelativeSizeSpan(0.70f), at + 2, shown.length(),
                                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                        name.setText(shown);
                    }
                }
                ((TextView) date).setVisibility(View.GONE);
            }
        }

        View body = find(cell, "f5p", 24, 200);
        if (body instanceof TextView) {
            TextView words = (TextView) body;
            words.setTextColor(text);
            words.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
            words.setIncludeFontPadding(false);
        }

        View reply = find(cell, "enn", 24, 220);
        if (reply instanceof TextView) {
            pill((TextView) reply, context, tonal, ripple, text, 10.5f, 6, 4, true);
            ViewGroup.LayoutParams replyParams = reply.getLayoutParams();
            if (replyParams != null) {
                boolean changed = replyParams.width != ViewGroup.LayoutParams.WRAP_CONTENT;
                replyParams.width = ViewGroup.LayoutParams.WRAP_CONTENT;
                if (replyParams instanceof LinearLayout.LayoutParams) {
                    LinearLayout.LayoutParams linear = (LinearLayout.LayoutParams) replyParams;
                    if (linear.weight != 0) {
                        linear.weight = 0;
                        changed = true;
                    }
                }
                if (changed) reply.setLayoutParams(replyParams);
            }
        }

        View replyTo = find(cell, "tv_reply_to_reply", 24, 220);
        if (replyTo instanceof TextView) {
            TextView to = (TextView) replyTo;
            to.setTextColor(muted);
            to.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            to.setAllCaps(false);
        }
        View arrow = find(cell, "mi9", 26, 220);
        if (arrow instanceof ImageView) {
            ((ImageView) arrow).setColorFilter(muted, PorterDuff.Mode.SRC_IN);
        }

        View likeBox = find(cell, "g8v", 24, 200);
        View like = find(cell, "neb", 24, 200);
        View likeCount = find(cell, "tv_like_count", 24, 200);
        // "Liked by the author" is a native label that sits on the right of
        // the row, right on top of the like button.  Move it to the left of
        // the reactions instead of on top of them.
        View relation = find(cell, "tv_relation_label", 24, 220);
        if (relation != null && relation.getVisibility() == View.VISIBLE
                && likeBox != null && relation.getParent() == likeBox.getParent()) {
            int shift = likeBox.getLeft() - relation.getRight() - dp(context, 10);
            if (shift < 0 && Math.abs(relation.getTranslationX() - shift) > 0.5f) {
                relation.setTranslationX(shift);
            }
        }
        // Nothing else may sit on the reactions either: anything that shares
        // the row and overlaps them is moved to the left of them.
        if (likeBox != null && likeBox.getParent() instanceof ViewGroup) {
            ViewGroup row = (ViewGroup) likeBox.getParent();
            for (int i = 0; i < row.getChildCount(); i++) {
                View child = row.getChildAt(i);
                if (child == likeBox || child.getVisibility() != View.VISIBLE) continue;
                if (child.getRight() <= likeBox.getLeft()
                        || child.getLeft() >= likeBox.getRight()) continue;
                if (child.getBottom() <= likeBox.getTop()
                        || child.getTop() >= likeBox.getBottom()) continue;
                float shift = likeBox.getLeft() - child.getRight() - dp(context, 10);
                if (Math.abs(child.getTranslationX() - shift) > 0.5f) {
                    child.setTranslationX(shift);
                }
            }
        }
        if (like instanceof TextView) {
            TextView heart = (TextView) like;
            heart.setBackground(Expressive.tile(context, Color.TRANSPARENT, ripple,
                    dp(context, 24), dp(context, 24), dp(context, 24)));
            heart.setPadding(0, 0, 0, 0);
            heart.setMinWidth(0);
            heart.setMinimumWidth(0);
            heart.setMinHeight(0);
            heart.setMinimumHeight(0);
        }
        // The heart icons (mbj, m4s) are native state views: one is the
        // outline, the other the filled heart.  Recolouring one of them
        // drew both on top of each other, so they are left alone.
        if (likeCount instanceof TextView) {
            TextView count = (TextView) likeCount;
            count.setTextColor(muted);
            count.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            count.setAllCaps(false);
        }

        View dislike = find(cell, "k1p", 24, 200);
        if (dislike != null) {
            dislike.setVisibility(View.VISIBLE);
            View icon = find(dislike, "mo1", 8, 40);
            if (icon instanceof ImageView) {
                ((ImageView) icon).setColorFilter(muted, PorterDuff.Mode.SRC_IN);
            }
        }

        View thread = find(cell, "ueo", 24, 220);
        if (thread != null) {
            thread.setBackgroundColor(line);
            thread.setVisibility(View.VISIBLE);
        }

        // The action row is laid out left to right.  The inline "view
        // replies" control is inserted at its start; the native reply pill
        // keeps its tap and moves along beside it.
        View actions = find(cell, "eoz", 24, 220);
        if (actions instanceof LinearLayout) {
            LinearLayout row = (LinearLayout) actions;
            if (row.getOrientation() != LinearLayout.HORIZONTAL) {
                row.setOrientation(LinearLayout.HORIZONTAL);
            }
            int wantedGravity = Gravity.START | Gravity.CENTER_VERTICAL;
            if (row.getGravity() != wantedGravity) row.setGravity(wantedGravity);
            if (!row.getClipChildren()) row.setClipChildren(true);
            if (!row.getClipToPadding()) row.setClipToPadding(true);
            if (row.getPaddingLeft() != 0 || row.getPaddingRight() != 0) {
                row.setPadding(0, row.getPaddingTop(), 0, row.getPaddingBottom());
            }
        }
        cell.setTag(TAG_CELL, Boolean.TRUE);
        cell.setTag(TAG_FIT_DONE, null);
        requestFit(cell);
    }

    /**
     * Geometry is only available after a layout, so coalesce the one fit
     * each cell needs instead of re-fitting every cell on every global
     * layout (which itself requests another layout and kept the phone hot).
     */
    private static void requestFit(final View cell) {
        if (cell == null || cell.getTag(TAG_FIT_DONE) != null
                || cell.getTag(TAG_FIT_PENDING) != null) return;
        cell.setTag(TAG_FIT_PENDING, Boolean.TRUE);
        cell.post(new Runnable() {
            @Override public void run() {
                cell.setTag(TAG_FIT_PENDING, null);
                if (Comments.isNewUiEnabled()) {
                    fitActions(cell, cell.getContext());
                    cell.setTag(TAG_FIT_DONE, Boolean.TRUE);
                }
            }
        });
    }

    /**
     * Keep the reply/inline-replies group in the space to the left of the
     * reaction cluster.  The native row is allowed to grow over the like and
     * dislike buttons, which is what made the reply pill cover them.
     */
    private static void fitActions(View cell, Context context) {
        try {
            View actions = find(cell, "eoz", 24, 220);
            View likes = find(cell, "g8v", 24, 200);
            if (!(actions instanceof LinearLayout) || likes == null) return;
            if (actions.getParent() == null || actions.getParent() != likes.getParent()) return;
            int likeLeft = likes.getLeft();
            int actionLeft = actions.getLeft();
            if (likeLeft <= 0 || actionLeft < 0) return;
            int available = likeLeft - actionLeft - dp(context, 8);
            if (available < dp(context, 140)) return;

            LinearLayout row = (LinearLayout) actions;
            int natural = row.getPaddingLeft() + row.getPaddingRight();
            for (int i = 0; i < row.getChildCount(); i++) {
                View child = row.getChildAt(i);
                if (child.getVisibility() == View.GONE) continue;
                int measured = child.getMeasuredWidth();
                if (measured <= 0) measured = child.getWidth();
                natural += measured;
                ViewGroup.LayoutParams params = child.getLayoutParams();
                if (params instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams margin = (ViewGroup.MarginLayoutParams) params;
                    natural += margin.leftMargin + margin.rightMargin;
                }
            }
            if (natural <= 0) return;
            int width = available;
            ViewGroup.LayoutParams params = row.getLayoutParams();
            if (params != null && params.width != width) {
                params.width = width;
                row.setLayoutParams(params);
            }
            int wantedGravity = Gravity.START | Gravity.CENTER_VERTICAL;
            if (row.getGravity() != wantedGravity) row.setGravity(wantedGravity);
            if (!row.getClipChildren()) row.setClipChildren(true);
            if (!row.getClipToPadding()) row.setClipToPadding(true);
            if (row.getPaddingLeft() != 0 || row.getPaddingRight() != 0) {
                row.setPadding(0, row.getPaddingTop(), 0, row.getPaddingBottom());
            }
            View reply = find(cell, "enn", 24, 220);
            if (reply != null) {
                ViewGroup.LayoutParams replyParams = reply.getLayoutParams();
                if (replyParams != null) {
                    boolean changed = replyParams.width != ViewGroup.LayoutParams.WRAP_CONTENT;
                    replyParams.width = ViewGroup.LayoutParams.WRAP_CONTENT;
                    if (replyParams instanceof LinearLayout.LayoutParams) {
                        LinearLayout.LayoutParams linear = (LinearLayout.LayoutParams) replyParams;
                        if (linear.weight != 0) {
                            linear.weight = 0;
                            changed = true;
                        }
                    }
                    if (changed) reply.setLayoutParams(replyParams);
                }
            }
            shrinkLabels(row, reply, available, context);
        } catch (Throwable error) {
            Diary.note("comment actions fit: " + error);
        }
    }

    /**
     * The inline "view replies" pill and the native reply pill share one
     * narrow strip in a nested thread.  When they did not fit, the reply
     * label was cut to "От..." -- so the two labels are scaled down together
     * until both fit, instead of one of them being clipped.
     */
    private static void shrinkLabels(LinearLayout row, View reply, int available,
                                     Context context) {
        View inline = findKeyed(row, TAG_MORE_INLINE, 3);
        if (inline == null || !(reply instanceof TextView)) return;
        View label = findKeyed(inline, TAG_MORE_LABEL, 2);
        if (!(label instanceof TextView)) return;
        TextView more = (TextView) label;
        TextView answer = (TextView) reply;

        // Start from the reference sizes: a recycled row may carry a shrunk
        // label from its previous binding.
        float moreSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 9.5f,
                context.getResources().getDisplayMetrics());
        float answerSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 10.5f,
                context.getResources().getDisplayMetrics());
        setTextSizePx(more, moreSize);
        setTextSizePx(answer, answerSize);

        int fixed = inline.getPaddingLeft() + inline.getPaddingRight()
                + answer.getPaddingLeft() + answer.getPaddingRight();
        ViewGroup.LayoutParams inlineParams = inline.getLayoutParams();
        if (inlineParams instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams margin = (ViewGroup.MarginLayoutParams) inlineParams;
            fixed += margin.leftMargin + margin.rightMargin;
        }
        float text = more.getPaint().measureText(String.valueOf(more.getText()))
                + answer.getPaint().measureText(String.valueOf(answer.getText()));
        float room = available - fixed;
        if (room <= 0 || text <= 0 || text <= room) return;

        float scale = room / text;
        float minMore = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 8f,
                context.getResources().getDisplayMetrics());
        float minAnswer = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 9f,
                context.getResources().getDisplayMetrics());
        float newMore = Math.max(minMore, moreSize * scale);
        float newAnswer = Math.max(minAnswer, answerSize * scale);
        // Clamping can push the pair over the room again; take it off the
        // inline label first, because the reply label has to stay readable.
        float now = more.getPaint().measureText(String.valueOf(more.getText()))
                * (newMore / moreSize)
                + answer.getPaint().measureText(String.valueOf(answer.getText()))
                * (newAnswer / answerSize);
        if (now > room) {
            float spare = (now - room) / Math.max(1f, more.getPaint().measureText(
                    String.valueOf(more.getText())) * (newMore / moreSize));
            newMore = Math.max(minMore, newMore - spare);
        }
        more.setTextSize(TypedValue.COMPLEX_UNIT_PX, newMore);
        answer.setTextSize(TypedValue.COMPLEX_UNIT_PX, newAnswer);
    }

    /** Write a text size only when it really changed, to spare a layout. */
    private static void setTextSizePx(TextView view, float size) {
        if (view == null) return;
        if (Math.abs(view.getTextSize() - size) > 0.5f) {
            view.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        }
    }

    private static void nativeMenu(Object cell) {
        // The build wraps the row's native long press; that is the listener
        // TikTok's own action menu hangs off.  Reflection is only a fallback
        // for a release that does not have the wrapper.
        if (Comments.openNativeMenu(cell)) return;
        try {
            java.lang.reflect.Method method = cell.getClass().getMethod("k8");
            method.setAccessible(true);
            method.invoke(cell);
        } catch (Throwable error) {
            Diary.note("comment share: " + error);
        }
    }

    // ------------------------------------------------------------ input pill

    private static void attach(final View cell, final Context context) {
        // On the first bind the row is still detached, so getRootView() is the
        // row, not the window.  Posting lets the read happen once the sheet is
        // attached and the input exists.
        if (cell.isAttachedToWindow()) {
            attachNow(cell, context);
            return;
        }
        cell.post(new Runnable() {
            @Override public void run() {
                attachNow(cell, context);
            }
        });
    }

    private static void attachNow(View cell, Context context) {
        View root = cell.getRootView();
        if (root == null) return;
        installLayout(root);
        refresh(root);
    }

    private static void installLayout(final View root) {
        View old = installedRoot.get();
        if (old == root && layoutListener != null) return;
        removeLayout();
        installedRoot = new WeakReference<View>(root);
        layoutListener = new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override public void onGlobalLayout() {
                if (!Comments.isNewUiEnabled()) return;
                // One pass per frame, and not inside the layout itself: the
                // sheet is laid out many times while the keyboard animates,
                // and walking it on every pass is what made it lag and heat.
                if (refreshQueued) return;
                refreshQueued = true;
                root.post(new Runnable() {
                    @Override public void run() {
                        refreshQueued = false;
                        if (Comments.isNewUiEnabled() && root.isAttachedToWindow()) {
                            refresh(root);
                        }
                    }
                });
            }
        };
        try {
            root.getViewTreeObserver().addOnGlobalLayoutListener(layoutListener);
        } catch (Throwable error) {
            Diary.note("comment ui layout: " + error);
        }
    }

    private static void removeLayout() {
        View root = installedRoot.get();
        ViewTreeObserver observer = root == null ? null : root.getViewTreeObserver();
        if (observer != null && layoutListener != null && observer.isAlive()) {
            try {
                observer.removeOnGlobalLayoutListener(layoutListener);
            } catch (Throwable ignored) {
            }
        }
        installedRoot = new WeakReference<View>(null);
        layoutListener = null;
        refreshQueued = false;
    }

    private static void refresh(View root) {
        if (!Comments.isNewUiEnabled()) return;
        try {
            Context context = root.getContext();
            Skin skin = Skin.remembered(context);
            int accent = Accent.colour();

            // Reuse the composer we already found: walking the 8k-node view
            // tree on every global layout was expensive and ran while the
            // sheet was animating.  A weak reference is revalidated by
            // geometry and replaced only when it is really gone.
            View compact = compactInput.get();
            if (!validInput(compact, context)) compact = findInput(root, "i3s");
            if (compact != null) {
                compactInput = new WeakReference<View>(compact);
                watchDetach(compact);
                styleContainer(compact, false, context, skin, accent);
            }
            View expanded = expandedInput.get();
            if (!validInput(expanded, context)) expanded = findInput(root, "lhd");
            if (expanded != null) {
                expandedInput = new WeakReference<View>(expanded);
                styleContainer(expanded, true, context, skin, accent);
            }
            View send = live(sendButton, root, "d1b");
            if (send != null) sendButton = new WeakReference<View>(send);

            styleToolbar(root, context, skin, accent);
            styleHeader(root, context, skin);
            styleMoreRows(root, context, skin, accent);
            updatePlus();
        } catch (Throwable error) {
            Diary.note("comment ui refresh: " + error);
        }
    }

    /**
     * The sheet has more than one view carrying the composer's id during a
     * transition.  The real composer is the short, full-width row; the other
     * one can be the whole page.  Pick by geometry instead of by first match,
     * or its background paints the entire comment list.
     */
    private static boolean validInput(View view, Context context) {
        if (view == null || !view.isAttachedToWindow()
                || view.getVisibility() != View.VISIBLE) return false;
        int minHeight = dp(context, 40);
        int maxHeight = (int) (context.getResources().getDisplayMetrics().heightPixels * 0.35f);
        int width = context.getResources().getDisplayMetrics().widthPixels;
        int height = view.getHeight();
        return height >= minHeight && height <= maxHeight
                && view.getWidth() >= (int) (width * 0.7f);
    }

    private static View findInput(View root, String name) {
        if (root == null) return null;
        Context context = root.getContext();
        int id = inputId(context, name);
        if (id == 0) return null;
        int minHeight = dp(context, 40);
        int maxHeight = (int) (context.getResources().getDisplayMetrics().heightPixels * 0.35f);
        int width = context.getResources().getDisplayMetrics().widthPixels;
        View[] best = new View[] {null};
        int[] bestHeight = new int[] {Integer.MAX_VALUE};
        findInput(root, id, minHeight, maxHeight, (int) (width * 0.7f),
                best, bestHeight, new int[] {8000});
        return best[0];
    }

    private static int inputId(Context context, String name) {
        Integer known = ids.get(name);
        int id = known == null ? 0 : known.intValue();
        if (id == 0) {
            id = context.getResources().getIdentifier(name, "id", context.getPackageName());
            if (id != 0) ids.put(name, Integer.valueOf(id));
        }
        return id;
    }

    private static void findInput(View view, int id, int minHeight, int maxHeight,
                                  int minWidth, View[] best, int[] bestHeight, int[] budget) {
        if (view == null || budget[0]-- <= 0) return;
        if (view.getId() == id && view.getVisibility() == View.VISIBLE
                && view.isAttachedToWindow()
                && view.getHeight() >= minHeight && view.getHeight() <= maxHeight
                && view.getWidth() >= minWidth) {
            if (view.getHeight() < bestHeight[0]) {
                best[0] = view;
                bestHeight[0] = view.getHeight();
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                findInput(group.getChildAt(i), id, minHeight, maxHeight,
                        minWidth, best, bestHeight, budget);
            }
        }
    }

    private static View live(WeakReference<View> known, View root, String name) {
        View view = known.get();
        if (view != null && view.isAttachedToWindow()) return view;
        return byId(root, name);
    }

    private static void watchDetach(final View compact) {
        if (compact.getTag(TAG_DETACH) != null) return;
        compact.setTag(TAG_DETACH, Boolean.TRUE);
        compact.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { }
            @Override public void onViewDetachedFromWindow(View v) {
                removeLayout();
                refreshQueued = false;
                compactInput = new WeakReference<View>(null);
                expandedInput = new WeakReference<View>(null);
                sendButton = new WeakReference<View>(null);
                moreList = new WeakReference<View>(null);
            }
        });
    }

    private static void styleContainer(View container, boolean big, Context context,
                                       Skin skin, int accent) {
        if (container == null) return;
        // Run every pass: TikTok inflates the native icons and the plus
        // parent lazily, so a one-shot tag would freeze a half-built row.
        {
            int card = skin.card;
            int text = skin.text;
            int muted = skin.muted();
            int ripple = accent;

            // The reference is one inset pill: the avatar, the hint and the
            // plus all live inside it.  Drawing the shape on the full-width
            // row with an inset keeps the native children (and the avatar
            // that sits beside the editor) in place, but visually inside.
            // Every setter below is guarded: when the same values are
            // written on each global layout Android invalidates and requests
            // another layout, which is what made the sheet hot and laggy.
            if (container.getBackground() != null) container.setBackground(null);
            transparentBackground(container);
            if (container instanceof FrameLayout) {
                View backdrop = findKeyed(container, TAG_INPUT_BG, 1);
                if (!(backdrop instanceof View)) {
                    backdrop = new View(context);
                    backdrop.setTag(TAG_INPUT_BG, Boolean.TRUE);
                    backdrop.setClickable(false);
                    backdrop.setFocusable(false);
                }
                // The expanded container also holds the native toolbar below
                // the editor.  The pill is only the editor row, so pin it to
                // 58dp at the top: a MATCH_PARENT child would either stretch
                // the wrap_content row over the list or paint the toolbar.
                // The app moves the whole composer up and down as the field
                // fills, so the pill is placed against the keyboard instead
                // of against the row: the gap below it stays the same whether
                // the field is empty or has a letter in it.
                int pillHeight = dp(context, 58);
                int side = dp(context, 12);
                int top = big ? pillOffset(container, pillHeight, context) : 0;
                FrameLayout.LayoutParams backdropParams =
                        backdrop.getLayoutParams() instanceof FrameLayout.LayoutParams
                                ? (FrameLayout.LayoutParams) backdrop.getLayoutParams() : null;
                if (backdropParams == null
                        || backdropParams.width != ViewGroup.LayoutParams.MATCH_PARENT
                        || backdropParams.height != pillHeight
                        || backdropParams.leftMargin != side
                        || backdropParams.rightMargin != side
                        || backdropParams.topMargin != top
                        || backdropParams.gravity != Gravity.TOP) {
                    backdropParams = new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, pillHeight);
                    backdropParams.leftMargin = side;
                    backdropParams.rightMargin = side;
                    backdropParams.topMargin = top;
                    backdropParams.gravity = Gravity.TOP;
                    backdrop.setLayoutParams(backdropParams);
                }
                if (backdrop.getBackground() == null) {
                    int inputFill = Expressive.mix(card, text, 0.09f);
                    backdrop.setBackground(Expressive.tile(context, inputFill, ripple,
                            dp(context, 28), dp(context, 28), dp(context, 28)));
                }
                if (((ViewGroup) container).indexOfChild(backdrop) != 0) {
                    if (backdrop.getParent() == container) {
                        ((ViewGroup) container).removeView(backdrop);
                    }
                    ((ViewGroup) container).addView(backdrop, 0);
                }
            } else if (container.getBackground() == null) {
                int inputFill = Expressive.mix(card, text, 0.09f);
                Drawable inputTile = Expressive.tile(context, inputFill, ripple,
                        dp(context, 28), dp(context, 28), dp(context, 28));
                container.setBackground(new InsetDrawable(inputTile,
                        dp(context, 12), 0, dp(context, 12), 0));
            }

            View lhm = find(container, "lhm", 12, 120);
            if (lhm != null && lhm.getBackground() != null) lhm.setBackground(null);
            transparentBackground(lhm);
            clearForeground(lhm);
            clearForeground(container);
            View topLine = find(container, "ek8", 12, 120);
            if (topLine != null && topLine.getVisibility() != View.GONE) {
                topLine.setVisibility(View.GONE);
            }
            View b0h = find(container, "b0h", 12, 140);
            if (b0h != null && b0h.getBackground() != null) b0h.setBackground(null);
            transparentBackground(b0h);
            clearForeground(b0h);

            // Native layers that used to paint a second, full-width card
            // behind the pill (and the green send/attachment morph).
            View shell = find(container, "ejp", 12, 120);
            if (shell != null && shell.getBackground() != null) shell.setBackground(null);
            transparentBackground(shell);
            clearForeground(shell);
            // The expanded composer's parent constraint is the thing that
            // actually carries the full 289px card on this build; clear it
            // only while it is a short row, never the sheet page.  One step
            // higher sits the bar the app paints under the composer when it
            // takes the focus, and that bar is what framed the pill.
            android.view.ViewParent parent = container.getParent();
            for (int level = 0; level < 3 && parent instanceof View; level++) {
                View parentView = (View) parent;
                int height = parentView.getHeight();
                if (parentView.getBackground() != null && height > 0
                        && height <= dp(context, 380)) {
                    parentView.setBackground(null);
                    transparentBackground(parentView);
                }
                clearForeground(parentView);
                parent = parentView.getParent();
            }
            View outer = find(container, "eka", 12, 120);
            if (outer != null && outer.getBackground() != null) outer.setBackground(null);
            transparentBackground(outer);
            clearForeground(outer);
            View morph = find(container, "i1p", 12, 120);
            if (morph != null && morph.getBackground() != null) morph.setBackground(null);
            transparentBackground(morph);
            clearForeground(morph);
            View editorBox = find(container, "ldo", 12, 140);
            if (editorBox != null && editorBox.getBackground() != null) {
                editorBox.setBackground(null);
            }
            transparentBackground(editorBox);
            clearForeground(editorBox);

            View pillView = find(container, "n0q", 12, 160);
            if (pillView != null && pillView.getBackground() != null) {
                pillView.setBackground(null);
            }
            transparentBackground(pillView);
            clearForeground(pillView);
            View editor = find(container, "ek_", 12, 160);
            transparentBackground(editor);
            clearForeground(editor);

            View avatar = find(container, "ej8", 16, 180);
            if (avatar != null) {
                if (avatar.getPaddingLeft() != 0 || avatar.getPaddingTop() != 0
                        || avatar.getPaddingRight() != 0 || avatar.getPaddingBottom() != 0) {
                    avatar.setPadding(0, 0, 0, 0);
                }
                float wantedX = dp(context, 10);
                if (avatar.getTranslationX() != wantedX) avatar.setTranslationX(wantedX);
            }

            EditText edit = null;
            View editView = find(container, "ekb", 12, 180);
            if (editView instanceof EditText) {
                edit = (EditText) editView;
                if (edit.getBackground() != null) edit.setBackground(null);
                transparentBackground(edit);
                if (edit.getCurrentTextColor() != text) edit.setTextColor(text);
                android.content.res.ColorStateList hintColours = edit.getHintTextColors();
                if (hintColours == null || hintColours.getDefaultColor() != muted) {
                    edit.setHintTextColor(muted);
                }
                if (!TextUtils.equals(edit.getHint(), Text.COMMENT_HINT)) {
                    edit.setHint(Text.COMMENT_HINT);
                }
                float wantedSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 15f,
                        context.getResources().getDisplayMetrics());
                if (Math.abs(edit.getTextSize() - wantedSize) > 0.5f) {
                    edit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
                }
                if (edit.getIncludeFontPadding()) edit.setIncludeFontPadding(false);
                // The hint starts where the pill starts, not after an extra
                // native text inset.  Padding, rather than margins, works
                // whether the native input is a FrameLayout or a plain
                // ViewGroup.  The right inset keeps the hint clear of the
                // plus button.
                int left = dp(context, 65);
                int right = dp(context, 60);
                if (edit.getPaddingLeft() != left || edit.getPaddingRight() != right
                        || edit.getPaddingTop() != 0 || edit.getPaddingBottom() != 0) {
                    edit.setPadding(left, 0, right, 0);
                }
                // The native editor sits in a box of its own, and that box
                // moves when the composer grows.  The words have to stay on
                // the middle of the pill in every state, so the shift is
                // worked out from where the box really is.
                int pill = dp(context, 58);
                int editTop = offsetTop(edit, container);
                if (edit.getHeight() > 0 && editTop > -4000) {
                    float wanted = pill / 2f - (editTop + edit.getHeight() / 2f);
                    if (Math.abs(edit.getTranslationY() - wanted) > 0.5f) {
                        edit.setTranslationY(wanted);
                    }
                }
                int wantedGravity = Gravity.CENTER_VERTICAL | Gravity.START;
                if (edit.getGravity() != wantedGravity) edit.setGravity(wantedGravity);
                if (edit.getTextAlignment() != View.TEXT_ALIGNMENT_VIEW_START) {
                    edit.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
                }
                if (edit.getMaxLines() != 1) {
                    edit.setSingleLine(true);
                    edit.setMaxLines(1);
                }
                ViewGroup.LayoutParams editParams = edit.getLayoutParams();
                if (editParams != null) {
                    boolean changed = editParams.width != ViewGroup.LayoutParams.MATCH_PARENT
                            || editParams.height != ViewGroup.LayoutParams.MATCH_PARENT;
                    editParams.width = ViewGroup.LayoutParams.MATCH_PARENT;
                    editParams.height = ViewGroup.LayoutParams.MATCH_PARENT;
                    if (editParams instanceof ViewGroup.MarginLayoutParams) {
                        ViewGroup.MarginLayoutParams margin =
                                (ViewGroup.MarginLayoutParams) editParams;
                        if (margin.leftMargin != 0 || margin.rightMargin != 0) {
                            margin.leftMargin = 0;
                            margin.rightMargin = 0;
                            changed = true;
                        }
                    }
                    if (changed) edit.setLayoutParams(editParams);
                }
                watchText(edit);
            }

            View icons = find(container, "kki", 12, 180);
            if (icons != null) {
                if (icons.getVisibility() != View.GONE) icons.setVisibility(View.GONE);
                if (icons.getBackground() != null) icons.setBackground(null);
            }
            hideAll(container, "kki", 10);
            // The expanded toolbar is a sibling of the editor row and carries
            // its own native send button.  Hiding only inside the editor left
            // that second send arrow visible and fighting our plus.
            hideNativeSends(container);

            addPlus(container, big, context, skin, accent);
        }
    }






    private static void watchText(final EditText edit) {
        if (edit.getTag(TAG_WATCH) != null) return;
        edit.setTag(TAG_WATCH, Boolean.TRUE);
        edit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { updatePlus(); }
        });
    }

    private static void addPlus(final View container, final boolean big, Context context,
                                Skin skin, int accent) {
        View found = find(container, "eka", 12, 120);
        if (!(found instanceof ViewGroup)) {
            Log.d("MargyT", "plus: no eka");
            return;
        }
        final ViewGroup parent = (ViewGroup) found;
        final View existing = findKeyed(parent, TAG_PLUS, 3);
        final ImageButton plus;
        if (existing instanceof ImageButton) {
            plus = (ImageButton) existing;
        } else {
            plus = new ImageButton(context);
            plus.setTag(TAG_PLUS, Boolean.TRUE);
            plus.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            plus.setPadding(dp(context, 12), dp(context, 12),
                    dp(context, 12), dp(context, 12));
            plus.setBackground(Expressive.tile(context, Color.TRANSPARENT,
                    accent,
                    dp(context, 999), dp(context, 999), dp(context, 999)));
            // The control is pinned to the pill, not to the composer, whose
            // height changes when the keyboard opens.  Centring it in the
            // composer made the button jump by half a line on every keystroke.
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    dp(context, 44), dp(context, 44),
                    Gravity.END | Gravity.TOP);
            params.rightMargin = dp(context, 24);
            params.topMargin = dp(context, 7);
            parent.addView(plus, params);
            Log.d("MargyT", "plus added to " + parent.getClass().getSimpleName()
                    + " children=" + parent.getChildCount()
                    + " parentW=" + parent.getWidth());
            plus.post(new Runnable() {
                @Override public void run() {
                    int[] at = new int[2];
                    plus.getLocationOnScreen(at);
                    Log.d("MargyT", "plus at " + at[0] + "," + at[1]
                            + " size=" + plus.getWidth() + "x" + plus.getHeight()
                            + " vis=" + plus.getVisibility()
                            + " drawable=" + (plus.getDrawable() != null));
                }
            });
        }
        // Defensive cleanup for a row that is decorated by an older pass
        // (or by a stale process): keep one plus, not a stack of them.
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);
            if (child != plus && child.getTag(TAG_PLUS) != null) {
                parent.removeViewAt(i);
            }
        }
        int side = dp(context, 44);
        int margin = dp(context, 24);
        int top = dp(context, 7);
        ViewGroup.LayoutParams plusParams = plus.getLayoutParams();
        if (plusParams instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams frame = (FrameLayout.LayoutParams) plusParams;
            if (frame.width != side || frame.height != side
                    || frame.rightMargin != margin
                    || frame.topMargin != top
                    || frame.gravity != (Gravity.END | Gravity.TOP)) {
                frame.width = side;
                frame.height = side;
                frame.rightMargin = margin;
                frame.topMargin = top;
                frame.gravity = Gravity.END | Gravity.TOP;
                plus.setLayoutParams(frame);
            }
        }
        float elevation = dp(context, 8);
        if (plus.getElevation() != elevation) plus.setElevation(elevation);
        int pad = dp(context, 12);
        if (plus.getPaddingLeft() != pad || plus.getPaddingTop() != pad
                || plus.getPaddingRight() != pad || plus.getPaddingBottom() != pad) {
            plus.setPadding(pad, pad, pad, pad);
        }
        if (plus.getTag(TAG_PLUS_CLICK) == null) {
            plus.setTag(TAG_PLUS_CLICK, Boolean.TRUE);
            plus.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    View root = v.getRootView();
                    EditText edit = null;
                    View editView = find(container, "ekb", 12, 180);
                    if (editView instanceof EditText) edit = (EditText) editView;
                    boolean hasText = edit != null && edit.getText() != null
                            && edit.getText().toString().trim().length() > 0;
                    if (hasText) {
                        send(root);
                    } else {
                        showAttachments(v, root);
                    }
                }
            });
        }
        updateOnePlus(container, big);
    }

    private static void updatePlus() {
        View compact = compactInput.get();
        View expanded = expandedInput.get();
        if (compact != null) updateOnePlus(compact, false);
        if (expanded != null) updateOnePlus(expanded, true);
    }

    private static void updateOnePlus(View container, boolean big) {
        // Native redraws its own send pill when text appears.  It sits under
        // our plus and produced two arrows on one button, so keep the native
        // one hidden and use the single control we own.  The native button
        // lives in the composer's row and again in the toolbar beside it, so
        // both are looked for, and the hiding is done on every keystroke
        // because the app brings its own back after each one.
        hideNativeSends(container);
        View eka = find(container, "eka", 12, 120);
        if (!(eka instanceof ViewGroup)) return;
        View plus = findKeyed(eka, TAG_PLUS, 3);
        if (!(plus instanceof ImageView)) return;
        View editView = find(container, "ekb", 12, 180);
        boolean hasText = editView instanceof EditText
                && ((EditText) editView).getText() != null
                && ((EditText) editView).getText().toString().trim().length() > 0;
        boolean send = hasText;
        if (plus.getVisibility() != View.VISIBLE) plus.setVisibility(View.VISIBLE);
        int state = send ? 1 : 0;
        Object old = plus.getTag(TAG_PLUS_STATE);
        if (old instanceof Integer && ((Integer) old).intValue() == state) return;
        plus.setTag(TAG_PLUS_STATE, Integer.valueOf(state));
        Context context = plus.getContext();
        int colour = send ? Accent.colour() : Skin.remembered(context).muted();
        ((ImageView) plus).setImageDrawable(SettingsGlyph.make(send ? "send" : "add", colour));
        plus.setContentDescription(send ? Text.COMMENT_SEND : Text.COMMENT_ATTACH);
    }

    private static boolean expandedShown() {
        View expanded = expandedInput.get();
        return expanded != null && expanded.isAttachedToWindow()
                && expanded.getVisibility() == View.VISIBLE;
    }

    private static void send(View root) {
        if (root == null) return;
        View send = live(sendButton, root, "d1b");
        if (send != null) {
            sendButton = new WeakReference<View>(send);
            send.performClick();
            return;
        }
        View edit = byId(root, "ekb");
        if (edit instanceof EditText) {
            ((EditText) edit).requestFocus();
            final View focused = edit;
            focused.post(new Runnable() {
                @Override public void run() {
                    View button = byId(focused.getRootView(), "d1b");
                    if (button != null) button.performClick();
                }
            });
        }
    }

    private static void showAttachments(final View anchor, final View root) {
        if (root == null) return;
        try {
            final Context context = anchor.getContext();
            Skin skin = Skin.remembered(context);
            final PopupWindow popup = new PopupWindow(context);
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            int pad = dp(context, 6);
            row.setPadding(pad, pad, pad, pad);
            GradientDrawable background = new GradientDrawable();
            background.setColor(Expressive.mix(skin.card, skin.text, 0.12f));
            background.setCornerRadius(dp(context, 24));
            row.setBackground(background);
            row.setElevation(dp(context, 8));

            row.addView(attachment(context, popup, root, "image",
                    Text.COMMENT_PHOTO, "l22"));
            row.addView(attachment(context, popup, root, "chat",
                    Text.COMMENT_STICKERS, "m5h"));
            row.addView(attachment(context, popup, root, "alternate_email",
                    Text.COMMENT_MENTION, "ly3"));

            popup.setContentView(row);
            popup.setWidth(ViewGroup.LayoutParams.WRAP_CONTENT);
            popup.setHeight(ViewGroup.LayoutParams.WRAP_CONTENT);
            popup.setFocusable(false);
            popup.setOutsideTouchable(true);
            popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            popup.setClippingEnabled(false);

            // Measure first, then place the strip above the input and
            // centred on the screen.  showAsDropDown put it below the plus
            // and pushed it off the right edge.
            row.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int width = row.getMeasuredWidth();
            int height = row.getMeasuredHeight();
            int screen = context.getResources().getDisplayMetrics().widthPixels;
            int[] at = new int[2];
            anchor.getLocationOnScreen(at);
            int x = Math.max(dp(context, 8), (screen - width) / 2);
            int y = at[1] - height - dp(context, 10);
            if (y < dp(context, 80)) y = at[1] + anchor.getHeight() + dp(context, 10);
            popup.showAtLocation(anchor, Gravity.NO_GRAVITY, x, y);
        } catch (Throwable error) {
            Diary.note("comment attachments: " + error);
        }
    }

    private static View attachment(Context context, final PopupWindow popup,
                                   final View root, String glyph, String label,
                                   final String nativeName) {
        ImageButton button = new ImageButton(context);
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        button.setPadding(dp(context, 11), dp(context, 11), dp(context, 11), dp(context, 11));
        button.setImageDrawable(SettingsGlyph.make(glyph, Skin.remembered(context).text));
        button.setContentDescription(label);
        button.setBackground(Expressive.tile(context, Color.TRANSPARENT, 0x33FFFFFF,
                dp(context, 999), dp(context, 999), dp(context, 999)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                dp(context, 48), dp(context, 48));
        button.setLayoutParams(params);
        button.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    View action = actionView(root, nativeName);
                    if (action != null) action.performClick();
                } catch (Throwable error) {
                    Diary.note("comment attachment tap: " + error);
                }
                popup.dismiss();
            }
        });
        return button;
    }

    private static View actionView(View root, String name) {
        View toolbar = byId(root, "wmk");
        if (toolbar != null) {
            View action = find(toolbar, name, 16, 120);
            if (action != null) return action;
        }
        View icons = byId(root, "kki");
        if (icons != null) {
            View action = find(icons, name, 16, 80);
            if (action != null) return action;
        }
        return byId(root, name);
    }

    // ------------------------------------------------------------- toolbar

    private static void styleToolbar(View root, Context context, Skin skin, int accent) {
        View toolbar = byId(root, "wmk");
        if (toolbar == null) return;
        boolean first = toolbar.getTag(TAG_TOOLBAR) == null;
        toolbar.setTag(TAG_TOOLBAR, Boolean.TRUE);
        if (first) {
            int card = skin.card;
            int ripple = accent;
            toolbar.setBackgroundColor(card);
            View wmh = find(toolbar, "wmh", 12, 80);
            if (wmh != null) wmh.setBackgroundColor(card);
            View wmi = find(toolbar, "wmi", 12, 100);
            if (wmi != null) wmi.setBackgroundColor(card);

            // The plus already carries photo, sticker and mention.  The native
            // strip of square outline icons is what made the expanded state
            // look so heavy, so it is removed and only the separate send
            // button stays.
            hideNode(toolbar, "l22");
            hideNode(toolbar, "m5h");
            hideNode(toolbar, "ly3");

            View send = find(toolbar, "d1b", 12, 120);
            if (send instanceof TextView) {
                TextView button = (TextView) send;
                button.setBackground(Expressive.tile(context, accent, ripple,
                        dp(context, 999), dp(context, 999), dp(context, 999)));
                button.setText(iconText(context, "send", Color.WHITE, 20));
                button.setTextColor(Color.WHITE);
                button.setAlpha(1f);
                button.setGravity(Gravity.CENTER);
                button.setPadding(0, 0, 0, 0);
                button.setMinWidth(0);
                button.setMinimumWidth(0);
                button.setMinHeight(0);
                button.setMinimumHeight(0);
                button.setAllCaps(false);
                button.setContentDescription(Text.COMMENT_SEND);
                ViewGroup.LayoutParams params = button.getLayoutParams();
                if (params != null) {
                    boolean changed = params.width != dp(context, 44)
                            || params.height != dp(context, 44);
                    params.width = dp(context, 44);
                    params.height = dp(context, 44);
                    if (changed) button.setLayoutParams(params);
                }
            }
        }

        // The reference composer is just the pill: no second row of large
        // attachment icons and no free-floating green send button below it.
        // The hidden native actions are still clickable through the plus
        // popup, and send() still dispatches to the hidden d1b.
        if (toolbar.getVisibility() != View.GONE) toolbar.setVisibility(View.GONE);
        View stickerRow = byId(root, "hgh");
        if (stickerRow != null && stickerRow.getVisibility() != View.GONE) {
            stickerRow.setVisibility(View.GONE);
        }
        View typingStickers = byId(root, "typing_sticker_recommend_view");
        if (typingStickers != null && typingStickers.getVisibility() != View.GONE) {
            typingStickers.setVisibility(View.GONE);
        }
    }

    private static void styleToolbarAction(View action, View child, Context context,
                                           String glyph, String label, int colour, int ripple) {
        if (action != null) {
            if (action instanceof TextView) {
                ((TextView) action).setBackground(Expressive.tile(context,
                        Color.TRANSPARENT, ripple, dp(context, 999),
                        dp(context, 999), dp(context, 999)));
                ((TextView) action).setPadding(0, 0, 0, 0);
                ((TextView) action).setMinWidth(0);
                ((TextView) action).setMinimumWidth(0);
                ((TextView) action).setMinHeight(0);
                ((TextView) action).setMinimumHeight(0);
            }
            action.setContentDescription(label);
        }
        if (child instanceof ImageView) {
            ImageView icon = (ImageView) child;
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            icon.setPadding(0, 0, 0, 0);
            icon.setImageDrawable(SettingsGlyph.make(glyph, colour));
        } else if (action instanceof ImageView && child == null) {
            ImageView icon = (ImageView) action;
            icon.setPadding(dp(context, 10), dp(context, 10),
                    dp(context, 10), dp(context, 10));
            icon.setBackground(Expressive.tile(context, Color.TRANSPARENT, ripple,
                    dp(context, 999), dp(context, 999), dp(context, 999)));
            icon.setImageDrawable(SettingsGlyph.make(glyph, colour));
        }
    }

    // -------------------------------------------------------------- header

    private static void styleHeader(View root, Context context, Skin skin) {
        View title = byId(root, "wn3");
        if (title instanceof TextView && title.getTag(TAG_HEADER_TITLE) == null) {
            title.setTag(TAG_HEADER_TITLE, Boolean.TRUE);
            TextView heading = (TextView) title;
            heading.setTextColor(skin.text);
            heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
            heading.setTypeface(Typeface.DEFAULT_BOLD);
        }
        View filter = byId(root, "l6q");
        if (filter instanceof ImageView && filter.getTag(TAG_HEADER_FILTER) == null) {
            filter.setTag(TAG_HEADER_FILTER, Boolean.TRUE);
            ImageView icon = (ImageView) filter;
            icon.setImageDrawable(SettingsGlyph.make("filter_list", skin.text));
            icon.setContentDescription(Text.COMMENT_FILTER);
        }
    }

    // ---------------------------------------------------------- view more

    private static void styleMoreRows(View root, Context context, Skin skin, int accent) {
        View list = byId(root, "u80");
        if (list == null) return;
        // A native item decoration drew the full-width hairlines under
        // comments.  Reflection keeps this patch independent of AndroidX's
        // class names at compile time.
        if (list.getTag(TAG_DECOR_CLEAN) == null) {
            try {
                java.lang.reflect.Method count =
                        list.getClass().getMethod("getItemDecorationCount");
                java.lang.reflect.Method remove =
                        list.getClass().getMethod("removeItemDecorationAt", int.class);
                while (((Integer) count.invoke(list)).intValue() > 0) {
                    remove.invoke(list, Integer.valueOf(0));
                }
                list.setTag(TAG_DECOR_CLEAN, Boolean.TRUE);
            } catch (Throwable ignored) {
            }
        }
        // The root listener already runs this on every layout.  A second
        // listener on the list did the same walk twice and was a large part
        // of the sheet's lag.
        moreList = new WeakReference<View>(list);
        if (list instanceof ViewGroup) styleMoreRowsNow((ViewGroup) list, context);
    }

    private static void styleMoreRowsNow(ViewGroup rows, Context context) {
        try {
            Skin skin = Skin.remembered(context);
            int accent = Accent.colour();
            for (int i = 0; i < rows.getChildCount(); i++) {
                View child = rows.getChildAt(i);
                if ("uzo".equals(Names.of(child))) {
                    View comment = commentBefore(rows, i);
                    // TikTok keeps the uzo row in the hierarchy even when a
                    // comment has no replies; it marks those rows GONE.  The
                    // old code ignored that and invented a "view replies"
                    // pill for comments that had nothing to expand.
                    // The native title carries the real count ("Посмотреть
                    // 4 ответа").  RecyclerView reuses the action row, so the
                    // old code could leave a pills on a comment that has no
                    // replies at all.  Use the count, not visibility, and
                    // reconcile every comment below.
                    boolean hasReplies = replyCount(child) > 0;
                    if (comment != null) {
                        if (hasReplies) {
                            addInlineMore(comment, child, context, skin, accent);
                        } else {
                            removeInlineMore(comment);
                        }
                    }
                    styleMore(child, context, skin, accent);
                    collapse(child);
                }
            }
            // A comment whose uzo row was never inflated or was recycled
            // away must not keep an inline pill from its previous binding.
            for (int i = 0; i < rows.getChildCount(); i++) {
                View child = rows.getChildAt(i);
                if ("n51".equals(Names.of(child)) && !hasMoreAfter(rows, i)) {
                    removeInlineMore(child);
                }
            }
            applySeparators(rows, context, skin);
        } catch (Throwable error) {
            Diary.note("comment more: " + error);
        }
    }

    /**
     * Hide a row and take its measured height out of the RecyclerView too.
     * GONE alone still left the 38dp more-replies row occupying a slot.
     */
    private static void collapse(View view) {
        if (view == null) return;
        if (view.getVisibility() != View.GONE) view.setVisibility(View.GONE);
        view.setMinimumHeight(0);
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params != null && params.height != 0) {
            params.height = 0;
            view.setLayoutParams(params);
        }
    }

    /** Number of replies advertised by the native "view replies" row. */
    private static int replyCount(View row) {
        View title = find(row, "tv_reply_comment_title", 12, 120);
        String words = title instanceof TextView
                ? String.valueOf(((TextView) title).getText()) : "";
        int count = -1;
        for (int i = 0; i < words.length(); i++) {
            char c = words.charAt(i);
            if (c >= '0' && c <= '9') {
                if (count < 0) count = 0;
                count = count * 10 + (c - '0');
            } else if (count >= 0) {
                break;
            }
        }
        if (count >= 0) return count;
        // Some locales use a count-less label.  Fall back to the row's own
        // visibility only when the title really has no number.
        return row.getVisibility() == View.VISIBLE ? 1 : 0;
    }

    /** True when a visible native replies row follows this comment. */
    private static boolean hasMoreAfter(ViewGroup rows, int at) {
        for (int i = at + 1; i < rows.getChildCount(); i++) {
            View child = rows.getChildAt(i);
            String name = Names.of(child);
            if ("n51".equals(name)) return false;
            if ("uzo".equals(name) && replyCount(child) > 0) return true;
        }
        return false;
    }

    /** Drop the inline replies pill when the native row says there are none. */
    private static void removeInlineMore(View comment) {
        View actions = find(comment, "eoz", 24, 220);
        if (!(actions instanceof ViewGroup)) return;
        View inline = findKeyed((ViewGroup) actions, TAG_MORE_INLINE, 3);
        if (inline == null) return;
        ((ViewGroup) actions).removeView(inline);
        comment.setTag(TAG_FIT_DONE, null);
        requestFit(comment);
    }

    /** The top-level comment that owns the uzo row at {@code at}. */
    private static View commentBefore(ViewGroup rows, int at) {
        for (int i = at - 1; i >= 0; i--) {
            View child = rows.getChildAt(i);
            String name = Names.of(child);
            if ("n51".equals(name)) return child;
            if (!"uzo".equals(name)) return null;
        }
        return null;
    }

    /**
     * Put "view replies" in the action row itself, before the native reply
     * pill.  The native uzo row is collapsed, but remains the thing that is
     * clicked so expanding, collapsing and pagination stay native.
     */
    private static void addInlineMore(View comment, View moreRow, Context context,
                                      Skin skin, int accent) {
        View found = find(comment, "eoz", 24, 220);
        if (!(found instanceof LinearLayout)) return;
        LinearLayout actions = (LinearLayout) found;
        LinearLayout inline = (LinearLayout) findKeyed(actions, TAG_MORE_INLINE, 3);
        boolean geometryChanged = false;
        if (inline == null) {
            int card = skin.card;
            int text = skin.text;
            int ripple = accent;
            int tonal = Expressive.mix(card, text, 0.10f);

            inline = new LinearLayout(context);
            inline.setOrientation(LinearLayout.HORIZONTAL);
            inline.setGravity(Gravity.CENTER_VERTICAL);
            inline.setTag(TAG_MORE_INLINE, Boolean.TRUE);
            // Tight, but still comfortably tappable: the row also has to
            // hold the full "Ответить" label to the right of this pill.
            inline.setPadding(dp(context, 2), dp(context, 2),
                    dp(context, 2), dp(context, 2));
            inline.setBackground(Expressive.tile(context, tonal, ripple,
                    dp(context, 999), dp(context, 999), dp(context, 999)));

            TextView label = new TextView(context);
            label.setTag(TAG_MORE_LABEL, Boolean.TRUE);
            label.setTextColor(text);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
            label.setIncludeFontPadding(false);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            inline.addView(label, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            params.rightMargin = dp(context, 2);
            actions.addView(inline, 0, params);
            geometryChanged = true;
        } else if (actions.indexOfChild(inline) != 0) {
            actions.removeView(inline);
            actions.addView(inline, 0);
            geometryChanged = true;
        }
        if (geometryChanged) {
            comment.setTag(TAG_FIT_DONE, null);
            requestFit(comment);
        }

        inline.setTag(TAG_MORE_NATIVE, moreRow);
        if (inline.getTag(TAG_MORE_CLICK) == null) {
            inline.setTag(TAG_MORE_CLICK, Boolean.TRUE);
            inline.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    View nativeRow = (View) v.getTag(TAG_MORE_NATIVE);
                    if (nativeRow == null) return;
                    View row = find(nativeRow, "hzb", 12, 120);
                    boolean clicked = row != null && row.performClick();
                    if (!clicked) {
                        View title = find(nativeRow, "tv_reply_comment_title", 12, 120);
                        if (title != null) title.performClick();
                    }
                }
            });
        }

        View title = find(moreRow, "tv_reply_comment_title", 12, 120);
        CharSequence raw = title instanceof TextView ? ((TextView) title).getText() : "";
        String words = raw == null ? "" : raw.toString().trim().toLowerCase(Locale.ROOT);
        boolean hiding = words.startsWith("скрыть") || words.startsWith("приховати")
                || words.startsWith("hide");
        TextView label = (TextView) findKeyed(inline, TAG_MORE_LABEL, 2);
        if (label != null) {
            CharSequence wanted = hiding ? Text.COMMENT_HIDE_REPLIES : Text.COMMENT_VIEW_REPLIES;
            if (!TextUtils.equals(label.getText(), wanted)) label.setText(wanted);
            if (label.getCurrentTextColor() != skin.text) label.setTextColor(skin.text);
            float wantedSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 9.5f,
                    context.getResources().getDisplayMetrics());
            if (Math.abs(label.getTextSize() - wantedSize) > 0.5f) {
                label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
            }
        }
        ImageView arrow = (ImageView) findKeyed(inline, TAG_MORE_ARROW, 2);
        if (arrow != null) {
            // Width is tight next to the native reply pill; the label alone
            // is the affordance and the arrow was pushing the reply into
            // an ellipsis.
            arrow.setVisibility(View.GONE);
        }
    }

    /**
     * The reference has no horizontal rules between comments.  Spacing and
     * the native vertical reply thread are enough, so clear any rule that an
     * earlier pass put on a cell and leave the rest of the row untouched.
     */
    private static void applySeparators(ViewGroup rows, Context context, Skin skin) {
        for (int i = 0; i < rows.getChildCount(); i++) {
            View child = rows.getChildAt(i);
            if (!"n51".equals(Names.of(child))) continue;
            if (child.getTag(TAG_SEPARATOR) != null) {
                child.setForeground(null);
                child.setTag(TAG_SEPARATOR, null);
            }
        }
    }

    private static void styleMore(View row, Context context, Skin skin, int accent) {
        int card = skin.card;
        int text = skin.text;
        int muted = skin.muted();
        int tonal = Expressive.mix(card, text, 0.10f);
        int line = Expressive.mix(card, text, 0.18f);
        int ripple = accent;

        View viewMore = find(row, "tv_reply_comment_title", 20, 160);
        if (viewMore instanceof TextView && viewMore.getTag(TAG_MORE_TEXT) == null) {
            viewMore.setTag(TAG_MORE_TEXT, Boolean.TRUE);
            pill((TextView) viewMore, context, tonal, ripple, text, 12.5f, 10, 5, true);
        }
        View moreIcon = find(row, "l6h", 20, 160);
        if (moreIcon instanceof ImageView && moreIcon.getTag(TAG_MORE_ICON) == null) {
            moreIcon.setTag(TAG_MORE_ICON, Boolean.TRUE);
            ImageView icon = (ImageView) moreIcon;
            icon.setImageDrawable(SettingsGlyph.make("expand_more", muted));
            icon.setRotation(0);
        }
        View divider = find(row, "view_more_comment_divider", 20, 160);
        if (divider != null) {
            divider.setTag(TAG_MORE_DIVIDER, Boolean.TRUE);
            divider.setVisibility(View.GONE);
        }
        View dividerRow = find(row, "gdg", 20, 160);
        if (dividerRow != null) dividerRow.setVisibility(View.GONE);

        View hide = find(row, "eel", 20, 160);
        if (hide instanceof TextView && hide.getTag(TAG_MORE_HIDE) == null) {
            hide.setTag(TAG_MORE_HIDE, Boolean.TRUE);
            TextView label = (TextView) hide;
            label.setTextColor(muted);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            label.setAllCaps(false);
            label.setPadding(dp(context, 8), dp(context, 4),
                    dp(context, 8), dp(context, 4));
        }
        View hideIcon = find(row, "eeh", 20, 160);
        if (hideIcon instanceof ImageView && hideIcon.getTag(TAG_MORE_HIDE_ICON) == null) {
            hideIcon.setTag(TAG_MORE_HIDE_ICON, Boolean.TRUE);
            ImageView icon = (ImageView) hideIcon;
            icon.setImageDrawable(SettingsGlyph.make("expand_more", muted));
            icon.setRotation(180);
        }
    }

    // -------------------------------------------------------------- helpers

    private static void pill(TextView view, Context context, int fill, int ripple,
                             int colour, float size, int padH, int padV,
                             boolean singleLine) {
        view.setBackground(Expressive.tile(context, fill, ripple,
                dp(context, 999), dp(context, 999), dp(context, 999)));
        view.setTextColor(colour);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        view.setAllCaps(false);
        view.setIncludeFontPadding(false);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(context, padH), dp(context, padV),
                dp(context, padH), dp(context, padV));
        view.setMinWidth(0);
        view.setMinimumWidth(0);
        view.setMinHeight(0);
        view.setMinimumHeight(0);
        view.setSingleLine(singleLine);
        if (singleLine) view.setEllipsize(TextUtils.TruncateAt.END);
    }

    private static SpannableString iconText(Context context, String name, int colour, int size) {
        SpannableString text = new SpannableString(" ");
        Drawable icon = SettingsGlyph.make(name, colour);
        if (icon == null) return text;
        int px = dp(context, size);
        icon.setBounds(0, 0, px, px);
        text.setSpan(new ImageSpan(icon), 0, 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }

    private static int inkOn(int colour) {
        int r = Color.red(colour);
        int g = Color.green(colour);
        int b = Color.blue(colour);
        return (0.299 * r + 0.587 * g + 0.114 * b) > 150 ? Color.BLACK : Color.WHITE;
    }

    private static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static void hideNode(View root, String name) {
        View view = find(root, name, 16, 180);
        if (view != null) view.setVisibility(View.GONE);
        hideAll(root, name, 12);
    }

    private static void hideAll(View view, String name, int depth) {
        if (view == null || depth < 0) return;
        if (name.equals(Names.of(view)) && view.getVisibility() != View.GONE) {
            view.setVisibility(View.GONE);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                hideAll(group.getChildAt(i), name, depth - 1);
            }
        }
    }

    /**
     * Hide the app's own send and attachment controls.  They are drawn again
     * every time a letter is typed, so this is done on each keystroke and
     * for the composer's row as well as the toolbar beside it.
     */
    private static void hideNativeSends(View container) {
        if (container == null) return;
        hideAll(container, "kki", 12);
        hideAll(container, "d1b", 12);
        View ancestor = container.getParent() instanceof View
                ? (View) container.getParent() : null;
        for (int level = 0; level < 3 && ancestor != null; level++) {
            hideAll(ancestor, "d1b", 20);
            hideAll(ancestor, "kki", 20);
            View next = ancestor.getParent() instanceof View
                    ? (View) ancestor.getParent() : null;
            if (next == null || next == ancestor.getRootView()) break;
            ancestor = next;
        }
    }

    /**
     * Where the pill has to sit inside the composer so that the space
     * between it and the keyboard is the same in every state.
     *
     * The app moves the composer row itself when the field is focused and
     * when a letter is typed, so the row is not a fixed place to measure
     * from.  The keyboard is: its top is known from the window insets.
     */
    private static int pillOffset(View container, int pillHeight, Context context) {
        try {
            View root = container.getRootView();
            if (root == null || root.getHeight() <= 0) return 0;
            int inset = keyboardInset(root);
            if (inset <= 0) return 0;
            int keyboardTop = root.getHeight() - inset;
            int containerTop = offsetTop(container, root);
            if (containerTop == Integer.MIN_VALUE / 2) return 0;
            int wanted = keyboardTop - dp(context, 8) - containerTop - pillHeight;
            if (wanted > dp(context, 120)) wanted = dp(context, 120);
            if (wanted < -dp(context, 16)) wanted = -dp(context, 16);
            return wanted;
        } catch (Throwable error) {
            return 0;
        }
    }

    /** How much of the window the keyboard covers, in pixels. */
    private static int keyboardInset(View root) {
        try {
            Object insets = root.getRootWindowInsets();
            if (insets == null) return 0;
            try {
                Class<?> type = Class.forName("android.view.WindowInsets$Type");
                Object mask = type.getMethod("ime").invoke(null);
                Object result = insets.getClass().getMethod("getInsets", int.class)
                        .invoke(insets, ((Integer) mask).intValue());
                int bottom = result.getClass().getField("bottom").getInt(result);
                if (bottom > 0) return bottom;
            } catch (Throwable ignored) {
            }
            try {
                java.lang.reflect.Method method = insets.getClass()
                        .getMethod("getSystemWindowInsetBottom");
                int bottom = ((Integer) method.invoke(insets)).intValue();
                return bottom > 0 ? bottom : 0;
            } catch (Throwable ignored) {
                return 0;
            }
        } catch (Throwable ignored) {
            return 0;
        }
    }

    /** Keyed tags are not found by View.findViewWithTag(Object). */
    private static void clearForeground(View view) {
        if (view == null) return;
        try {
            if (view.getForeground() != null) view.setForeground(null);
        } catch (Throwable ignored) {
        }
    }

    /**
     * A background tint survives the app putting its own background back.
     * The composer paints a bar of its own when it takes the focus, and
     * that bar sat behind the pill like a frame around it.
     */
    private static void transparentBackground(View view) {
        if (view == null) return;
        try {
            android.content.res.ColorStateList tint = view.getBackgroundTintList();
            if (tint == null || tint.getDefaultColor() != Color.TRANSPARENT) {
                view.setBackgroundTintList(
                        android.content.res.ColorStateList.valueOf(Color.TRANSPARENT));
            }
        } catch (Throwable ignored) {
        }
    }

    /** Where a view sits inside another one, translations included. */
    private static int offsetTop(View child, View ancestor) {
        if (child == null || ancestor == null) return Integer.MIN_VALUE / 2;
        int total = child.getTop();
        View view = child.getParent() instanceof View ? (View) child.getParent() : null;
        int guard = 0;
        while (view != null && view != ancestor && guard++ < 40) {
            total += view.getTop() + Math.round(view.getTranslationY());
            View next = view.getParent() instanceof View ? (View) view.getParent() : null;
            if (next == view) break;
            view = next;
        }
        return total;
    }

    private static View findKeyed(View view, int key, int depth) {
        if (view == null || depth < 0) return null;
        if (view.getTag(key) != null) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findKeyed(group.getChildAt(i), key, depth - 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static View find(View root, String name, int depth, int budget) {
        return find(root, name, depth, new int[] {budget});
    }

    private static View find(View view, String name, int depth, int[] budget) {
        if (view == null || depth < 0 || budget[0]-- <= 0) return null;
        if (name.equals(Names.of(view))) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = find(group.getChildAt(i), name, depth - 1, budget);
                if (found != null) return found;
            }
        }
        return null;
    }

    /** A hairline at the bottom of a cell, inset from both sides. */
    private static final class Rule extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int left;
        private final int right;
        private final int thickness;

        Rule(int colour, int left, int right, int thickness) {
            this.paint.setColor(colour);
            this.left = left;
            this.right = right;
            this.thickness = thickness;
        }

        @Override public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            if (bounds.isEmpty()) return;
            canvas.drawRect(bounds.left + left, bounds.bottom - thickness,
                    bounds.right - right, bounds.bottom, paint);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
