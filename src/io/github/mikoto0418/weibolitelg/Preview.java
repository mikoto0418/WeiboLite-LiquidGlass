package io.github.mikoto0418.weibolitelg;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** A local, interactive sample. No host resources or networking required. */
final class Preview extends RelativeLayout {
    private static final boolean JD = Target.HOST.equals("com.jingdong.app.mall");
    private static final boolean WEIBO = Target.HOST.equals("com.sina.weibolite");
    private final ImageView[] icons = new ImageView[WEIBO ? 4 : 5];
    private final TextView[] labels = new TextView[icons.length];
    private final Landscape scene;
    final WeiboBar bar;

    Preview(Context context, int[] style, int selection) {
        super(context);
        boolean dark = WeiboBar.dark(this, style[4]);
        int accent = JD ? 0xffee2541 : (dark ? 0xffffae61 : 0xffdc5011);
        FrameLayout pages = new FrameLayout(context);
        scene = new Landscape(context, dark);
        pages.addView(scene);
        addView(pages, new LayoutParams(-1, -1));
        TextView badge = new TextView(context);
        FrameLayout row = new FrameLayout(context) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int column = MeasureSpec.getSize(widthSpec) / icons.length;
                for (int i = 0; i < icons.length; i++) {
                    icons[i].getLayoutParams().width = column;
                    labels[i].getLayoutParams().width = column;
                }
                super.onMeasure(widthSpec, heightSpec);
            }

            @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
                int width = getWidth() / icons.length;
                for (int i = 0; i < icons.length; i++) {
                    int x = i * width;
                    icons[i].layout(x, 0, x + width, getHeight());
                    labels[i].layout(x, getHeight() - dp(17), x + width, getHeight());
                }
                int start = width * 5 / 2 + dp(6);
                badge.layout(start, 0, start + dp(15), dp(15));
            }
        };
        row.setId(View.generateViewId());
        String[] names = WEIBO ? new String[]{"首页", "探索", "消息", "我的"}
                : new String[]{"首页", JD ? "补贴" : "视频", "消息", "购物车", JD ? "我的" : "我的淘宝"};
        int[] symbols = WEIBO
                ? new int[]{R.drawable.home, R.drawable.explore, R.drawable.messages, R.drawable.profile}
                : new int[]{R.drawable.home, JD ? R.drawable.explore : R.drawable.video,
                        R.drawable.messages, R.drawable.cart, R.drawable.profile};
        for (int i = 0; i < icons.length; i++) {
            int index = i;
            ImageView icon = icons[i] = new ImageView(context);
            icon.setImageResource(symbols[i]);
            icon.setImageTintList(ColorStateList.valueOf(accent));
            icon.setPadding(0, dp(4), 0, dp(18));
            icon.setContentDescription(names[i]);
            icon.setOnClickListener(view -> select(index));
            row.addView(icon, new FrameLayout.LayoutParams(1, -1));
            TextView label = labels[i] = new TextView(context);
            label.setText(names[i]);
            label.setTextSize(11);
            label.setGravity(Gravity.CENTER);
            label.setIncludeFontPadding(false);
            label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(label, new FrameLayout.LayoutParams(1, dp(17), Gravity.BOTTOM));
        }
        badge.setText("3");
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(10);
        badge.setGravity(Gravity.CENTER);
        badge.setIncludeFontPadding(false);
        GradientDrawable dot = new GradientDrawable();
        dot.setColor(0xffed372e);
        dot.setShape(GradientDrawable.OVAL);
        badge.setBackground(dot);
        row.addView(badge, new FrameLayout.LayoutParams(dp(15), dp(15)));
        LayoutParams position = new LayoutParams(-1, dp(48));
        position.addRule(ALIGN_PARENT_BOTTOM);
        addView(row, position);
        select(selection);
        bar = WeiboBar.mount(pages, row, icons, labels, style);
    }

    int selected() {
        return TabBarBridge.selectedIndex((android.view.ViewGroup) icons[0].getParent());
    }

    private void select(int index) {
        for (int i = 0; i < icons.length; i++) {
            icons[i].setSelected(i == index);
            labels[i].setSelected(i == index);
        }
        scene.select(index);
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    /** Pan the sky and overlapping ridges so the lens has real moving content to sample. */
    private static final class Landscape extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path ridge = new Path();
        private final boolean night;
        private final int[] colors;
        private float shift;
        private android.animation.ValueAnimator motion;

        Landscape(Context context, boolean night) {
            super(context);
            this.night = night;
            colors = night
                    ? new int[]{0xff464886, 0xff4355a4, 0xff384175, 0xff22294f, 0xff111838}
                    : new int[]{0xfffd9571, 0xffdd7091, 0xff9f73b6, 0xff5657a0, 0xff323874};
        }

        void select(int index) {
            if (motion != null) motion.cancel();
            motion = android.animation.ValueAnimator.ofFloat(shift, index * 0.14f);
            motion.setDuration(400);
            motion.addUpdateListener(a -> {
                shift = (float) a.getAnimatedValue();
                invalidate();
            });
            motion.start();
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            int[] sky = night ? new int[]{0xff101730, 0xff364080, 0xffa379ab}
                    : new int[]{0xff879bea, 0xffffbaae, 0xffffdf98};
            paint.setShader(new LinearGradient(0, 0, w * 0.15f, h * 0.68f,
                    sky, null, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
            float sunX = w * (0.73f - shift * 0.36f), sunY = h * 0.38f;
            paint.setShader(new RadialGradient(sunX, sunY, h * 0.45f,
                    night ? 0x6396baff : 0xccffedbf, 0x00ffd597, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
            paint.setColor(night ? 0xffebefff : 0xfffff4ce);
            canvas.drawCircle(sunX, sunY, h * 0.125f, paint);
            if (night) {
                for (int i = 1; i < 70; i++) {
                    paint.setAlpha(90 + i * 31 % 160);
                    canvas.drawCircle(w * (i * 137 % 211) / 211f,
                            h * (i * i % 157) / 302f, h * (0.001f + i % 3 * 0.0008f), paint);
                }
            }
            for (int i = 0; i < colors.length; i++) {
                float offset = i * 2.1f + shift * (i + 1);
                ridge.rewind();
                ridge.moveTo(0, h);
                for (int x = 0; x <= w + 2; x += 2) {
                    double u = x / w;
                    double height = 0.49 + 0.106 * i + 0.115 * Math.sin(4.4 * u + offset)
                            + 0.046 * Math.cos(8.7 * u + offset) + 0.007 * Math.sin(35 * u + offset);
                    ridge.lineTo(x, (float) (h * height));
                }
                ridge.lineTo(w, h);
                ridge.close();
                paint.setShader(new LinearGradient(0, h * (0.32f + i * 0.1f), w * 0.6f, h,
                        colors[i], colors[Math.min(i + 1, 4)], Shader.TileMode.CLAMP));
                canvas.drawPath(ridge, paint);
            }
        }
    }
}
