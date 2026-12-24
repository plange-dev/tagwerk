package de.plangedev.tagwerk;

import android.Manifest;
import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import android.provider.ContactsContract;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

/** Kontakte des Handys: Geburtstage (nur Name und Datum) und Export als vCard für den Import. */
@CapacitorPlugin(name = "TagwerkContacts",
        permissions = { @Permission(alias = "contacts", strings = { Manifest.permission.READ_CONTACTS }) })
public class ContactsPlugin extends Plugin {

    @PluginMethod
    public void birthdays(PluginCall call) {
        if (getPermissionState("contacts") != PermissionState.GRANTED) {
            requestPermissionForAlias("contacts", call, "permCallback");
            return;
        }
        read(call);
    }

    @PermissionCallback
    private void permCallback(PluginCall call) {
        if (getPermissionState("contacts") == PermissionState.GRANTED) read(call);
        else call.reject("Keine Berechtigung für Kontakte", "DENIED");
    }

    /** Alle Kontakte des Handys als vCard, mit dem Konto, aus dem sie stammen (z. B. Google). */
    @PluginMethod
    public void exportAll(PluginCall call) {
        if (getPermissionState("contacts") != PermissionState.GRANTED) {
            requestPermissionForAlias("contacts", call, "exportCallback");
            return;
        }
        export(call);
    }

    @PermissionCallback
    private void exportCallback(PluginCall call) {
        if (getPermissionState("contacts") == PermissionState.GRANTED) export(call);
        else call.reject("Keine Berechtigung für Kontakte", "DENIED");
    }

    private void export(PluginCall call) {
        new Thread(() -> {
            ContentResolver cr = getContext().getContentResolver();
            Map<Long, String[]> acct = new HashMap<>();
            String[] rc = {ContactsContract.RawContacts.CONTACT_ID, ContactsContract.RawContacts.ACCOUNT_TYPE, ContactsContract.RawContacts.ACCOUNT_NAME};
            try (Cursor c = cr.query(ContactsContract.RawContacts.CONTENT_URI, rc, ContactsContract.RawContacts.DELETED + "=0", null, null)) {
                if (c != null) while (c.moveToNext()) {
                    long id = c.getLong(0);
                    if (!acct.containsKey(id) || acct.get(id)[1] == null)
                        acct.put(id, new String[]{c.getString(1), c.getString(2)});
                }
            } catch (Exception ignored) { }
            JSArray list = new JSArray();
            String[] cols = {ContactsContract.Contacts._ID, ContactsContract.Contacts.LOOKUP_KEY};
            try (Cursor c = cr.query(ContactsContract.Contacts.CONTENT_URI, cols, null, null, null)) {
                if (c != null) while (c.moveToNext()) {
                    long id = c.getLong(0);
                    String key = c.getString(1);
                    if (key == null) continue;
                    String vcf = null;
                    try (InputStream in = cr.openInputStream(Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_VCARD_URI, key))) {
                        if (in != null) {
                            ByteArrayOutputStream bo = new ByteArrayOutputStream();
                            byte[] buf = new byte[8192];
                            int n;
                            while ((n = in.read(buf)) != -1) bo.write(buf, 0, n);
                            vcf = new String(bo.toByteArray(), StandardCharsets.UTF_8);
                        }
                    } catch (Exception ignored) { }
                    if (vcf == null || !vcf.contains("BEGIN:VCARD")) continue;
                    String[] a = acct.get(id);
                    JSObject o = new JSObject();
                    o.put("vcf", vcf);
                    o.put("type", a != null && a[0] != null ? a[0] : "");
                    o.put("account", a != null && a[1] != null ? a[1] : "");
                    list.put(o);
                }
                JSObject r = new JSObject();
                r.put("list", list);
                call.resolve(r);
            } catch (Exception e) {
                call.reject("Kontakte konnten nicht gelesen werden", e);
            }
        }).start();
    }

    private void read(PluginCall call) {
        new Thread(() -> {
            JSArray list = new JSArray();
            String[] cols = {
                    ContactsContract.Contacts.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Event.START_DATE
            };
            String sel = ContactsContract.Data.MIMETYPE + "=? AND " + ContactsContract.CommonDataKinds.Event.TYPE + "=?";
            String[] args = {
                    ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
                    String.valueOf(ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY)
            };
            try (Cursor c = getContext().getContentResolver().query(ContactsContract.Data.CONTENT_URI, cols, sel, args, null)) {
                if (c != null) {
                    while (c.moveToNext()) {
                        String name = c.getString(0), date = c.getString(1);
                        if (name == null || date == null) continue;
                        JSObject o = new JSObject();
                        o.put("name", name.trim());
                        o.put("date", date.trim());
                        list.put(o);
                    }
                }
                JSObject r = new JSObject();
                r.put("list", list);
                call.resolve(r);
            } catch (Exception e) {
                call.reject("Kontakte konnten nicht gelesen werden", e);
            }
        }).start();
    }
}
