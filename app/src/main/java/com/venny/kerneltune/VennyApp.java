package com.venny.kerneltune;

import android.app.Application;

import com.topjohnwu.superuser.Shell;
import com.venny.kerneltune.utils.root.RootUtils;

public class VennyApp extends Application {

    static {
        Shell.setDefaultBuilder(Shell.Builder.create()
                .setFlags(Shell.FLAG_MOUNT_MASTER)
                .setTimeout(15));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        RootUtils.init(this);
    }
}
