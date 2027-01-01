package com.venny.kerneltune.utils.kernel.spectrum;

import android.content.Context;

import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.root.RootUtils;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Created by Morogoku on 28/07/2017.
 */

public class Spectrum {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    public static int getSuProfile(){
        return Utils.strToInt(RootUtils.runCommand("getprop persist.spectrum.profile"));
    }

    static int getProfile(Context context){
        return AppSettings.getInt("spectrum_profile", 0 , context);
    }

    // Method that interprets a profile and sets it
    public static void setProfile(int profile, Context context) {
        int numProfiles = 3;
        if (profile > numProfiles || profile < 0) profile = 0;

        setProp(profile, context);
    }

    // Method that sets system property
    private static void setProp(final int profile, Context context) {
        final Context appContext = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            AppSettings.saveInt("spectrum_profile", profile, appContext);
            RootUtils.runCommand("setprop persist.spectrum.profile " + profile);
        });
    }

    public static boolean suSupported(){
        return RootUtils.runCommand("getprop spectrum.support").equals("1");
    }

    public static boolean supported(Context context){
        return AppSettings.getBoolean("spectrum_supported", false, context);
    }
}
