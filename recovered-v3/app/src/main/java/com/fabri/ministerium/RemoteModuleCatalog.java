package com.fabri.ministerium;

import android.content.Context;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;

/** The publication URL and RSA verification key are selected when building the app. */
public final class RemoteModuleCatalog {
    private RemoteModuleCatalog() {}

    public static boolean configured() {
        return !BuildConfig.MODULE_CATALOG_URL.isEmpty() && !BuildConfig.MODULE_CATALOG_PUBLIC_KEY.isEmpty();
    }

    public static VerifiedModuleCatalog load(Context context) throws Exception {
        HybridAccessPolicy.requireNetwork(context);
        URL endpoint = new URL(BuildConfig.MODULE_CATALOG_URL);
        if (endpoint.getQuery() != null || endpoint.getRef() != null) {
            throw new IOException("La URL del catálogo debe ser permanente");
        }
        byte[] encoded = Base64.decode(BuildConfig.MODULE_CATALOG_PUBLIC_KEY, Base64.DEFAULT);
        PublicKey key = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(encoded));
        byte[] payload = get(endpoint, 4 * 1024 * 1024);
        HybridAccessPolicy.requireNetwork(context);
        byte[] signature = get(new URL(endpoint.toExternalForm() + ".sig"), 2048);
        return VerifiedModuleCatalog.parse(payload, signature, key);
    }

    public static URL archive(ContentModuleDescriptor descriptor) throws IOException {
        return new URL(new URL(BuildConfig.MODULE_CATALOG_URL),
                "archives/" + descriptor.id + "/" + descriptor.version + ".zip");
    }

    private static byte[] get(URL url, int maximum) throws IOException {
        ModuleDownload.requireHttps(url);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(15000);
        try {
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + status);
            try (InputStream input = connection.getInputStream();
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    if (count > maximum - output.size()) throw new IOException("Respuesta demasiado grande");
                    output.write(buffer, 0, count);
                }
                return output.toByteArray();
            }
        } finally {
            connection.disconnect();
        }
    }
}
