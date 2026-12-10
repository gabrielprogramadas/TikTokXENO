package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.RenderNode;

/** Xeno keeps the capsule's Material rendering and omits MargyT's glass lens. */
final class LiveGlass {
    LiveGlass() {}
    static boolean available() { return false; }
    void bubble(Canvas canvas, RenderNode node, RectF bounds, float scale,
                float density, float amount) {}
}
