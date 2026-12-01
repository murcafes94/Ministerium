package com.fabri.ministerium;
import org.json.JSONObject;

public final class ContentModuleDescriptor {
    public final String id, version, sha256, language, jurisdiction, license;
    public final long bytes;
    public ContentModuleDescriptor(JSONObject value) throws Exception {
        id = value.getString("id");
        version = value.getString("version");
        sha256 = value.getString("sha256");
        language = value.getString("language");
        jurisdiction = value.getString("jurisdiction");
        license = value.getString("license");
        bytes = value.getLong("bytes");
        if (!id.matches("[a-z0-9][a-z0-9._-]{0,79}") || !version.matches("[a-zA-Z0-9][a-zA-Z0-9._-]{0,63}")
                || ".".equals(version) || "..".equals(version)
                || !sha256.matches("[a-fA-F0-9]{64}") || bytes <= 0 || license.trim().isEmpty())
            throw new IllegalArgumentException("Descriptor de módulo inválido");
    }
}
