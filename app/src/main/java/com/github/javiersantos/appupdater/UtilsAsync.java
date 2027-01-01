package com.github.javiersantos.appupdater;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.github.javiersantos.appupdater.enums.AppUpdaterError;
import com.github.javiersantos.appupdater.objects.Update;

import java.lang.ref.WeakReference;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

class UtilsAsync {

    private static final ExecutorService sExecutor = Executors.newSingleThreadExecutor();
    private static final Handler sMainHandler = new Handler(Looper.getMainLooper());

    static class LatestAppVersion {
        private final WeakReference<Context> contextRef;
        private final LibraryPreferences libraryPreferences;
        private final String jsonUrl;
        private final AppUpdater.LibraryListener listener;

        public LatestAppVersion(Context context, String jsonUrl, AppUpdater.LibraryListener listener) {
            this.contextRef = new WeakReference<>(context);
            this.libraryPreferences = new LibraryPreferences(context);
            this.jsonUrl = jsonUrl;
            this.listener = listener;
        }

        void execute() {
            Context context = contextRef.get();
            if (context == null || listener == null) {
                return;
            }
            if (!UtilsLibrary.isNetworkAvailable(context)) {
                listener.onFailed(AppUpdaterError.NETWORK_NOT_AVAILABLE);
                return;
            }
            if (!libraryPreferences.getAppUpdaterShow()) {
                return;
            }
            if (jsonUrl == null || !UtilsLibrary.isStringAnUrl(jsonUrl)) {
                listener.onFailed(AppUpdaterError.JSON_URL_MALFORMED);
                return;
            }

            sExecutor.submit(() -> {
                Update update = UtilsLibrary.getLatestAppVersion(jsonUrl);
                if (update == null) {
                    sMainHandler.post(() -> listener.onFailed(AppUpdaterError.JSON_ERROR));
                    return;
                }
                if (UtilsLibrary.isStringAVersion(update.getLatestVersion())) {
                    sMainHandler.post(() -> listener.onSuccess(update));
                }
            });
        }
    }
}
