package com.fabri.ministerium;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import android.content.Context;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.nio.file.Files;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.SignatureException;
import java.util.Arrays;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class ModuleTransferTest {
    private static final byte[] DATA = new byte[60_000];

    private static JSONObject metadata(String digest) throws Exception {
        return new JSONObject().put("id", "test").put("version", "1")
                .put("sha256", digest).put("bytes", DATA.length)
                .put("language", "es").put("jurisdiction", "EC").put("license", "Test fixture");
    }

    @Test public void verifiesCatalogBeforeReadingDescriptors() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();
        byte[] catalog = ("{\"schema\":1,\"modules\":[" + metadata(digest()) + "]}")
                .getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(pair.getPrivate());
        signer.update(catalog);
        byte[] signature = signer.sign();
        assertEquals("test", VerifiedModuleCatalog.parse(catalog, signature, pair.getPublic()).require("test").id);
        catalog[0] = '[';
        assertThrows(SignatureException.class, () -> VerifiedModuleCatalog.parse(catalog, signature, pair.getPublic()));
    }

    @Test public void resumesCancelledTransferAndVerifiesDigest() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        ContentModuleDescriptor module = new ContentModuleDescriptor(metadata(digest()));
        URL first = response(200, 0, null);
        try {
            assertThrows(InterruptedIOException.class, () -> ModuleDownload.fetch(context, module, first,
                    (received, total) -> { if (received > 0) Thread.currentThread().interrupt(); }));
        } finally {
            Thread.interrupted();
        }
        File archive = ModuleDownload.fetch(context, module, response(206, 32768, "bytes=32768-"));
        assertArrayEquals(DATA, Files.readAllBytes(archive.toPath()));
    }

    @Test public void rejectsWrongDigestAndDoesNotPublishArchive() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        ContentModuleDescriptor module = new ContentModuleDescriptor(metadata("f".repeat(64)));
        assertThrows(IOException.class, () -> ModuleDownload.fetch(context, module, response(200, 0, null)));
        org.junit.Assert.assertFalse(ModuleArchiveStore.target(context, module).exists());
    }

    private static String digest() throws Exception {
        File expected = File.createTempFile("catalog-test", ".zip");
        try {
            Files.write(expected.toPath(), DATA);
            return ContentIntegrity.sha256(expected);
        } finally {
            expected.delete();
        }
    }

    private static URL response(int status, int offset, String requestedRange) throws Exception {
        return new URL(null, "https://modules.example.test/fixture.zip", new URLStreamHandler() {
            @Override protected URLConnection openConnection(URL url) {
                return new HttpURLConnection(url) {
                    @Override public void connect() {}
                    @Override public void disconnect() {}
                    @Override public boolean usingProxy() { return false; }
                    @Override public int getResponseCode() {
                        assertEquals(requestedRange, getRequestProperty("Range"));
                        return status;
                    }
                    @Override public String getHeaderField(String name) {
                        if (!"Content-Range".equals(name) || offset == 0) return null;
                        return "bytes " + offset + "-" + (DATA.length - 1) + "/" + DATA.length;
                    }
                    @Override public ByteArrayInputStream getInputStream() {
                        return new ByteArrayInputStream(Arrays.copyOfRange(DATA, offset, DATA.length));
                    }
                };
            }
        });
    }
}
