package io.github.mikoto0418.weibolitelg;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

/**
 * A translucent surface composed directly over JD. The spring moves this view
 * without recording host pages, running blur passes or observing window draws.
 */
final class LightGlass extends View {
    private final boolean lens;
    private boolean dark;

    LightGlass(Context context, boolean night, boolean lens) {
        super(context);
        this.lens = lens;
        setNight(night);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void setNight(boolean night) {
        if (getBackground() != null && dark == night) return;
        dark = night;
        int[] stops;
        int edge;
        if (lens) {
            stops = night ? new int[]{0x46FFFFFF, 0x21FFFFFF, 0x32FFFFFF}
                          : new int[]{0x1A69768F, 0x2E596278, 0x215A6378};
            edge = night ? 0x48FFFFFF : 0xA6FFFFFF;
        } else {
            stops = night ? new int[]{0xEC33343B, 0xE6202127, 0xF018191D}
                          : new int[]{0xF6FFFFFF, 0xE6F5F6FA, 0xF0FDFDFF};
            edge = night ? 0x42FFFFFF : 0xDEFFFFFF;
        }
        GradientDrawable surface = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, stops);
        float density = getResources().getDisplayMetrics().density;
        surface.setCornerRadius(80f * density);
        surface.setStroke(Math.max(1, Math.round(0.65f * density)), edge);
        setBackground(surface);
    }
}
