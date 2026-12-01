package com.fabri.ministerium;
import android.content.Context;
import java.io.File;
import java.net.URL;

/** Registers verified archives, not reader activation. Run on a worker thread. */
public final class ModuleManager {
    private ModuleManager() {}
    public static synchronized File download(Context context, VerifiedModuleCatalog catalog,
            String id, URL url) throws Exception {
        ContentModuleDescriptor descriptor = catalog.require(id);
        File archive = ModuleDownload.fetch(context, descriptor, url);
        try (ModuleCatalogDb db = new ModuleCatalogDb(context)) {
            db.recordInstalled(descriptor);
        }
        return archive;
    }
}
