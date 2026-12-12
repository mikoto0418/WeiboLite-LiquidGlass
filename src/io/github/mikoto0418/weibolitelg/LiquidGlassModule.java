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
    private final ExecutorService configReader = Executors.newSingleThreadExecutor();

    @Override public void onModuleLoaded(ModuleLoadedParam param) {
        if (!Target.HOST.equals(param.getProcessName())) {
            detach();
            return;
        }
        try {
            hook(Instrumentation.class.getMethod("callActivityOnResume", Activity.class))
                    .setExceptionMode(ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        Activity activity = (Activity) chain.getArg(0);
                        if (Target.MAIN.equals(activity.getClass().getName()) && Target.HOST.equals(activity.getPackageName())) {
                            View decor = activity.getWindow().getDecorView();
                            configReader.execute(() -> {
                                int[] style = readStyle(activity);
                                decor.post(() -> {
                                    if (!activity.isDestroyed() && !activity.isFinishing()) {
                                        if (Target.HOST.equals("com.sina.weibolite")) {
                                            WeiboBar.install(decor, style);
                                        } else {
                                            ShoppingBar.watch(decor, style);
                                        }
                                    }
                                });
                            });
                        }
                        return result;
                    });
            log(Log.INFO, Target.TAG, "Watching " + Target.MAIN);
        } catch (ReflectiveOperationException e) {
            log(Log.ERROR, Target.TAG, "Cannot watch activity resume", e);
        }
    }

    private int[] readStyle(Activity activity) {
        int[] values = ConfigProvider.DEFAULTS.clone();
        try (Cursor cursor = activity.getContentResolver().query(ConfigProvider.URI, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                for (int i = 0; i < values.length; i++) {
                    int value = cursor.getInt(cursor.getColumnIndexOrThrow(ConfigProvider.KEYS[i]));
                    values[i] = Math.max(i == 3 && !ConfigProvider.JD ? 1 : 0, Math.min(ConfigProvider.MAX[i], value));
                }
            }
        } catch (RuntimeException e) {
            log(Log.WARN, Target.TAG, "Using default appearance", e);
        }
        return values;
    }
}
