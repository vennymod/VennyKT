package com.venny.kerneltune.utils.kernel.boefflawakelock;

import android.content.Context;

import com.venny.kerneltune.fragments.ApplyOnBootFragment;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.root.Control;
import com.venny.kerneltune.utils.root.RootUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Created by Morogoku on 27/10/2017.
 *
 * Wakelocks array items
 * 0 name
 * 1 active_count
 * 2 event_count
 * 3 wakeup_count
 * 4 expire_count
 * 5 active_since
 * 6 total_time
 * 7 max_time
 * 8 last_change
 * 9 prevent_suspend_time
 * 10 time_while_screen_off
 *
 */

public class BoefflaWakelock {

    private static final String PARENT = "/sys/devices/virtual/misc/boeffla_wakelock_blocker";
    private static final String VERSION = PARENT + "/version";
    //private static final String DEBUG = PARENT + "/debug";
    private static final String WAKELOCK_BLOCKER = PARENT + "/wakelock_blocker";
    private static final String WAKELOCK_BLOCKER_DEFAULT = PARENT + "/wakelock_blocker_default";
    private static final String WAKELOCK_SOURCES = "/sys/kernel/debug/wakeup_sources";

    // Wakelocks Order: 0-Name, 1-Time, 2-Wakeups
    private static int mWakelockOrder = 1;


    public static String getVersion(){
        return Utils.readFile(VERSION);
    }

    public static void CopyWakelockBlockerDefault() {
        String wbd = Utils.readFile(WAKELOCK_BLOCKER_DEFAULT);
        if (wbd == null || wbd.isEmpty()) return;

        String list = Utils.readFile(WAKELOCK_BLOCKER);
        if (list == null || list.isEmpty()) {
            list = wbd;
        } else {
            list = list + ";" + wbd;
        }
        RootUtils.runCommand("echo '" + list + "' > " + WAKELOCK_BLOCKER
                + " && echo '' > " + WAKELOCK_BLOCKER_DEFAULT);
    }

    public static void setWakelockBlocked(String wakelock, Context context) {
        String list = Utils.readFile(WAKELOCK_BLOCKER);
        if (list == null || list.isEmpty()) {
            list = wakelock;
        } else {
            list += ";" + wakelock;
        }

        run(Control.write(list, WAKELOCK_BLOCKER), WAKELOCK_BLOCKER, context);
    }

    public static void setWakelockAllowed(String wakelock, Context context) {
        StringBuilder list = new StringBuilder();
        String blocker = Utils.readFile(WAKELOCK_BLOCKER);
        if (blocker != null && !blocker.isEmpty()) {
            for (String wake : blocker.split(";")) {
                if (!wake.contentEquals(wakelock)) {
                    if (list.length() == 0) {
                        list.append(wake);
                    } else {
                        list.append(";").append(wake);
                    }
                }
            }
        }

        run(Control.write(list.toString(), WAKELOCK_BLOCKER), WAKELOCK_BLOCKER, context);
    }

    public static int getWakelockOrder(){
        return mWakelockOrder;
    }

    public static void setWakelockOrder(int order){
        mWakelockOrder = order;
    }

    public static List<WakeLockInfo> getWakelockInfo() {
        List<WakeLockInfo> wakelocksinfo = new ArrayList<>();

        String sources = Utils.readFile(WAKELOCK_SOURCES);
        if (sources != null && !sources.isEmpty()) {
            for (String line : sources.split("\\r?\\n")) {
                if (line.startsWith("name")) continue;
                String[] wl = line.split("\\s+");
                if (wl.length < 7) continue;
                wakelocksinfo.add(new WakeLockInfo(wl[0], Utils.strToInt(wl[6]), Utils.strToInt(wl[3])));
            }
        }

        String blocker = Utils.readFile(WAKELOCK_BLOCKER);
        if (blocker != null && !blocker.isEmpty()) {
            Set<String> blocked = new HashSet<>(Arrays.asList(blocker.split(";")));
            for (WakeLockInfo wakeLockInfo : wakelocksinfo) {
                if (blocked.contains(wakeLockInfo.wName)) {
                    wakeLockInfo.wState = false;
                }
            }
        }

        Collections.sort(wakelocksinfo, (w2, w1) -> {
            if(mWakelockOrder == 0) {
                return w2.wName.compareTo(w1.wName);
            } else if ( mWakelockOrder == 1){
                return Integer.compare(w1.wTime, w2.wTime);
            } else if (mWakelockOrder == 2){
                return Integer.compare(w1.wWakeups, w2.wWakeups);
            }
            return 0;
        });

        return wakelocksinfo;
    }

    private static void run(String command, String id, Context context) {
        Control.runSetting(command, ApplyOnBootFragment.BOEFFLA_WAKELOCK, id, context);
    }

    public static boolean supported() {
        return Utils.existFile(PARENT);
    }
}
