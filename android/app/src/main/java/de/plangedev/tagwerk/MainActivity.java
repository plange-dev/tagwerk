package de.plangedev.tagwerk;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import com.getcapacitor.BridgeActivity;

import org.json.JSONObject;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        // Eigenes Plugin für CalDAV (Nextcloud & Co.)
        registerPlugin(DavHttpPlugin.class);
        registerPlugin(TagwerkWidgetPlugin.class);
        registerPlugin(UpdatePlugin.class);
        registerPlugin(ScanPlugin.class);
        registerPlugin(ContactsPlugin.class);
        rememberLink(getIntent());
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
            } catch (Exception ignored) { }
        }
    }

    /** tagwerk://caldav?url=…&user=…&fp=… – z. B. aus dem QR-Code des Tagwerk Servers */
    private String rememberLink(Intent intent) {
        if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction())) return null;
        Uri u = intent.getData();
        if (u == null || !"tagwerk".equals(u.getScheme())) return null;
        ScanPlugin.pendingLink = u.toString();
        return ScanPlugin.pendingLink;
    }
}
