package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class ModuleLibraryTest {
    @Test public void readsOnlySupportedEntriesAndRejectsModifiedArchives() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        File staging = File.createTempFile("module-fixture", ".zip", context.getCacheDir());
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(staging))) {
            for (String name : new String[]{"documents/guia.txt", "ignored.html", "documents/../outside.txt"}) {
                zip.putNextEntry(new ZipEntry(name));
                zip.write("Contenido local".getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        ModuleCatalogDb.Module module = new ModuleCatalogDb.Module();
        module.id = "fixture";
        module.sha256 = ContentIntegrity.sha256(staging);
        module.bytes = staging.length();
        File root = new File(context.getFilesDir(), "module_archives");
        root.mkdirs();
        File archive = new File(root, module.id + "-" + module.sha256 + ".zip");
        org.junit.Assert.assertTrue(staging.renameTo(archive));
        assertEquals(Collections.singletonList("documents/guia.txt"), ModuleLibrary.documents(context, module));
        assertEquals("Contenido local", ModuleLibrary.read(context, module, "documents/guia.txt"));
        assertThrows(IOException.class, () -> ModuleLibrary.read(context, module, "documents/../outside.txt"));
        try (java.io.RandomAccessFile file = new java.io.RandomAccessFile(archive, "rw")) {
            file.write(0);
        }
        assertThrows(IOException.class, () -> ModuleLibrary.documents(context, module));
    }
}
