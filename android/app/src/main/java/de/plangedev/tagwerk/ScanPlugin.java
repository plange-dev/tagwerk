package de.plangedev.tagwerk;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.google.mlkit.common.MlKitException;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

/**
 * QR-Code scannen (Google Code Scanner – braucht keine Kamera-Berechtigung)
 * und tagwerk://-Links, mit denen die App geöffnet wurde.
 */
@CapacitorPlugin(name = "TagwerkScan")
public class ScanPlugin extends Plugin {

    static volatile String pendingLink = null;

    @PluginMethod
    public void scan(PluginCall call) {
        GmsBarcodeScannerOptions opts = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAutoZoom()
                .build();
        GmsBarcodeScanner scanner = GmsBarcodeScanning.getClient(getActivity(), opts);
        scanner.startScan()
                .addOnSuccessListener(b -> {
                    JSObject r = new JSObject();
                    r.put("text", b.getRawValue() != null ? b.getRawValue() : "");
                    call.resolve(r);
                })
                .addOnCanceledListener(() -> {
                    JSObject r = new JSObject();
                    r.put("cancelled", true);
                    call.resolve(r);
                })
                .addOnFailureListener(e -> {
                    String msg = e.getMessage() != null ? e.getMessage() : "Scannen fehlgeschlagen";
                    if (e instanceof MlKitException && ((MlKitException) e).getErrorCode() == MlKitException.UNAVAILABLE) {
                        msg = "Der Scanner wird gerade von Google Play-Diensten geladen – bitte gleich noch einmal versuchen.";
                    }
                    call.reject(msg, e);
                });
    }

    /** Link, mit dem die App gestartet wurde (einmalig). */
    @PluginMethod
    public void pendingLink(PluginCall call) {
        JSObject r = new JSObject();
        r.put("link", pendingLink != null ? pendingLink : "");
        pendingLink = null;
        call.resolve(r);
    }
}
