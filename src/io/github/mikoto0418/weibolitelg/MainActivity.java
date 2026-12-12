package io.github.mikoto0418.weibolitelg;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;

public final class MainActivity extends Activity {
    private int[] values;
    private Preview preview;
    private int ink, muted, paper, card, accent;
    private boolean dark;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            grantUriPermission(Target.HOST, ConfigProvider.URI, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {
            // The host can be absent while the user explores the standalone preview.
        }
        values = ConfigProvider.read(this);
        render(state == null ? 0 : state.getInt("selection"));
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("selection", preview.selected());
    }

    private void render(int index) {
        ScrollView scroll = new ScrollView(this);
        dark = WeiboBar.dark(scroll, values[4]);
        ink = dark ? 0xfff5f5fa : 0xff1e2029;
        muted = dark ? 0xffb8b8c5 : 0xff686975;
        paper = dark ? 0xff121216 : 0xfff5f5f8;
        card = dark ? 0xff222228 : 0xffffffff;
        accent = dark ? 0xffff9766 : 0xffce481a;
        scroll.setBackgroundColor(paper);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            scroll.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets safe = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return insets;
            });
        }
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 :
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setStatusBarColor(paper);
        getWindow().setNavigationBarColor(paper);
        LinearLayout body = column();
        body.setPadding(dp(18), dp(14), dp(18), dp(18));
        scroll.addView(body);
        LinearLayout heading = row();
        heading.addView(text("液态玻璃", 28, ink, true), weight(-2));
        TextView reset = text("恢复默认", 14, accent, true);
        reset.setGravity(Gravity.CENTER);
        reset.setOnClickListener(v -> {
            ConfigProvider.preferences(this).edit().clear().apply();
            values = ConfigProvider.DEFAULTS.clone();
            render(0);
        });
        heading.addView(reset, dp(80), dp(48));
        body.addView(heading);
        body.addView(text(Target.LABEL + "  ·  底栏预览", 14, muted, false));
        preview = new Preview(this, values, index);
        preview.setBackground(shape(card, 24));
        preview.setClipToOutline(true);
        LinearLayout.LayoutParams area = new LinearLayout.LayoutParams(-1, dp(212));
        area.topMargin = dp(16);
        area.bottomMargin = dp(18);
        body.addView(preview, area);
        LinearLayout themes = row();
        themes.setPadding(dp(4), dp(4), dp(4), dp(4));
        themes.setBackground(shape(dark ? 0xff292930 : 0xffe6e6ec, 16));
        String[] names = {"跟随系统", "浅色", "深色"};
        for (int i = 0; i < names.length; i++) {
            int mode = i;
            TextView tab = text(names[i], 14, i == values[4] ? ink : muted, i == values[4]);
            tab.setGravity(Gravity.CENTER);
            tab.setSelected(i == values[4]);
            if (tab.isSelected()) tab.setBackground(shape(dark ? 0xff47474f : card, 13));
            tab.setOnClickListener(v -> {
                if (mode == values[4]) return;
                save(4, mode);
                render(preview.selected());
            });
            themes.addView(tab, weight(dp(42)));
        }
        body.addView(themes);
        LinearLayout settings = column();
        settings.setBackground(shape(card, 22));
        settings.setPadding(dp(18), dp(10), dp(18), dp(8));
        LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(-1, -2);
        box.topMargin = dp(14);
        body.addView(settings, box);
        String[] labels = {"底部距离", "额外高度", "两侧边距", "背景模糊"};
        for (int i = 0; i < 3; i++) addSlider(settings, labels[i], i);
        if (ConfigProvider.JD && android.os.Build.VERSION.SDK_INT >= 31) {
            Switch live = new Switch(this);
            live.setText("实时背景模糊");
            live.setTextColor(ink);
            live.setTextSize(15);
            live.setChecked(values[3] > 0);
            live.setOnCheckedChangeListener((button, enabled) -> {
                ConfigProvider.preferences(this).edit().putBoolean(ConfigProvider.LIVE_BLUR, enabled).apply();
                values = ConfigProvider.read(this);
                render(preview.selected());
            });
            settings.addView(live, -1, dp(48));
            settings.addView(text("关闭时使用轻量玻璃，保留拖动和回弹。开启后切页可能变慢。", 13, muted, false));
        }
        if (values[3] > 0) addSlider(settings, labels[3], 3);
        TextView help = text("在 LSPosed 中勾选" + Target.LABEL + "，首次启用后强行停止" + Target.LABEL
                + "并重新打开。调整参数后切回首页即可。", 13, muted, false);
        help.setPadding(dp(6), dp(14), dp(6), dp(6));
        help.setLineSpacing(dp(3), 1);
        body.addView(help);
        setContentView(scroll);
    }

    private void addSlider(LinearLayout parent, String title, int index) {
        LinearLayout line = row();
        line.addView(text(title, 15, ink, true), weight(-2));
        TextView value = text(values[index] + " dp", 14, accent, true);
        line.addView(value);
        parent.addView(line, -1, dp(30));
        SeekBar slider = new SeekBar(this);
        slider.setContentDescription(title);
        slider.setMin(index == 3 ? 1 : 0);
        slider.setMax(ConfigProvider.MAX[index]);
        slider.setProgress(values[index]);
        slider.setThumbTintList(ColorStateList.valueOf(accent));
        slider.setProgressTintList(ColorStateList.valueOf(accent));
        slider.setProgressBackgroundTintList(ColorStateList.valueOf(dark ? 0xff595962 : 0xffd9dae1));
        slider.setPadding(dp(10), 0, dp(10), 0);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int amount, boolean user) {
                if (!user) return;
                save(index, amount);
                value.setText(amount + " dp");
                preview.bar.configure(values);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        parent.addView(slider, -1, dp(38));
    }

    private void save(int key, int amount) {
        values[key] = amount;
        ConfigProvider.preferences(this).edit().putInt(ConfigProvider.KEYS[key], amount).apply();
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }

    private LinearLayout.LayoutParams weight(int height) {
        return new LinearLayout.LayoutParams(0, height, 1);
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView label = new TextView(this);
        label.setText(value);
        label.setTextSize(size);
        label.setTextColor(color);
        if (bold) label.setTypeface(Typeface.DEFAULT_BOLD);
        return label;
    }
}
