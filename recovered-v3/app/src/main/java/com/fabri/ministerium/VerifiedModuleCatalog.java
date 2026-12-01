package com.fabri.ministerium;

import java.security.PublicKey;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Only accepts descriptors from a catalog verified with an independently trusted key. */
public final class VerifiedModuleCatalog {
    private final Map<String, ContentModuleDescriptor> modules;
    private VerifiedModuleCatalog(Map<String, ContentModuleDescriptor> modules) {
        this.modules = Collections.unmodifiableMap(modules);
    }
    public static VerifiedModuleCatalog parse(byte[] payload, byte[] signature, PublicKey trustedKey) throws Exception {
        if (payload.length > 4 * 1024 * 1024) throw new IllegalArgumentException("Catálogo demasiado grande");
        if (!ModuleCatalogSignature.verify(payload, signature, trustedKey))
            throw new java.security.SignatureException("Firma del catálogo inválida");
        JSONObject root = new JSONObject(new String(payload, StandardCharsets.UTF_8));
        if (root.getInt("schema") != 1) throw new IllegalArgumentException("Esquema no compatible");
        JSONArray entries = root.getJSONArray("modules");
        Map<String, ContentModuleDescriptor> modules = new LinkedHashMap<>();
        for (int i = 0; i < entries.length(); i++) {
            ContentModuleDescriptor module = new ContentModuleDescriptor(entries.getJSONObject(i));
            if (modules.put(module.id, module) != null) throw new IllegalArgumentException("Módulo duplicado");
        }
        return new VerifiedModuleCatalog(modules);
    }
    public java.util.Collection<ContentModuleDescriptor> entries() {
        return modules.values();
    }

    public ContentModuleDescriptor require(String id) {
        ContentModuleDescriptor module = modules.get(id);
        if (module == null) throw new IllegalArgumentException("Módulo no autorizado");
        return module;
    }
}
