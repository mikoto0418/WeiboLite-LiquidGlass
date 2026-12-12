package io.github.mikoto0418.weibolitelg;

import android.app.Activity;
import android.app.Instrumentation;
import android.database.Cursor;
import android.util.Log;
import android.view.View;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.libxposed.api.XposedModule;

public final class LiquidGlassModule extends XposedModule {
    private static final String PACKAGE = "com.sina.weibolite";
    private static final String MAIN = "com.weico.international.activity.MainFragmentActivity";
    private final ExecutorService configReader = Executors.newSingleThreadExecutor();

    @Override public void onModuleLoaded(ModuleLoadedParam param) {
        if (!PACKAGE.equals(param.getProcessName())) {
            detach();
            return;
        }
        try {
            hook(Instrumentation.class.getMethod("callActivityOnResume", Activity.class))
                    .setExceptionMode(ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        Activity activity = (Activity) chain.getArg(0);
                        if (MAIN.equals(activity.getClass().getName()) && PACKAGE.equals(activity.getPackageName())) {
                            View decor = activity.getWindow().getDecorView();
                            configReader.execute(() -> {
                                int[] style = readStyle(activity);
                                decor.post(() -> {
                                    if (!activity.isDestroyed() && !activity.isFinishing()) {
                                        WeiboBar.install(decor, style);
                                    }
                                });
                            });
                        }
                        return result;
                    });
            log(Log.INFO, "WeiboLiteLG", "Watching MainFragmentActivity");
        } catch (ReflectiveOperationException e) {
            log(Log.ERROR, "WeiboLiteLG", "Cannot watch activity resume", e);
        }
    }

    private int[] readStyle(Activity activity) {
        int[] values = ConfigProvider.DEFAULTS.clone();
        try (Cursor cursor = activity.getContentResolver().query(ConfigProvider.URI, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                for (int i = 0; i < values.length; i++) {
                    int value = cursor.getInt(cursor.getColumnIndexOrThrow(ConfigProvider.KEYS[i]));
                    values[i] = Math.max(i == 3 ? 1 : 0, Math.min(ConfigProvider.MAX[i], value));
                }
            }
        } catch (RuntimeException e) {
            log(Log.WARN, "WeiboLiteLG", "Using default appearance", e);
        }
        return values;
    }
}
