package io.github.mikoto0418.weibolitelg;

import android.content.res.Configuration;
import android.graphics.Outline;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.AbsListView;
import android.widget.ScrollView;
import java.util.WeakHashMap;
import android.widget.RelativeLayout;
import android.widget.TextView;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;

/** Weibo Lite 13.0.4 uses a flat ConstraintLayout, with independent labels and counters. */
final class WeiboBar extends FrameLayout implements ViewTreeObserver.OnPreDrawListener {
    private static final String TAG = "WeiboLiteLG";
    private static final String[] TABS = {"home", "disc", "msg", "profile"};
    final ImageView[] icons;
    private final TextView[] labels;
    private final ViewGroup row;
    private final ViewGroup pager;
    private final float density;
    private View glass;
    private View drop;
    private DropletDragController drag;
    private int selected = -1;
    private int lastWidth;
    private int blur;
    private boolean night;
    private int bottomSpace;
    private final int composeId;
    private final WeakHashMap<View, Integer> originalSpacing = new WeakHashMap<>();
    private final ViewTreeObserver.OnGlobalLayoutListener spacingListener = this::updateContentSpacing;

    static View find(View root, String name) {
        int id = root.getResources().getIdentifier(name, "id", root.getContext().getPackageName());
        return id == 0 ? null : root.findViewById(id);
    }

