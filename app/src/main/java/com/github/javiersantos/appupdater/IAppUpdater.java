package com.github.javiersantos.appupdater;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;

import com.github.javiersantos.appupdater.enums.AppUpdaterError;
import com.github.javiersantos.appupdater.enums.Display;
import com.github.javiersantos.appupdater.enums.UpdateFrom;
import com.github.javiersantos.appupdater.objects.Update;

public interface IAppUpdater {
    AppUpdater setDisplay(Display display);

    AppUpdater setUpdateFrom(UpdateFrom updateFrom);

    AppUpdater setUpdateJSON(@NonNull String jsonUrl);

    AppUpdater showAppUpdated(boolean res);

    AppUpdater setIcon(@DrawableRes int iconRes);

    void start();

    interface LibraryListener {
        void onSuccess(Update update);

        void onFailed(AppUpdaterError error);
    }
}
