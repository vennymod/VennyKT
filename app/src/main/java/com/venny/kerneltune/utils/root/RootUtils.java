/*
 * Copyright (C) 2015-2016 Willi Ye <williye97@gmail.com>
 *
 * This file is part of Kernel Adiutor.
 *
 * Kernel Adiutor is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Kernel Adiutor is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Kernel Adiutor.  If not, see <http://www.gnu.org/licenses/>.
 *
 */
package com.venny.kerneltune.utils.root;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;

import com.topjohnwu.superuser.Shell;
import com.topjohnwu.superuser.ipc.RootService;
import com.topjohnwu.superuser.nio.FileSystemManager;
import com.venny.kerneltune.services.root.RootFileService;
import com.venny.kerneltune.utils.Log;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Created by willi on 30.12.15.
 */
public class RootUtils {

    private static final AtomicBoolean sBindRequested = new AtomicBoolean();

    private static volatile Context sAppContext;
    private static volatile FileSystemManager sRemoteFs;
    private static volatile SU sInstance;
    private static final ThreadLocal<Long> sCommandTimeoutMillis = new ThreadLocal<>();

    private static final ServiceConnection sFsConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            try {
                sRemoteFs = FileSystemManager.getRemote(binder);
            } catch (RemoteException e) {
                Log.e("Failed to connect RootFileService: " + e.getMessage());
                sBindRequested.set(false);
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            sRemoteFs = null;
            sBindRequested.set(false);
        }
    };

    public static void init(Context context) {
        sAppContext = context.getApplicationContext();
    }

    public static void bindRootService() {
        if (sRemoteFs != null || sAppContext == null) {
            return;
        }
        if (!sBindRequested.compareAndSet(false, true)) {
            return;
        }
        Intent intent = new Intent(sAppContext, RootFileService.class);
        if (Looper.myLooper() == Looper.getMainLooper()) {
            RootService.bind(intent, sFsConnection);
        } else {
            new Handler(Looper.getMainLooper()).post(() -> RootService.bind(intent, sFsConnection));
        }
    }

    public static FileSystemManager getRemoteFileSystem() {
        FileSystemManager fs = sRemoteFs;
        if (fs == null && sAppContext != null && Boolean.TRUE.equals(Shell.isAppGrantedRoot())) {
            bindRootService();
        }
        return fs;
    }

    public static boolean rootAccess() {
        Shell shell = Shell.getShell();
        boolean granted = shell.isRoot();
        if (granted) {
            bindRootService();
        }
        return granted;
    }

    public static boolean busyboxInstalled() {
        return !runCommand("command -v busybox || command -v toybox").isEmpty();
    }

    public static String shellQuote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }

    public static void chmod(String file, String permission) {
        chmod(file, permission, getSU());
    }

    public static void chmod(String file, String permission, SU su) {
        su.runCommand("chmod " + shellQuote(permission) + " " + shellQuote(file));
    }

    public static String getProp(String prop) {
        return runCommand("getprop " + shellQuote(prop));
    }

    public static void mount(boolean writeable, String mountpoint) {
        mount(writeable, mountpoint, getSU());
    }

    public static void mount(boolean writeable, String mountpoint, SU su) {
        String mode = writeable ? "rw" : "ro";
        String quoted = shellQuote(mountpoint);
        su.runCommand(String.format(
                "mount -o remount,%1$s %2$s %2$s || mount -o remount,%1$s %2$s || mount -o %1$s,remount %2$s",
                mode, quoted));
    }

    public static String runScript(String text, String... arguments) {
        return runScript(text, getSU(), arguments);
    }

    public static String runScript(String text, SU su, String... arguments) {
        String dir = "/data/.vennykt";
        String path = dir + "/.tmp_" + UUID.randomUUID().toString().replace("-", "") + ".sh";
        String quotedDir = shellQuote(dir);
        String quotedPath = shellQuote(path);
        String delimiter = "VENNYKT_EOF";
        while (text.contains(delimiter)) {
            delimiter += "_";
        }
        try {
            su.runCommand("mkdir -p " + quotedDir + " && chmod 700 " + quotedDir
                    + " && cat << '" + delimiter + "' > " + quotedPath + "\n"
                    + text + "\n" + delimiter + "\nchmod 700 " + quotedPath);
            StringBuilder cmd = new StringBuilder(quotedPath);
            for (String arg : arguments) {
                cmd.append(" ").append(shellQuote(arg));
            }
            return su.runCommand(cmd.toString());
        } finally {
            su.runCommand("rm -f " + quotedPath);
        }
    }

    public static synchronized void closeSU() {
        if (sInstance != null) {
            sInstance.close(true);
            sInstance = null;
        }
    }

    public static String runCommand(String command) {
        return getSU().runCommand(command);
    }

    public static void setCommandTimeoutForCurrentThread(long timeoutMillis) {
        if (timeoutMillis > 0) {
            sCommandTimeoutMillis.set(timeoutMillis);
        } else {
            sCommandTimeoutMillis.remove();
        }
    }

    public static void clearCommandTimeoutForCurrentThread() {
        sCommandTimeoutMillis.remove();
    }

    private static long getCommandTimeoutForCurrentThread() {
        Long timeoutMillis = sCommandTimeoutMillis.get();
        return timeoutMillis != null ? timeoutMillis : 0;
    }

    public static synchronized SU getSU() {
        if (sInstance == null || sInstance.isClosed() || sInstance.mDenied) {
            sInstance = new SU(Shell.getShell(), true, false);
        }
        return sInstance;
    }

    public static class SU {

        private final Shell mShell;
        private final boolean mShared;
        private final boolean mLog;
        private volatile boolean mClosed;
        public volatile boolean mDenied;

        public SU() {
            this(true, false);
        }

        public SU(boolean root, boolean log) {
            mShared = false;
            mLog = log;
            mShell = Shell.Builder.create()
                    .setFlags(root ? Shell.FLAG_MOUNT_MASTER : Shell.FLAG_NON_ROOT_SHELL)
                    .setTimeout(15)
                    .build();
            mDenied = root && !mShell.isRoot();
            if (log) {
                Log.i(String.format("%s initialized", root ? "SU" : "SH"));
            }
        }

        private SU(Shell shell, boolean shared, boolean log) {
            mShell = shell;
            mShared = shared;
            mLog = log;
            mDenied = !shell.isRoot();
        }

        private boolean isClosed() {
            return mClosed || !mShell.isAlive();
        }

        public String runCommand(final String command) {
            return runCommand(command, getCommandTimeoutForCurrentThread());
        }

        public String runCommand(final String command, long timeoutMillis) {
            if (isClosed()) return "";
            try {
                List<String> out = new ArrayList<>();
                Shell.Job job = mShell.newJob().add(command).to(out, null);
                if (timeoutMillis > 0) {
                    job.enqueue().get(timeoutMillis, TimeUnit.MILLISECONDS);
                } else {
                    job.exec();
                }
                String output = out.isEmpty() ? "" : String.join("\n", out).trim();
                if (mLog) {
                    Log.i("run: " + command + " output: " + output);
                }
                return output;
            } catch (TimeoutException e) {
                Log.e("Timed out waiting for root command: " + command);
                close(true);
            } catch (Exception e) {
                Log.e("Root command failed: " + command + " (" + e.getMessage() + ")");
            }
            return "";
        }

        public void close() {
            close(false);
        }

        private void close(boolean force) {
            if (mClosed) return;
            mClosed = true;
            if (force || !mShared || !mShell.isAlive()) {
                try {
                    mShell.close();
                } catch (IOException ignored) {
                }
            }
        }
    }
}
