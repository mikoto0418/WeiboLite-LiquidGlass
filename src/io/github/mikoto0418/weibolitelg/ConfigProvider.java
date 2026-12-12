package io.github.mikoto0418.weibolitelg;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/** Only the public appearance parameters are readable from another process. */
public final class ConfigProvider extends ContentProvider {
    static final Uri URI = Uri.parse("content://io.github.mikoto0418.weibolitelg.config/style");
    static final String[] KEYS = {"bottom", "height", "sides", "blur", "theme"};
    static final int[] DEFAULTS = {24, 12, 30, 4, 0};
    static final int[] MAX = {48, 24, 48, 16, 2};

    static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("style", Context.MODE_PRIVATE);
    }

    static int[] read(Context context) {
        int[] values = DEFAULTS.clone();
        SharedPreferences preferences = preferences(context);
        for (int i = 0; i < values.length; i++) {
            values[i] = preferences.getInt(KEYS[i], values[i]);
        }
        return values;
    }

    @Override public boolean onCreate() { return true; }

    @Override public Cursor query(Uri uri, String[] projection, String where, String[] args, String order) {
        if (!URI.equals(uri)) return null;
        MatrixCursor result = new MatrixCursor(KEYS, 1);
        MatrixCursor.RowBuilder row = result.newRow();
        for (int value : read(getContext())) row.add(value);
        return result;
    }

    @Override public String getType(Uri uri) { return "vnd.android.cursor.item/vnd.weibolitelg.style"; }
    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String where, String[] args) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues v, String where, String[] args) {
        throw new UnsupportedOperationException();
    }
}
