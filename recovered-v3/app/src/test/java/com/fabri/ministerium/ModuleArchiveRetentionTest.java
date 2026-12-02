package com.fabri.ministerium;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class ModuleArchiveRetentionTest {
    @Rule public final TemporaryFolder directory = new TemporaryFolder();
    private static final long NOW = 1_800_000_000_000L;
    private static final long OLD = NOW - 31L * 24 * 60 * 60 * 1000;

    @Test public void retainsCurrentAndPreviousArchivesAndRemovesOnlyExpiredVersions() throws Exception {
        File current = archive("hours", 'a', false, NOW);
        File previous = archive("hours", 'b', false, OLD);
        File expired = archive("hours", 'c', false, OLD);
        File recent = archive("hours", 'd', false, NOW);
        File different = archive("hours-daily", 'c', false, OLD);

        ModuleArchiveStore.pruneVersions(current, "hours", digest('b'), NOW);

        assertTrue(current.exists());
        assertTrue(previous.exists());
        assertFalse(expired.exists());
        assertTrue(recent.exists());
        assertTrue(different.exists());
    }

    @Test public void expiredPartialsAreRemovedExceptTheOneBeingResumed() throws Exception {
        File active = archive("hours", 'a', true, OLD);
        File expired = archive("hours", 'b', true, OLD);
        File recent = archive("hours", 'c', true, NOW);
        File installed = archive("hours", 'b', false, OLD);

        ModuleArchiveStore.prunePartials(active, NOW);

        assertTrue(active.exists());
        assertFalse(expired.exists());
        assertTrue(recent.exists());
        assertTrue(installed.exists());
    }

    private File archive(String id, char symbol, boolean partial, long modified) throws IOException {
        File file = directory.newFile(id + "-" + digest(symbol) + ".zip" + (partial ? ".part" : ""));
        assertTrue(file.setLastModified(modified));
        return file;
    }

    private static String digest(char symbol) {
        return String.valueOf(symbol).repeat(64);
    }
}
