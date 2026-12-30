package com.otpshare.app;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Finds and installs new versions. This is the only class that uses the internet. It downloads two
 * files from one fixed address and never uploads anything: no OTP, no group, nothing about the phone.
 */
final class Updater {
    private static final String TAG = "OtpShare";
    private static final int MAX_INFO_BYTES = 16 * 1024;
    private static final int MAX_APK_BYTES = 10 * 1024 * 1024;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    interface Done { void run(int message); }

    private Updater() {}

    /** The newer version found by the last check, or null. */
    static Release available(Context c) {
        Release r = Release.parse(new Store(c).latest());
        return r != null && r.code > BuildConfig.VERSION_CODE ? r : null;
    }

    /** Looks for a newer version. Reports a message id for the screen, or 0 when one was found. */
    static void check(Context context, Done done) {
        Context c = context.getApplicationContext();
        WORKER.execute(() -> {
            int message;
            try {
                String text = new String(download("latest.txt", MAX_INFO_BYTES), StandardCharsets.UTF_8);
                if (Release.parse(text) == null) throw new IOException("latest.txt is not valid");
                new Store(c).setLatest(text);
                message = available(c) == null ? R.string.update_none : 0;
            } catch (IOException e) {
                Log.w(TAG, "Update check failed: " + e.getMessage());
                message = R.string.update_offline;
            }
            int result = message;
            MAIN.post(() -> done.run(result));
        });
    }

    /** Downloads and verifies the new version, then hands it to Android, which asks the user. */
    static void install(Context context, Release r, Done done) {
        Context c = context.getApplicationContext();
        WORKER.execute(() -> {
            int message = 0;
            File apk = new File(c.getCacheDir(), "update.apk");
            try {
                byte[] bytes = download(r.fileName(), MAX_APK_BYTES);
                if (!hex(MessageDigest.getInstance("SHA-256").digest(bytes)).equals(r.sha256)) {
                    message = R.string.update_not_genuine;
                } else {
                    try (OutputStream out = new FileOutputStream(apk)) { out.write(bytes); }
                    if (isGenuine(c, apk, r.code)) startInstall(c, apk);
                    else message = R.string.update_not_genuine;
                }
            } catch (IOException e) {
                Log.w(TAG, "Update failed: " + e.getMessage());
                message = R.string.update_offline;
            } catch (Exception e) {
                Log.w(TAG, "Update failed", e);
                message = R.string.update_failed;
            } finally {
                apk.delete();
            }
            int result = message;
            MAIN.post(() -> done.run(result));
        });
    }

    private static byte[] download(String file, int max) throws IOException {
        if (BuildConfig.UPDATE_URL.isEmpty()) throw new IOException("no update address in this build");
        HttpURLConnection h = (HttpURLConnection) new URL(BuildConfig.UPDATE_URL + file).openConnection();
        try {
            h.setInstanceFollowRedirects(false);
            h.setConnectTimeout(15000);
            h.setReadTimeout(20000);
            h.setUseCaches(false);
            // The default would name the phone model and Android version.
            h.setRequestProperty("User-Agent", "OTPShare");
            if (h.getResponseCode() != 200) throw new IOException(file + ": HTTP " + h.getResponseCode());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            try (InputStream in = h.getInputStream()) {
                for (int n; (n = in.read(buf)) > 0; ) {
                    if (out.size() + n > max) throw new IOException(file + " is too large");
                    out.write(buf, 0, n);
                }
            }
            return out.toByteArray();
        } finally {
            h.disconnect();
        }
    }

    /** Same app, really newer, and signed with the same key as the copy already installed. */
    private static boolean isGenuine(Context c, File apk, int expectedCode) throws Exception {
        PackageManager pm = c.getPackageManager();
        int flag = Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo fresh = pm.getPackageArchiveInfo(apk.getPath(), flag);
        if (fresh == null || !c.getPackageName().equals(fresh.packageName)) return false;
        if (fresh.versionCode != expectedCode || fresh.versionCode <= BuildConfig.VERSION_CODE) return false;
        Set<Signature> theirs = signers(fresh);
        return !theirs.isEmpty() && theirs.equals(signers(pm.getPackageInfo(c.getPackageName(), flag)));
    }

    private static Set<Signature> signers(PackageInfo p) {
        Signature[] s = Build.VERSION.SDK_INT < 28 ? p.signatures
                : p.signingInfo == null ? null : p.signingInfo.getApkContentsSigners();
        return s == null ? new HashSet<>() : new HashSet<>(Arrays.asList(s));
    }

    private static void startInstall(Context c, File apk) throws IOException {
        PackageInstaller installer = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(c.getPackageName());
        int id = installer.createSession(params);
        try (PackageInstaller.Session session = installer.openSession(id)) {
            try (OutputStream out = session.openWrite("app", 0, apk.length())) {
                Files.copy(apk.toPath(), out);
                session.fsync(out);
            }
            // Android fills in the result, so this one has to be mutable; it can only reach our receiver.
            int flags = PendingIntent.FLAG_UPDATE_CURRENT
                    | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            session.commit(PendingIntent.getBroadcast(c, 0, new Intent(c, InstallReceiver.class), flags)
                    .getIntentSender());
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder s = new StringBuilder();
        for (byte b : bytes) s.append(String.format("%02x", b));
        return s.toString();
    }
}
