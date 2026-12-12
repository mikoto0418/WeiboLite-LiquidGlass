package io.github.mikoto0418.weibolitelg;

import android.graphics.ColorMatrixColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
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
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TabHost;
import android.widget.TabWidget;

import java.util.Arrays;
import java.util.WeakHashMap;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;

/** Keeps the outer navigation frame and all tab listeners owned by the application. */
final class ShoppingBar extends FrameLayout implements ViewTreeObserver.OnPreDrawListener {
    private static final boolean TAOBAO = Target.HOST.equals("com.taobao.taobao");
    private static final String TB_HOST = "com.taobao.tao.navigation.TBFragmentTabHost";
    private static final String JD_FRAME = "com.jingdong.app.mall.MainFrameLayout";
    private static final String JD_GROUP = "com.jingdong.common.unification.navigationbar.newbar.NavigationGroup";
    private static final String JD_BUTTON = "com.jingdong.common.unification.navigationbar.newbar.NavigationButton";
    private static final String TB_BUTTON = "com.taobao.tao.navigation.NavigationTabIndicatorView";
    private static final String JD_BOX = "com.jingdong.app.mall.navigationbar.refactor.view.NavBoxContainer";
    private final FrameLayout frame;
    private final ViewGroup navBox;
    private final ViewGroup pages;
    private final ViewGroup row;
    private final View content;
    private final int nativeHeight;
    private final float density;
    private int[] style;
    private boolean dark;
    private View glass, drop;
    private DropletDragController drag;
    private final WeakHashMap<View, Boolean> tinted = new WeakHashMap<>();
    private final WeakHashMap<View, Integer> artworkWidths = new WeakHashMap<>();
    private final Paint nightIcons = new Paint();
    private int selection = -1;
    private int slotWidth;
    private int lastFrameWidth;
    private int bottomSpace;
    private final ViewTreeObserver.OnGlobalLayoutListener layoutListener = this::onHostLayout;

    static void watch(View root, int[] style) {
        // Both clients build their tabs asynchronously. Retry only while the activity is alive.
        tryInstall(root, style, 0);
    }

    private static void tryInstall(View root, int[] style, int attempt) {
        if (!root.isAttachedToWindow()) return;
        try {
            if (locate(root, style)) return;
            if (attempt < 18) {
                root.postDelayed(() -> tryInstall(root, style, attempt + 1), attempt < 6 ? 200 : 800);
            } else {
                Log.i(Target.TAG, "No compatible navigation row in this window");
            }
        } catch (RuntimeException | LinkageError error) {
            Log.e(Target.TAG, "Cannot attach to navigation", error);
        }
    }

    private static boolean locate(View root, int[] style) {
        ViewGroup container = root.findViewById(android.R.id.content);
        if (container == null) return false;
        ViewGroup row;
        FrameLayout frame;
        ViewGroup pages;
        if (TAOBAO) {
            View host = container.findViewById(android.R.id.tabhost);
            if (!(host instanceof TabHost) || !isType(host, TB_HOST)) return false;
            frame = (FrameLayout) host;
            row = ((TabHost) host).getTabWidget();
            View body = WeiboBar.find((View) host.getParent(), "tbTabFragment");
            if (!(body instanceof ViewGroup) || body.getParent() != host.getParent()) return false;
            pages = (ViewGroup) body;
        } else {
            ViewGroup main = findGroup(container, JD_FRAME, 6);
            if (main == null) return false;
            row = findGroup(main, JD_GROUP, 7);
            if (row == null) return false;
            View branch = branchBelow(main, row);
            ViewGroup box = branch instanceof ViewGroup ? findGroup((ViewGroup) branch, JD_BOX, 3) : null;
            View inner = box == null ? branch : branchBelow(box, row);
            if (!(inner instanceof FrameLayout)) return false;
            frame = (FrameLayout) inner;
            pages = null;
            for (int i = 0; i < main.indexOfChild(branch); i++) {
                View child = main.getChildAt(i);
                if (child instanceof ViewGroup && child.getVisibility() == VISIBLE
                        && child.getHeight() > main.getHeight() / 2 && child.getWidth() == main.getWidth()) {
                    pages = (ViewGroup) child;
                    break;
                }
            }
        }
        if (pages == null || row == null || !row.isShown() || row.getWidth() <= 0
                || frame.getWidth() <= 0 || !validTabs(row)) return false;
        View content = branchBelow(frame, row);
        if (content instanceof ShoppingBar) {
            ((ShoppingBar) content).configure(style);
            return true;
        }
        if (content == null || !(content.getLayoutParams() instanceof LayoutParams)) return false;
        ShoppingBar bar = new ShoppingBar(frame, pages, content, row);
        bar.mount(style);
        return true;
    }

