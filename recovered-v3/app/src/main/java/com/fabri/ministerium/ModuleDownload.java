package com.fabri.ministerium;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.net.HttpURLConnection;
import java.net.URL;

public final class ModuleDownload {
    private ModuleDownload() {}

    public interface Progress {
        void update(long received, long total);
    }

    public static File fetch(Context context, ContentModuleDescriptor descriptor, URL url) throws Exception {
        return fetch(context, descriptor, url, (received, total) -> {});
    }

    /** Cancel by interrupting the worker. A later request can resume the same signed digest. */
    public static synchronized File fetch(Context context, ContentModuleDescriptor descriptor,
                                          URL url, Progress progress) throws Exception {
        requireHttps(url);
        File target = ModuleArchiveStore.target(context, descriptor);
        if (ModuleArchiveStore.verified(target, descriptor)) {
            progress.update(descriptor.bytes, descriptor.bytes);
            return target;
        }
        HybridAccessPolicy.requireNetwork(context);
        checkCancellation();
        File partial = new File(target.getParentFile(), target.getName() + ".part");
        ModuleArchiveStore.prunePartials(partial, System.currentTimeMillis());
        long offset = partial.length();
        if (offset == descriptor.bytes) return ModuleArchiveStore.publish(partial, target, descriptor);
        if (offset > descriptor.bytes) {
            if (!partial.delete()) throw new IOException("No se pudo limpiar la descarga incompleta");
            offset = 0;
        }
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("Accept-Encoding", "identity");
        if (offset > 0) connection.setRequestProperty("Range", "bytes=" + offset + "-");
        try {
            int status = connection.getResponseCode();
            if (status == HttpURLConnection.HTTP_OK) {
                offset = 0;
            } else if (status == HttpURLConnection.HTTP_PARTIAL && offset > 0) {
                String expected = "bytes " + offset + "-" + (descriptor.bytes - 1) + "/" + descriptor.bytes;
                if (!expected.equals(connection.getHeaderField("Content-Range"))) {
                    partial.delete();
                    throw new IOException("Rango de descarga inválido");
                }
            } else {
                if (status == 416) partial.delete();
                throw new IOException("HTTP " + status);
            }
            copy(context, connection, partial, descriptor.bytes, offset, progress);
            checkCancellation();
            if (partial.length() != descriptor.bytes) throw new IOException("Descarga incompleta");
            return ModuleArchiveStore.publish(partial, target, descriptor);
        } finally {
            connection.disconnect();
        }
    }

    static void requireHttps(URL url) throws IOException {
        if (!"https".equalsIgnoreCase(url.getProtocol()) || url.getHost().isEmpty()
                || url.getUserInfo() != null) throw new IOException("Se requiere una URL HTTPS válida");
    }

    private static void copy(Context context, HttpURLConnection connection, File target,
                             long size, long offset, Progress progress) throws IOException {
        try (InputStream input = connection.getInputStream();
             FileOutputStream output = new FileOutputStream(target, offset > 0)) {
            byte[] buffer = new byte[32768];
            long total = offset;
            progress.update(total, size);
            while (true) {
                checkCancellation();
                HybridAccessPolicy.requireNetwork(context);
                int count = input.read(buffer);
                if (count == -1) break;
                if (count > size - total) throw new SizeExceededException();
                output.write(buffer, 0, count);
                total += count;
                progress.update(total, size);
            }
            output.getFD().sync();
        } catch (SizeExceededException e) {
            target.delete();
            throw e;
        }
    }

    private static void checkCancellation() throws InterruptedIOException {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException("Descarga cancelada");
    }

    private static final class SizeExceededException extends IOException {
        SizeExceededException() {
            super("La descarga excede el tamaño firmado");
        }
    }
}
