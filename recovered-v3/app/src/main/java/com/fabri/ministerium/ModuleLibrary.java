package com.fabri.ministerium;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Opens verified text entries directly from the archive, without extracting them. */
final class ModuleLibrary {
    private static final int MAX_TEXT_BYTES = 512 * 1024;
    private static final int MAX_ENTRIES = 500;

    private ModuleLibrary() {}

    static ZipFile open(Context context, ModuleCatalogDb.Module module) throws Exception {
        File file = archive(context, module);
        if (!file.isFile() || file.length() != module.bytes
                || !ContentIntegrity.matches(file, module.sha256)) {
            throw new IOException("El paquete guardado no supera la verificación");
        }
        return new ZipFile(file);
    }

    static File archive(Context context, ModuleCatalogDb.Module module) throws IOException {
        if (!module.id.matches("[a-z0-9][a-z0-9._-]{0,79}")
                || !module.sha256.matches("[a-fA-F0-9]{64}")) {
            throw new IOException("Identificador de módulo inválido");
        }
        return new File(new File(context.getFilesDir(), "module_archives"),
                module.id + "-" + module.sha256.toLowerCase(Locale.ROOT) + ".zip");
    }

    static List<String> documents(Context context, ModuleCatalogDb.Module module) throws Exception {
        try (ZipFile zip = open(context, module)) {
            if (zip.size() > MAX_ENTRIES) throw new IOException("Demasiadas entradas en el paquete");
            List<String> documents = new ArrayList<>();
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (supported(entry)) documents.add(entry.getName());
            }
            java.util.Collections.sort(documents);
            return documents;
        }
    }

    static String read(Context context, ModuleCatalogDb.Module module, String path) throws Exception {
        try (ZipFile zip = open(context, module)) {
            ZipEntry entry = zip.getEntry(path);
            if (!supported(entry)) throw new IOException("Documento incompatible");
            return readEntry(zip, entry);
        }
    }

    static boolean readable(ZipEntry entry) {
        return entry != null && !entry.isDirectory() && entry.getSize() >= 0
                && entry.getSize() <= MAX_TEXT_BYTES;
    }

    static String readEntry(ZipFile zip, ZipEntry entry) throws IOException {
        if (!readable(entry)) throw new IOException("Entrada de módulo no disponible");
        try (InputStream input = zip.getInputStream(entry);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (count > MAX_TEXT_BYTES - output.size()) throw new IOException("Documento demasiado grande");
                output.write(buffer, 0, count);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static boolean supported(ZipEntry entry) {
        return readable(entry) && entry.getName().matches("documents/(?:[a-zA-Z0-9_-]+/)*[a-zA-Z0-9_-][a-zA-Z0-9_.-]*[.]txt");
    }
}
