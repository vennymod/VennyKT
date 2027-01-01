package com.github.javiersantos.appupdater;

import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Environment;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import android.text.TextUtils;

import com.github.javiersantos.appupdater.enums.UpdateFrom;
import com.github.javiersantos.appupdater.objects.Update;
import com.github.javiersantos.appupdater.objects.Version;
import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.Utils;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;

import static android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED;
import static android.content.Context.DOWNLOAD_SERVICE;
import static android.widget.Toast.LENGTH_LONG;

class UtilsLibrary {

    private static DownloadManager downloadManager;
    private static long id;
    private static boolean receiverRegistered;

    static String getAppName(Context context) {
        return context.getString(context.getApplicationInfo().labelRes);
    }

    static String getAppPackageName(Context context) {
        return context.getPackageName();
    }

    static String getAppInstalledVersion(Context context) {
        String version = "0.0.0.0";

        try {
            version = context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }

        return version;
    }

    static Integer getAppInstalledVersionCode(Context context) {
        Integer versionCode = 0;

        try {
            versionCode = (int) context.getPackageManager().getPackageInfo(context.getPackageName(), 0).getLongVersionCode();
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }

        return versionCode;
    }

    static Boolean isUpdateAvailable(Update installedVersion, Update latestVersion) {
        if (latestVersion.getLatestVersionCode() != null && latestVersion.getLatestVersionCode() > 0) {
            return latestVersion.getLatestVersionCode() > installedVersion.getLatestVersionCode();
        }
        if (!TextUtils.equals(installedVersion.getLatestVersion(), "0.0.0.0") && !TextUtils.equals(latestVersion.getLatestVersion(), "0.0.0.0")) {
            Version installed = new Version(installedVersion.getLatestVersion());
            Version latest = new Version(latestVersion.getLatestVersion());
            return installed.compareTo(latest) < 0;
        }
        return false;
    }

    static Boolean isStringAVersion(String version) {
        return version.matches(".*\\d+.*");
    }

    static Boolean isStringAnUrl(String s) {
        try {
            new URL(s);
            return true;
        } catch (MalformedURLException ignored) {
            return false;
        }
    }

    static Update getLatestAppVersion(String url) {
        return new JSONParser(url).parse();
    }

    static Intent intentToUpdate(URL url) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(url.toString()));
    }

    static void goToUpdate(Context context, UpdateFrom updateFrom, URL url) {
        Context appContext = context.getApplicationContext();
        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            ContextCompat.registerReceiver(appContext, downloadReceiver, filter,
                    ContextCompat.RECEIVER_EXPORTED);
            receiverRegistered = true;
        }

        descargar(appContext, url);
    }

    static Boolean isNetworkAvailable(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo networkInfo = cm.getActiveNetworkInfo();
            return networkInfo != null && networkInfo.isConnected();
        }
        return false;
    }

    private static void descargar(Context context, URL url) {
        downloadManager = (DownloadManager) context.getSystemService(DOWNLOAD_SERVICE);
        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url.toString()));

        String apk = new File(url.getPath()).getName();

        request.setTitle(apk);
        request.setNotificationVisibility(VISIBILITY_VISIBLE_NOTIFY_COMPLETED);

        if (Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED)) {
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, apk);
        }

        Utils.toast(context.getString(R.string.appupdater_downloading_file) + " " + apk + " ...", context, LENGTH_LONG);
        id = downloadManager.enqueue(request);
    }

    private static void openNewVersion(Context context, File file) {
        Intent intent = new Intent(Intent.ACTION_INSTALL_PACKAGE);
        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        Uri uriFile = FileProvider.getUriForFile(context, context.getPackageName() + ".provider", file);
        intent.setDataAndType(uriFile, "application/vnd.android.package-archive");
        Intent chooser = Intent.createChooser(intent, "Open_Apk");
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(chooser);
    }

    private static final BroadcastReceiver downloadReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            long downloadId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
            if (downloadId != id) {
                return;
            }

            if (receiverRegistered) {
                try {
                    context.getApplicationContext().unregisterReceiver(this);
                } catch (IllegalArgumentException ignored) {
                }
                receiverRegistered = false;
            }

            if (downloadManager == null) {
                return;
            }

            DownloadManager.Query query = new DownloadManager.Query();
            query.setFilterById(id);
            try (Cursor cursor = downloadManager.query(query)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS);
                    int reasonIndex = cursor.getColumnIndex(DownloadManager.COLUMN_REASON);
                    int localUriIndex = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI);
                    int status = cursor.getInt(statusIndex);
                    int reason = cursor.getInt(reasonIndex);

                    if (status == DownloadManager.STATUS_SUCCESSFUL && localUriIndex >= 0) {
                        String localUri = cursor.getString(localUriIndex);
                        if (localUri != null) {
                            File file = new File(Uri.parse(localUri).getPath());
                            openNewVersion(context, file);
                        }
                    } else if (status == DownloadManager.STATUS_FAILED) {
                        Utils.toast(context.getString(R.string.appupdater_download_filed) + reason, context, LENGTH_LONG);
                    }
                }
            }
        }
    };
}
