package com.fabri.ministerium;

import android.content.Context;
import java.io.*;

/** Stores verified archives only. Activation by content readers is separate. */
public final class ModuleArchiveStore {
    private ModuleArchiveStore() {}
    public static synchronized File stage(Context context, ContentModuleDescriptor module, InputStream input) throws Exception {
        File root = new File(context.getFilesDir(), "module_archives");
        if (!root.isDirectory() && !root.mkdirs()) throw new IOException("No se pudo crear el almacén");
        File target = new File(root, module.id + "-" + module.sha256.toLowerCase(java.util.Locale.ROOT) + ".zip");
        if (target.isFile() && target.length() == module.bytes && ContentIntegrity.matches(target, module.sha256)) return target;
        File temp = File.createTempFile("module-", ".tmp", root);
        try {
            long total = 0;
            try (FileOutputStream output = new FileOutputStream(temp)) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    if (count > module.bytes - total) throw new IOException("Tamaño excedido");
                    output.write(buffer, 0, count);
                    total += count;
                }
                output.getFD().sync();
            }
            if (total != module.bytes || !ContentIntegrity.matches(temp, module.sha256))
                throw new IOException("Integridad del módulo incorrecta");
            if (!temp.renameTo(target)) throw new IOException("No se pudo guardar el módulo");
            return target;
        } finally { if (temp.exists()) temp.delete(); }
    }
}
