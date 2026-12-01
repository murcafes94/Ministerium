package com.fabri.ministerium;
import android.content.Context;
import java.io.*;
import java.net.*;
public final class ModuleDownload {
    private ModuleDownload() {}
    /** Caller must supply a descriptor from a trusted catalog. Run off the UI thread. */
    public static File fetch(Context context, ContentModuleDescriptor descriptor, URL url) throws Exception {
        HybridAccessPolicy.requireNetwork(context);
        if (!"https".equalsIgnoreCase(url.getProtocol())) throw new IOException("HTTPS requerido");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(30000);
        try {
            if (connection.getResponseCode() != 200) throw new IOException("HTTP " + connection.getResponseCode());
            try (InputStream input = connection.getInputStream()) {
                return ModuleArchiveStore.stage(context, descriptor, input);
            }
        } finally { connection.disconnect(); }
    }
}
