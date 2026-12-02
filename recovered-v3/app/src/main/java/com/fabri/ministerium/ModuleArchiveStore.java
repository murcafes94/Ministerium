package com.fabri.ministerium;

import android.content.Context;
import java.io.File;
import java.io.IOException;
import java.util.Locale;

/** Archive names are content-addressed so a failed update preserves the old archive. */
final class ModuleArchiveStore {
    private ModuleArchiveStore() {}

    static File target(Context context, ContentModuleDescriptor module) throws IOException {
        File root = new File(context.getFilesDir(), "module_archives");
        if (!root.isDirectory() && !root.mkdirs() && !root.isDirectory()) {
            throw new IOException("No se pudo crear el almacén");
        }
        return new File(root, module.id + "-" + module.sha256.toLowerCase(Locale.ROOT) + ".zip");
    }

    private static final long RETENTION_MS = 30L * 24 * 60 * 60 * 1000;

    static void prunePartials(File active, long now) {
        File[] files = active.getParentFile().listFiles();
        if (files == null) return;
        for (File file : files) {
            if (!active.equals(file) && file.getName().matches("[a-z0-9][a-z0-9._-]{0,79}-[a-f0-9]{64}[.]zip[.]part")
                    && file.isFile() && file.lastModified() < now - RETENTION_MS) {
                file.delete();
            }
        }
    }

    static void pruneVersions(File current, String moduleId, String previousDigest, long now) {
        File[] files = current.getParentFile().listFiles();
        if (files == null) return;
        String pattern = java.util.regex.Pattern.quote(moduleId) + "-[a-f0-9]{64}[.]zip";
        String previous = moduleId + "-" + previousDigest.toLowerCase(Locale.ROOT) + ".zip";
        for (File file : files) {
            if (!current.equals(file) && !previous.equals(file.getName()) && file.getName().matches(pattern)
                    && file.isFile() && file.lastModified() < now - RETENTION_MS) {
                file.delete();
            }
        }
    }

    static boolean verified(File file, ContentModuleDescriptor module) throws Exception {
        return file.isFile() && file.length() == module.bytes
                && ContentIntegrity.matches(file, module.sha256);
    }

    static File publish(File temporary, File target, ContentModuleDescriptor module) throws Exception {
        if (!verified(temporary, module)) {
            temporary.delete();
            throw new IOException("Integridad del módulo incorrecta");
        }
        if (!temporary.renameTo(target)) throw new IOException("No se pudo guardar el módulo");
        return target;
    }
}
