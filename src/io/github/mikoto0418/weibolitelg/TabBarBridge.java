package io.github.mikoto0418.weibolitelg;

import android.view.View;
import android.view.ViewGroup;

/** The host retains the original four ImageViews, including their listeners and selected state. */
final class TabBarBridge {
    private TabBarBridge() {}

    static int tabCount(ViewGroup row) {
        return row != null && row.getParent() instanceof WeiboBar
                ? ((WeiboBar) row.getParent()).icons.length : 0;
    }

    static View tabAt(ViewGroup row, int index) {
        if (index < 0 || index >= tabCount(row)) return null;
        return ((WeiboBar) row.getParent()).icons[index];
    }

    static int selectedIndex(ViewGroup row) {
        for (int i = 0; i < tabCount(row); i++) {
            if (tabAt(row, i).isSelected()) return i;
        }
        return 0;
    }
}
