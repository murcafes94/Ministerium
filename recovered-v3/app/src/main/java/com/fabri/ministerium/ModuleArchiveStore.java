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