    static boolean dark(View root, int mode) {
        int ui = root.getResources().getConfiguration().uiMode;
        return mode == 2 || (mode == 0 && (ui & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES);
    }

    static void install(View root, int[] style) {
        try {
            View bar = find(root, "tab_bottom_widget");
            View pages = find(root, "tab_container");
            if (!(bar instanceof ViewGroup) || !(pages instanceof ViewGroup)) return;
            if (bar.getParent() instanceof WeiboBar) {
                ((WeiboBar) bar.getParent()).configure(style);
                return;
            }
            if (!(bar.getParent() instanceof RelativeLayout) || bar.getParent() != pages.getParent()) return;
            ImageView[] icons = new ImageView[TABS.length];
            TextView[] labels = new TextView[TABS.length];
            for (int i = 0; i < TABS.length; i++) {
                View icon = find(bar, "tab_icons_" + TABS[i] + "_img");
                String labelName = i == 1 ? "desc" : TABS[i];
                View label = find(bar, "tab_icons_" + labelName + "_text");
                if (!(icon instanceof ImageView) || icon.getParent() != bar
                        || !(label instanceof TextView) || icon.getVisibility() == GONE) return;
                icons[i] = (ImageView) icon;
                labels[i] = (TextView) label;
            }
            View extra = find(bar, "tab_icons_meike_img");
            if (extra != null && extra.getVisibility() != GONE) return;
            mount((ViewGroup) pages, (ViewGroup) bar, icons, labels, style);
            Log.i(TAG, "Mounted 4 native tabs on " + Build.VERSION.SDK_INT);
        } catch (RuntimeException | LinkageError failure) {
            Log.e(TAG, "Unable to install glass", failure);
        }
    }

    static WeiboBar mount(ViewGroup pager, ViewGroup row, ImageView[] icons,
                          TextView[] labels, int[] style) {
        RelativeLayout parent = (RelativeLayout) row.getParent();
        int index = parent.indexOfChild(row);
        RelativeLayout.LayoutParams original = (RelativeLayout.LayoutParams) row.getLayoutParams();
        RelativeLayout.LayoutParams outer = new RelativeLayout.LayoutParams(original);
        Drawable background = row.getBackground();
        float elevation = row.getElevation();
        WeiboBar host = new WeiboBar(pager, row, icons, labels);
        host.setLayoutParams(outer);
        host.configure(style);
        parent.removeViewAt(index);
        try {
            row.setBackground(null);
            row.setElevation(0);
            host.addView(row, 1, new LayoutParams(MATCH_PARENT, original.height, Gravity.CENTER));
            parent.addView(host, index, outer);
            host.extendPager();
            return host;
        } catch (RuntimeException | LinkageError error) {
            if (host.getParent() == parent) parent.removeView(host);
            if (row.getParent() == host) host.removeView(row);
            row.setBackground(background);
            row.setElevation(elevation);
            parent.addView(row, index, original);
            throw error;
        }
    }

    private WeiboBar(ViewGroup pager, ViewGroup row, ImageView[] icons, TextView[] labels) {
        super(row.getContext());
        this.pager = pager;
        composeId = getResources().getIdentifier("main_index_new", "id", getContext().getPackageName());
        this.row = row;
        this.icons = icons;
        this.labels = labels;
        density = getResources().getDisplayMetrics().density;
        // Reserve overshoot inside the host so RelativeLayout can keep clipping siblings.
        setPadding(dp(24), dp(18), dp(24), dp(18));
        setClipChildren(false);
        setClipToPadding(false);
        setElevation(dp(8));
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(getPaddingLeft(), getPaddingTop(), getWidth() - getPaddingRight(),
                        getHeight() - getPaddingBottom(), getHeight() / 2f);
                outline.setAlpha(0.52f);
            }
        });
    }

    private int dp(float value) { return Math.round(density * value); }

    private void extendPager() {
        RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) pager.getLayoutParams();
        if (params.getRule(RelativeLayout.ABOVE) == row.getId() && row.getId() != 0) {
            params.removeRule(RelativeLayout.ABOVE);
            pager.setLayoutParams(params);
        }
    }

    void configure(int[] style) {
        boolean darkMode = dark(this, style[4]);
        if (glass == null || night != darkMode || blur != style[3]) {
            night = darkMode;
            blur = style[3];
            createLayers();
        }
        RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) getLayoutParams();
        int nativeHeight = row.getLayoutParams().height;
        params.height = Math.max(dp(48), nativeHeight) + dp(style[1]) + getPaddingTop() + getPaddingBottom();
        params.bottomMargin = dp(style[0]) - getPaddingBottom();
        bottomSpace = params.height - getPaddingTop() + params.bottomMargin + dp(12);
        int width = ((View) pager.getParent()).getWidth();
        if (width <= 0) width = getResources().getDisplayMetrics().widthPixels;
        int inset = Math.min(dp(style[2]), Math.max(0, (width - dp(48 * icons.length)) / 2));
        params.leftMargin = params.rightMargin = Math.max(inset, (width - dp(432)) / 2)
                - getPaddingLeft();
        setLayoutParams(params);
        lastWidth = 0;
        selected = -1;
        invalidateOutline();
    }

    // Only adjust large vertical page lists and Weibo's floating compose button.
    // Leave nested carousels, comment rows and horizontal story trays alone.
    private void updateContentSpacing() {
        if (composeId == 0 || pager.getHeight() == 0 || pager.getWidth() == 0) return;
        View compose = composeId == 0 ? null : pager.findViewById(composeId);
        if (compose != null && compose.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) compose.getLayoutParams();
            int base = originalSpacing.computeIfAbsent(compose, v -> params.bottomMargin);
            int margin = Math.max(base, bottomSpace);
            if (params.bottomMargin != margin) {
                params.bottomMargin = margin;
                compose.setLayoutParams(params);
            }
        }
        padLargeLists(pager, 0);
    }

    private void padLargeLists(ViewGroup parent, int depth) {
        if (depth > 14) return;
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (!(child instanceof ViewGroup) || child.getVisibility() != VISIBLE
                    || child.getHeight() < pager.getHeight() * 0.55f
                    || child.getWidth() < pager.getWidth() * 0.8f) continue;
            ViewGroup group = (ViewGroup) child;
            if (group instanceof AbsListView || group instanceof ScrollView
                    || (group.getClass().getName().endsWith("RecyclerView") && group.isNestedScrollingEnabled())) {
                int base = originalSpacing.computeIfAbsent(group, View::getPaddingBottom);
                int pad = Math.max(base, bottomSpace);
                if (group.getPaddingBottom() != pad) {
                    group.setClipToPadding(false);
                    group.setPadding(group.getPaddingLeft(), group.getPaddingTop(), group.getPaddingRight(), pad);
                }
            } else {
                padLargeLists(group, depth + 1);
            }
        }
    }

    private View capsule(int color) {
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(80));
        background.setColor(color);
        background.setStroke(dp(1), 0x55ffffff);
        View layer = new View(getContext());
        layer.setBackground(background);
        return layer;
    }

    private void createLayers() {
        View base;
        View lens;
        if (ConfigProvider.JD && blur == 0) {
            base = new LightGlass(getContext(), night, false);
            lens = new LightGlass(getContext(), night, true);
        } else if (Build.VERSION.SDK_INT >= 31) {
            base = new LiquidGlassPanel(getContext(), pager, density, night, blur);
            DropletPanel panel = new DropletPanel(getContext(), pager, row, density, night, blur);
            panel.setPill(base);
            lens = panel;
        } else {
            base = capsule(night ? 0xe928282b : 0xe9fafafa);
            lens = capsule(night ? 0x26ffffff : 0x16000000);
        }
        if (glass != null) {
            removeView(glass);
            removeView(drop);
        }
        glass = base;
        drop = lens;
        addView(glass, 0, new LayoutParams(MATCH_PARENT, MATCH_PARENT));
        addView(drop, new LayoutParams(1, 1, Gravity.LEFT | Gravity.CENTER_VERTICAL));
        drag = new DropletDragController(drop, row, density);
        drag.setPill(glass);
        drag.setHost(this);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        lastWidth = 0;
        getViewTreeObserver().addOnPreDrawListener(this);
        getViewTreeObserver().addOnGlobalLayoutListener(spacingListener);
    }

    @Override protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(this);
        getViewTreeObserver().removeOnGlobalLayoutListener(spacingListener);
        super.onDetachedFromWindow();
    }

    @Override public boolean onPreDraw() {
        if (pager.getParent() != getParent()) return true;
        if (row.getBackground() != null) row.setBackground(null);
        if (row.getVisibility() != VISIBLE) {
            if (getVisibility() != INVISIBLE) setVisibility(INVISIBLE);
            return true;
        }
        if (getVisibility() != VISIBLE) setVisibility(VISIBLE);
        float y = row.getTranslationY();
        glass.setTranslationY(y);
        drop.setTranslationY(y);
        extendPager();
        int width = icons[0].getWidth();
        if (width <= 0 || getHeight() <= 0) return true;
        boolean resize = width != lastWidth;
        if (resize) {
            lastWidth = width;
            LayoutParams lp = (LayoutParams) drop.getLayoutParams();
            lp.width = Math.max(1, width - dp(4));
            lp.height = Math.max(1, glass.getHeight() - dp(6));
            drop.setLayoutParams(lp);
        }
        int index = TabBarBridge.selectedIndex(row);
        if (resize || index != selected) {
            selected = index;
            for (int i = 0; i < icons.length; i++) {
                int color = night ? 0xfff6f7fa : 0xff242630;
                if (i == selected) {
                    icons[i].clearColorFilter();
                    color = Target.HOST.equals("com.jingdong.app.mall") ? 0xffee2541
                            : (night ? 0xffffa958 : 0xffe85b16);
                } else {
                    icons[i].setColorFilter(color);
                }
                labels[i].setTextColor(color);
            }
            drag.animateToIndex(index, resize);
        }
        return true;
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            float x = event.getX() - glass.getLeft();
            float y = event.getY() - glass.getY();
            float radius = glass.getHeight() / 2f;
            float cx = Math.max(radius, Math.min(x, glass.getWidth() - radius));
            if (Math.hypot(x - cx, y - radius) > radius) return false;
        }
        return super.dispatchTouchEvent(event);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        return drag.onIntercept(event);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (drag.onTouch(event)) return true;
        // A down in the pill padding has no child touch target, so Android skips
        // onInterceptTouchEvent for the rest of this gesture.
        if (event.getActionMasked() != MotionEvent.ACTION_DOWN && drag.onIntercept(event)) {
            return drag.onTouch(event);
        }
        // The padding above and below the native row belongs to the nearest tab.
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            int index = (int) ((event.getX() - row.getX()) * icons.length / Math.max(1, row.getWidth()));
            if (index >= 0 && index < icons.length
                    && event.getY() >= glass.getY() && event.getY() <= glass.getY() + glass.getHeight()) {
                icons[index].performClick();
            }
        }
        return true;
    }
}
