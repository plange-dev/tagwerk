package de.plangedev.tagwerk;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.core.content.FileProvider;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * App-Update ohne Play Store: lädt die neue APK aus den GitHub-Releases
 * und übergibt sie an den Paket-Installer von Android.
 */
@CapacitorPlugin(name = "TagwerkUpdate")
public class UpdatePlugin extends Plugin {

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build();
    private volatile boolean busy = false;

    private boolean allowed() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true;
        return getContext().getPackageManager().canRequestPackageInstalls();
    }

    @PluginMethod
    public void info(PluginCall call) {
        JSObject ret = new JSObject();
        ret.put("canInstall", allowed());
        try {
            Context ctx = getContext();
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            ret.put("versionName", pi.versionName);
            ret.put("versionCode", Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ? pi.getLongVersionCode() : pi.versionCode);
        } catch (Exception ignored) { }
        call.resolve(ret);
    }

    /** Öffnet „Unbekannte Apps installieren“ für Tagwerk. */
    @PluginMethod
    public void openInstallSettings(PluginCall call) {
        try {
            Intent i;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getContext().getPackageName()));
            } else {
                i = new Intent(Settings.ACTION_SECURITY_SETTINGS);
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("Einstellungen konnten nicht geöffnet werden", e);
        }
    }

    @PluginMethod
    public void downloadAndInstall(PluginCall call) {
        final String url = call.getString("url");
        final String version = call.getString("version", "neu");
        if (url == null || !url.startsWith("https://")) { call.reject("Ungültige Download-Adresse"); return; }
        if (!allowed()) { call.reject("Installation aus Tagwerk ist noch nicht erlaubt", "NOT_ALLOWED"); return; }
        if (busy) { call.reject("Der Download läuft bereits"); return; }
        busy = true;
        new Thread(() -> {
            File dir = new File(getContext().getCacheDir(), "updates");
            try {
                if (dir.exists()) { File[] old = dir.listFiles(); if (old != null) for (File f : old) f.delete(); }
                dir.mkdirs();
                File out = new File(dir, "Tagwerk-" + version.replaceAll("[^0-9A-Za-z.-]", "") + ".apk");
                Request req = new Request.Builder().url(url).header("Accept", "application/octet-stream").build();
                try (Response res = client.newCall(req).execute()) {
                    if (!res.isSuccessful()) throw new Exception("Download fehlgeschlagen (HTTP " + res.code() + ")");
                    ResponseBody body = res.body();
                    if (body == null) throw new Exception("Leere Antwort vom Server");
                    long total = body.contentLength(), done = 0;
                    int lastPct = -1;
                    try (InputStream in = body.byteStream(); OutputStream os = new FileOutputStream(out)) {
                        byte[] buf = new byte[64 * 1024];
                        int n;
                        while ((n = in.read(buf)) != -1) {
                            os.write(buf, 0, n);
                            done += n;
                            int pct = total > 0 ? (int) (done * 100 / total) : -1;
                            if (pct != lastPct) {
                                lastPct = pct;
                                JSObject p = new JSObject();
                                p.put("pct", pct);
                                p.put("bytes", done);
                                notifyListeners("progress", p);
                            }
                        }
                    }
                }
                if (out.length() < 100_000) throw new Exception("Die heruntergeladene Datei ist unvollständig.");
                Context ctx = getContext();
                Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", out);
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(uri, "application/vnd.android.package-archive");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
                JSObject ret = new JSObject();
                ret.put("started", true);
                call.resolve(ret);
            } catch (Exception e) {
                call.reject(e.getMessage() != null ? e.getMessage() : "Update fehlgeschlagen", e);
            } finally {
                busy = false;
            }
        }).start();
    }
}
