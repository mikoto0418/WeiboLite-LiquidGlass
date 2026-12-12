package io.github.mikoto0418.weibolitelg;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TabHost;
import android.widget.TabWidget;

/** Resolve visual slots independently from the app's navigation IDs. */
final class TabBarBridge {
    private TabBarBridge() {}

    static int tabCount(ViewGroup row) {
        if (row == null) return 0;
        if (row.getParent() instanceof WeiboBar) return ((WeiboBar) row.getParent()).icons.length;
        return row.getChildCount();
    }

    static View tabAt(ViewGroup row, int index) {
        if (index < 0 || index >= tabCount(row)) return null;
        if (row.getParent() instanceof WeiboBar) return ((WeiboBar) row.getParent()).icons[index];
        return row.getChildAt(index);
    }

    // JD attaches state and events to an inner touch surface with the same ID as its button.
    private static View touchTarget(View view) {
        if (view.isClickable()) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                View child = group.getChildAt(i);
                if (child.getVisibility() != View.VISIBLE) continue;
                View target = touchTarget(child);
                if (target != null && (view.getId() == View.NO_ID || target.getId() == view.getId())) {
                    return target;
                }
            }
        }
        return null;
    }

    static void click(View tab) {
        View target = touchTarget(tab);
        if (target != null && target.isEnabled() && target.isShown()) target.performClick();
    }

    static int selectedIndex(ViewGroup row) {
        if (row instanceof TabWidget) {
            View parent = row;
            while (parent.getParent() instanceof View) {
                parent = (View) parent.getParent();
                if (parent instanceof TabHost) return Math.max(0, ((TabHost) parent).getCurrentTab());
            }
        }
        for (int i = 0; i < tabCount(row); i++) {
            View tab = tabAt(row, i);
            if (tab.isSelected()) return i;
            View target = touchTarget(tab);
            if (target != null && target.isSelected()) return i;
        }
        return 0;
    }
}