    private static boolean isType(View v, String name) {
        for (Class<?> type = v.getClass(); type != null; type = type.getSuperclass()) {
            if (type.getName().equals(name)) return true;
        }
        return false;
    }

    private static ViewGroup findGroup(ViewGroup parent, String name, int depth) {
        if (isType(parent, name)) return parent;
        if (depth == 0) return null;
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);
            if (!(child instanceof ViewGroup) || child.getVisibility() != VISIBLE) continue;
            ViewGroup found = findGroup((ViewGroup) child, name, depth - 1);
            if (found != null) return found;
        }
        return null;
    }

    private static View branchBelow(ViewGroup ancestor, View child) {
        while (child.getParent() != ancestor) {
            if (!(child.getParent() instanceof View)) return null;
            child = (View) child.getParent();
        }
        return child;
    }

    private static boolean validTabs(ViewGroup row) {
        if (row.getChildCount() < 4 || row.getChildCount() > 6) return false;
        for (int i = 0; i < row.getChildCount(); i++) {
            if (!isType(row.getChildAt(i), TAOBAO ? TB_BUTTON : JD_BUTTON)) return false;
        }
        return row.getChildAt(0).getWidth() > 0;
    }

    private ShoppingBar(FrameLayout frame, ViewGroup pages, View content, ViewGroup row) {
        super(frame.getContext());
        // Raise neutral ink to white while keeping red badges red and preserving alpha.
        nightIcons.setColorFilter(new ColorMatrixColorFilter(new float[]{
                 1, -0.5f, -0.5f, 0, 246,
                -1,     1,     0, 0, 247,
                -1,     0,     1, 0, 250,
                 0,     0,     0, 1,   0
        }));
        this.frame = frame;
        navBox = frame.getParent() instanceof ViewGroup && isType((ViewGroup) frame.getParent(), JD_BOX)
                ? (ViewGroup) frame.getParent() : null;
        this.pages = pages;
        this.content = content;
        this.row = row;
        density = getResources().getDisplayMetrics().density;
        nativeHeight = content.getHeight();
        setPadding(dp(24), dp(18), dp(24), dp(18));
        setClipToPadding(false);
        setClipChildren(false);
        setElevation(dp(7));
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(getPaddingLeft(), getPaddingTop(), getWidth() - getPaddingRight(),
                        getHeight() - getPaddingBottom(), getHeight() / 2f);
                outline.setAlpha(0.55f);
            }
        });
    }

    private int dp(int value) { return Math.round(value * density); }

    private void mount(int[] values) {
        int index = frame.indexOfChild(content);
        LayoutParams original = (LayoutParams) content.getLayoutParams();
        int height = frame.getLayoutParams().height;
        frame.removeViewAt(index);
        try {
            addView(content, new LayoutParams(MATCH_PARENT, nativeHeight, Gravity.CENTER));
            frame.addView(this, index, new LayoutParams(MATCH_PARENT, nativeHeight, Gravity.BOTTOM));
            configure(values);
            if (ConfigProvider.JD) Log.i(Target.TAG, style[3] == 0 ? "Lightweight glass" : "Live blur");
            if (row instanceof TabWidget) ((TabWidget) row).setStripEnabled(false);
            stripChrome();
            Log.i(Target.TAG, "Mounted " + row.getChildCount() + " tabs, nativeHeight=" + nativeHeight
                    + " pageParams=" + pages.getLayoutParams().getClass().getName());
        } catch (RuntimeException | LinkageError failure) {
            if (getParent() == frame) frame.removeView(this);
            if (content.getParent() == this) removeView(content);
            frame.getLayoutParams().height = height;
            frame.addView(content, index, original);
            throw failure;
        }
    }

    private void stripChrome() {
        if (TAOBAO) {
            View background = WeiboBar.find(frame, "uik_navigation_tab_background");
            if (background != null) background.setAlpha(0f);
        } else if (row.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) row.getParent();
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                String name = child.getClass().getSimpleName();
                if (name.equals("BottomCropImage") || name.equals("BottomBgBlur")
                        || name.equals("NavBgBlur") || name.equals("AiTabSelectShadow")) {
                    child.setAlpha(0f);
                }
            }
        }
        if (navBox != null) {
            for (int i = 0; i < navBox.getChildCount(); i++) {
                View child = navBox.getChildAt(i);
                String type = child.getClass().getName();
                if (type.startsWith(JD_BOX + "$") || type.endsWith(".NavBgBlur")) child.setAlpha(0f);
            }
        }
        if (row.getBackground() != null) row.setBackground(null);
        if (frame.getBackground() != null) frame.setBackground(null);
    }

    private void configure(int[] values) {
        boolean night = WeiboBar.dark(this, values[4]);
        if (Arrays.equals(style, values) && dark == night && lastFrameWidth == frame.getWidth()) {
            onHostLayout();
            return;
        }
        boolean replace = style == null || night != dark || style[3] != values[3];
        style = values;
        dark = night;
        if (replace) createLayers();
        lastFrameWidth = frame.getWidth();
        int inset = Math.min(dp(values[2]), Math.max(0, (lastFrameWidth - dp(48 * row.getChildCount())) / 2));
        inset = Math.max(inset, (lastFrameWidth - dp(456)) / 2);
        if (navBox != null) {
            // The system-provided side slot is reserved for JD's separate Joy button.
            inset = Math.max(0, inset - dp(30));
        }
        int height = dp(48 + values[1]);
        bottomSpace = height + dp(values[0]);
        LayoutParams lp = (LayoutParams) getLayoutParams();
        lp.height = height + getPaddingTop() + getPaddingBottom();
        lp.leftMargin = lp.rightMargin = inset - getPaddingLeft();
        lp.bottomMargin = (navBox == null ? dp(values[0]) : 0) - getPaddingBottom();
        setLayoutParams(lp);
        ensureFrameHeight();
        // The native artwork is bottom aligned inside an oversize hit area.
        int excess = TAOBAO ? dp(8) : Math.max(0, nativeHeight - row.getChildAt(0).getHeight());
        content.setTranslationY(-excess / 2f);
        selection = -1;
        slotWidth = 0;
        invalidateOutline();
        updatePage();
    }

    private void ensureFrameHeight() {
        if (navBox != null) {
            if (frame.getClipChildren()) frame.setClipChildren(false);
            if (navBox.getClipChildren()) navBox.setClipChildren(false);
            if (navBox.getParent() instanceof ViewGroup) {
                int gap = ((ViewGroup) navBox.getParent()).getHeight() - navBox.getBottom();
                int offset = Math.min(0, gap - dp(style[0]));
                if (navBox.getTranslationY() != offset) navBox.setTranslationY(offset);
            }
            return;
        }
        ViewGroup.LayoutParams outer = frame.getLayoutParams();
        int desired = bottomSpace + getPaddingTop();
        if (outer.height != desired) {
            outer.height = desired;
            frame.setLayoutParams(outer);
        }
    }

    private void onHostLayout() {
        if (style == null || frame.getParent() == null || row.getParent() == null) return;
        ensureFrameHeight();
        stripChrome();
        updatePage();
    }

    // Only a navigation layout can resize the cached artwork. A layout elsewhere
    // on a product page must not traverse the button subtrees.
    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (!TAOBAO && navBox == null) {
            for (int i = 0; i < row.getChildCount(); i++) {
                View tab = row.getChildAt(i);
                if (tab.getWidth() > 0) syncArtwork(tab, tab.getWidth());
            }
        }
    }

    private void updatePage() {
        if (pages.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) pages.getLayoutParams();
            boolean changed = false;
            if (lp.bottomMargin != 0 && Math.abs(lp.bottomMargin) <= dp(96)) {
                lp.bottomMargin = 0;
                changed = true;
            }
            if (lp instanceof RelativeLayout.LayoutParams) {
                RelativeLayout.LayoutParams relative = (RelativeLayout.LayoutParams) lp;
                if (relative.getRule(RelativeLayout.ABOVE) == frame.getId() && frame.getId() > 0) {
                    relative.removeRule(RelativeLayout.ABOVE);
                    changed = true;
                }
            }
            if (changed) pages.setLayoutParams(lp);
        }
        if (TAOBAO || selection <= 0) liftPrompt(pages, TAOBAO ? 0 : 7);
    }

    // Taobao inserts its guest banner late. JD puts it inside a full-height home overlay.
    private void liftPrompt(ViewGroup parent, int depth) {
        boolean promptParent = TAOBAO || parent.getClass().getName().equals(
                "com.jingdong.app.mall.home.base.HomeRelativeLayout");
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (!(child instanceof ViewGroup) || child.getVisibility() != VISIBLE) continue;
            int gap = parent.getHeight() - child.getBottom();
            if (promptParent && navBox != null && child.getClass().getName().startsWith("com.jingdong.app.mall.home.")
                    && child.getWidth() > pages.getWidth() * 0.85f && child.getHeight() <= dp(80)
                    && gap > dp(40) && gap < dp(130)) {
                child.setTranslationY(Math.min(0, gap - bottomSpace - dp(4)));
            } else if (promptParent && child instanceof RelativeLayout && child.isClickable()
                    && child.getHeight() >= dp(32) && child.getHeight() <= dp(84)
                    && child.getWidth() >= pages.getWidth() * 0.85f && gap >= 0 && gap <= dp(12)) {
                child.setTranslationY(gap - bottomSpace - dp(8));
            } else if (depth > 0 && child.getHeight() >= pages.getHeight() * 0.9f
                    && child.getWidth() == pages.getWidth() && child.getLeft() == 0) {
                liftPrompt((ViewGroup) child, depth - 1);
            }
        }
    }

    private View capsule(int color) {
        View view = new View(getContext());
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(80));
        background.setColor(color);
        view.setBackground(background);
        return view;
    }

    private void createLayers() {
        if (glass != null) {
            removeView(glass);
            removeView(drop);
        }
        if (ConfigProvider.JD && style[3] == 0) {
            glass = new LightGlass(getContext(), dark, false);
            drop = new LightGlass(getContext(), dark, true);
        } else if (Build.VERSION.SDK_INT >= 31) {
            glass = new LiquidGlassPanel(getContext(), pages, density, dark, style[3]);
            DropletPanel lens = new DropletPanel(getContext(), pages, row, density, dark, style[3]);
            lens.setPill(glass);
            drop = lens;
        } else {
            glass = capsule(dark ? 0xe9222228 : 0xe9fafafa);
            drop = capsule(dark ? 0x29ffffff : 0x18000000);
        }
        addView(glass, 0, new LayoutParams(MATCH_PARENT, MATCH_PARENT));
        addView(drop, new LayoutParams(1, 1, Gravity.LEFT | Gravity.CENTER_VERTICAL));
        drag = new DropletDragController(drop, row, density);
        drag.setHost(this);
        drag.setPill(glass);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(this);
        getViewTreeObserver().addOnGlobalLayoutListener(layoutListener);
    }

    @Override protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(this);
        getViewTreeObserver().removeOnGlobalLayoutListener(layoutListener);
        super.onDetachedFromWindow();
    }

    // Classic JD caches the screen-wide slot in each drawable. Mirror the native
    // Joy layout's width update, without changing JD's process-wide defaults.
    private void syncArtwork(View view, int width) {
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) syncArtwork(group.getChildAt(i), width);
            return;
        }
        String type = view.getClass().getSimpleName();
        if (!type.equals("NavigationIconView") && !type.equals("RedPointView")) return;
        Integer previous = artworkWidths.get(view);
        if (previous != null && previous == width) return;
        artworkWidths.put(view, width);
        try {
            view.getClass().getMethod("setRadioWidth", int.class).invoke(view, width);
            view.invalidate();
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.w(Target.TAG, "Cannot update " + type + " width", e);
        }
    }

    @Override public boolean onPreDraw() {
        if (style == null || !row.isShown() || row.getChildCount() == 0) return true;
        if (frame.getWidth() != lastFrameWidth) configure(style);
        if (!TAOBAO && navBox == null) {
            for (int i = 0; i < row.getChildCount(); i++) {
                View child = row.getChildAt(i);
                if (child.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) child.getLayoutParams();
                    if (lp.width != 0 || lp.weight != 1f) {
                        lp.width = 0;
                        lp.weight = 1f;
                        child.setLayoutParams(lp);
                    }
                }
            }
        }
        int width = row.getChildAt(0).getWidth();
        if (width < 1 || glass.getHeight() < 1) return true;
        boolean resized = width != slotWidth;
        if (resized) {
            slotWidth = width;
            LayoutParams lp = (LayoutParams) drop.getLayoutParams();
            lp.width = Math.max(1, width - dp(4));
            lp.height = glass.getHeight() - dp(6);
            drop.setLayoutParams(lp);
        }
        int next = TabBarBridge.selectedIndex(row);
        if (resized || selection != next) {
            // JD switches to white controls on the Joy layout's full-screen video tab.
            boolean night = dark;
            if (glass instanceof LightGlass) {
                night |= navBox != null && row.getChildAt(next).getId() == 2;
                ((LightGlass) glass).setNight(night);
                ((LightGlass) drop).setNight(night);
            }
            for (int i = 0; i < row.getChildCount(); i++) {
                View tab = row.getChildAt(i);
                if (night && i != next) {
                    if (tab.getLayerType() == LAYER_TYPE_NONE) {
                        tab.setLayerType(LAYER_TYPE_HARDWARE, nightIcons);
                        tinted.put(tab, true);
                    }
                } else if (tinted.remove(tab) != null) {
                    tab.setLayerType(LAYER_TYPE_NONE, null);
                }
            }
            selection = next;
            drag.animateToIndex(next, resized);
            stripChrome();
            updatePage();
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

    @Override public boolean onInterceptTouchEvent(MotionEvent event) { return drag.onIntercept(event); }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (drag.onTouch(event)) return true;
        if (event.getActionMasked() != MotionEvent.ACTION_DOWN && drag.onIntercept(event)) {
            return drag.onTouch(event);
        }
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            int index = (int) ((event.getX() - glass.getX()) * row.getChildCount() / Math.max(1, glass.getWidth()));
            if (index >= 0 && index < row.getChildCount() && event.getY() >= glass.getY()
                    && event.getY() <= glass.getY() + glass.getHeight()) {
                TabBarBridge.click(row.getChildAt(index));
            }
        }
        return true;
    }
}
