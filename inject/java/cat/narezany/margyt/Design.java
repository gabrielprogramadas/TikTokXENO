package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Xeno currently uses the native Material capsule style only. */
final class Design {
    private Design() {}
    private static final Style MATERIAL = new Style();
    static boolean glass() { return false; }
    static boolean fluent() { return false; }
    static boolean frosted() { return false; }
    static Style style() { return MATERIAL; }
    static boolean draw(Canvas canvas, Drawable drawable, View owner, RectF rect,
                        float top, float bottom, int colour, float press) { return false; }
    static final class Style { final float bar = -1f; }
}
