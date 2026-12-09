package de.plangedev.tagwerk;

import android.Manifest;
import android.database.Cursor;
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

/** Geburtstage aus den Kontakten des Handys (nur Name und Datum). */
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
