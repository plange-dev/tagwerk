package de.plangedev.tagwerk;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;

import com.getcapacitor.BridgeActivity;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        // Eigenes Plugin für CalDAV (Nextcloud & Co.)
        registerPlugin(DavHttpPlugin.class);
        registerPlugin(TagwerkWidgetPlugin.class);
        registerPlugin(UpdatePlugin.class);
        registerPlugin(ScanPlugin.class);
        registerPlugin(ContactsPlugin.class);
        registerPlugin(SystemPlugin.class);
        if (savedInstanceState == null) rememberLink(getIntent());
        super.onCreate(savedInstanceState);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        String link = rememberLink(intent);
        if (link != null && getBridge() != null) {
            try {
                JSONObject o = new JSONObject();
                o.put("link", link);
                getBridge().triggerWindowJSEvent("tagwerkLink", o.toString());
                ScanPlugin.pendingLink = null;
            } catch (Exception ignored) { }
        }
    }

    private String rememberLink(Intent intent) {
        String link = null;
        try {
            link = linkFor(this, intent);
        } catch (Exception ignored) { }
        if (link != null) ScanPlugin.pendingLink = link;
        return link;
    }

    private static String enc(String s) {
        try {
            return URLEncoder.encode(s == null ? "" : s, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    private static long longExtra(Intent it, String key) {
        Object v = it.getExtras() != null ? it.getExtras().get(key) : null;
        if (v instanceof Long) return (Long) v;
        if (v instanceof Integer) return (Integer) v;
        if (v instanceof String) try { return Long.parseLong((String) v); } catch (Exception ignored) { }
        return 0;
    }

    /**
     * Übersetzt Aufrufe von Android und anderen Apps in einen tagwerk://-Link für die App:
     *  - tagwerk://caldav?…        Verbindungs-Link vom Tagwerk Server (QR-Code)
     *  - tagwerk://new/event|task|note, tagwerk://today   Kurzbefehle am App-Symbol
     *  - content://com.android.calendar/time/<ms>   Uhr/Widget „Kalender öffnen“ → tagwerk://day
     *  - content://com.android.calendar/events/<id> Termin anzeigen/bearbeiten → tagwerk://event
     *  - ACTION_INSERT (z. B. „Zum Kalender hinzufügen“ in Mail/Browser) → tagwerk://new/event
     *  - .ics-Datei öffnen oder teilen → tagwerk://import, webcal:// → tagwerk://subscribe
     */
    static String linkFor(Context ctx, Intent it) throws Exception {
        if (it == null) return null;
        if (it.getBooleanExtra(SystemPlugin.EXTRA_PROBE, false)) return null;
        String a = it.getAction();
        Uri u = it.getData();
        String type = it.getType();
        if (Intent.ACTION_VIEW.equals(a) && u != null) {
            String sc = u.getScheme() == null ? "" : u.getScheme().toLowerCase();
            if ("tagwerk".equals(sc)) return u.toString();
            if ("webcal".equals(sc) || "webcals".equals(sc)) return "tagwerk://subscribe?url=" + enc(u.toString());
            if ("content".equals(sc) && "com.android.calendar".equals(u.getAuthority())) {
                List<String> seg = u.getPathSegments();
                if (seg.size() >= 2 && "time".equals(seg.get(0))) return "tagwerk://day?t=" + enc(seg.get(1));
                if (seg.size() >= 2 && "events".equals(seg.get(0)))
                    return "tagwerk://event?id=" + enc(seg.get(1)) + "&begin=" + longExtra(it, "beginTime");
                if (seg.isEmpty() || "time".equals(seg.get(0))) return "tagwerk://today";
            }
            if (isIcs(type, u)) return readIcs(ctx, u);
        }
        if (Intent.ACTION_SEND.equals(a)) {
            Uri s = it.getParcelableExtra(Intent.EXTRA_STREAM);
            if (s != null) return readIcs(ctx, s);
            String txt = it.getStringExtra(Intent.EXTRA_TEXT);
            if (txt != null && txt.contains("BEGIN:VCALENDAR")) {
                SystemPlugin.pendingIcs = txt;
                SystemPlugin.pendingIcsName = "geteilt.ics";
                return "tagwerk://import";
            }
        }
        if (Intent.ACTION_INSERT.equals(a)) {
            StringBuilder b = new StringBuilder("tagwerk://new/event?");
            b.append("title=").append(enc(it.getStringExtra("title")));
            b.append("&begin=").append(longExtra(it, "beginTime"));
            b.append("&end=").append(longExtra(it, "endTime"));
            b.append("&allDay=").append(it.getBooleanExtra("allDay", false) ? "1" : "0");
            b.append("&loc=").append(enc(it.getStringExtra("eventLocation")));
            b.append("&desc=").append(enc(it.getStringExtra("description")));
            b.append("&rrule=").append(enc(it.getStringExtra("rrule")));
            String[] mails = it.getStringArrayExtra(Intent.EXTRA_EMAIL);
            String mail = mails != null ? String.join(", ", mails) : it.getStringExtra(Intent.EXTRA_EMAIL);
            b.append("&mail=").append(enc(mail));
            return b.toString();
        }
        if (Intent.ACTION_EDIT.equals(a) && u != null && "com.android.calendar".equals(u.getAuthority())) {
            List<String> seg = u.getPathSegments();
            if (seg.size() >= 2 && "events".equals(seg.get(0)))
                return "tagwerk://event?id=" + enc(seg.get(1)) + "&begin=" + longExtra(it, "beginTime") + "&edit=1";
            return "tagwerk://new/event";
        }
        return null;
    }

    private static boolean isIcs(String type, Uri u) {
        if (type != null) {
            String t = type.toLowerCase();
            if (t.contains("calendar") || t.contains("ics")) return true;
        }
        String p = u.getPath();
        return p != null && p.toLowerCase().endsWith(".ics");
    }

    private static String readIcs(Context ctx, Uri u) throws Exception {
        String name = "kalender.ics";
        try (Cursor c = ctx.getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst() && c.getString(0) != null) name = c.getString(0);
        } catch (Exception ignored) { }
        try (InputStream in = ctx.getContentResolver().openInputStream(u)) {
            if (in == null) return null;
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) != -1) {
                bo.write(buf, 0, n);
                if (bo.size() > 15 * 1024 * 1024) throw new Exception("Datei zu groß");
            }
            SystemPlugin.pendingIcs = new String(bo.toByteArray(), StandardCharsets.UTF_8);
            SystemPlugin.pendingIcsName = name;
        }
        return "tagwerk://import";
    }
}
