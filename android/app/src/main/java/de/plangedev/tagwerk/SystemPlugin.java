package de.plangedev.tagwerk;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.InstallSourceInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.util.List;

/**
 * Tagwerk als Kalender-App im System: prüft, welche App Android für Kalender-Aufrufe
 * nutzt, und hilft, Tagwerk als Standard festzulegen. Nimmt außerdem .ics-Dateien
 * entgegen, die andere Apps an Tagwerk übergeben haben.
 */
@CapacitorPlugin(name = "TagwerkSystem")
public class SystemPlugin extends Plugin {

    static volatile String pendingIcs = null;
    static volatile String pendingIcsName = null;
    /** Kennzeichnet unsere eigenen Probe-Aufrufe, damit Tagwerk sie beim Öffnen ignoriert */
    static final String EXTRA_PROBE = "de.plangedev.tagwerk.PROBE";

    static Intent probeIntent(String kind) {
        Intent i;
        switch (kind) {
            case "main":
                i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR);
                break;
            case "insert":
                i = new Intent(Intent.ACTION_INSERT);
                i.setDataAndType(Uri.parse("content://com.android.calendar/events"), "vnd.android.cursor.dir/event");
                break;
            default:
                i = new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(Uri.parse("content://com.android.calendar/time/" + System.currentTimeMillis()), "time/epoch");
        }
        i.putExtra(EXTRA_PROBE, true);
        return i;
    }

    private JSObject resolve(String kind) {
        Context ctx = getContext();
        PackageManager pm = ctx.getPackageManager();
        Intent i = probeIntent(kind);
        Intent q = i;
        if ("main".equals(kind)) q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR);
        JSObject o = new JSObject();
        List<ResolveInfo> all = pm.queryIntentActivities(q, PackageManager.MATCH_DEFAULT_ONLY);
        o.put("count", all != null ? all.size() : 0);
        boolean selfListed = false;
        if (all != null) for (ResolveInfo r : all) if (ctx.getPackageName().equals(r.activityInfo.packageName)) selfListed = true;
        o.put("listed", selfListed);
        ResolveInfo ri = pm.resolveActivity(q, PackageManager.MATCH_DEFAULT_ONLY);
        if (ri == null || ri.activityInfo == null) { o.put("state", "none"); return o; }
        String pkg = ri.activityInfo.packageName;
        if (ctx.getPackageName().equals(pkg)) { o.put("state", "self"); return o; }
        if ("android".equals(pkg) || ri.activityInfo.name.contains("Resolver") || ri.activityInfo.name.contains("Chooser")) {
            o.put("state", "ask");
            return o;
        }
        o.put("state", "other");
        o.put("pkg", pkg);
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            o.put("label", String.valueOf(pm.getApplicationLabel(ai)));
        } catch (Exception e) {
            o.put("label", pkg);
        }
        return o;
    }

    @PluginMethod
    public void status(PluginCall call) {
        Context ctx = getContext();
        JSObject r = new JSObject();
        r.put("main", resolve("main"));
        r.put("view", resolve("view"));
        r.put("insert", resolve("insert"));
        r.put("sdk", Build.VERSION.SDK_INT);
        String installer = null;
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                InstallSourceInfo s = ctx.getPackageManager().getInstallSourceInfo(ctx.getPackageName());
                installer = s.getInstallingPackageName();
            } else {
                installer = ctx.getPackageManager().getInstallerPackageName(ctx.getPackageName());
            }
        } catch (Exception ignored) { }
        r.put("installer", installer != null ? installer : "");
        r.put("selfInstaller", ctx.getPackageName().equals(installer));
        if (installer != null && !installer.isEmpty()) {
            try {
                PackageManager pm = ctx.getPackageManager();
                r.put("installerLabel", String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(installer, 0))));
            } catch (Exception e) {
                r.put("installerLabel", installer);
            }
        }
        call.resolve(r);
    }

    /** Löst den Kalender-Aufruf aus: Ohne Standard fragt Android „Mit welcher App öffnen?“ – Tagwerk + „Immer“. */
    @PluginMethod
    public void chooseDefault(PluginCall call) {
        String kind = call.getString("kind", "view");
        Intent i = probeIntent(kind);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            getContext().startActivity(i);
            call.resolve();
        } catch (ActivityNotFoundException e) {
            call.reject("Keine Kalender-App gefunden");
        }
    }

    /** App-Info einer anderen App öffnen, um dort die Standard-Einstellung zu löschen */
    @PluginMethod
    public void openAppSettings(PluginCall call) {
        String pkg = call.getString("pkg", getContext().getPackageName());
        Intent i = null;
        if (Build.VERSION.SDK_INT >= 31) {
            i = new Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, Uri.parse("package:" + pkg));
        }
        if (i == null || i.resolveActivity(getContext().getPackageManager()) == null) {
            i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg));
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("Einstellungen lassen sich nicht öffnen");
        }
    }

    @PluginMethod
    public void openDefaultApps(PluginCall call) {
        Intent i = new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("Einstellungen lassen sich nicht öffnen");
        }
    }

    /** .ics-Datei, die eine andere App an Tagwerk übergeben hat (einmalig abholen) */
    @PluginMethod
    public void takeIcs(PluginCall call) {
        JSObject r = new JSObject();
        r.put("text", pendingIcs != null ? pendingIcs : "");
        r.put("name", pendingIcsName != null ? pendingIcsName : "");
        pendingIcs = null;
        pendingIcsName = null;
        call.resolve(r);
    }
}
