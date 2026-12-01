package com.fabri.ministerium;
import java.security.PublicKey;
import java.security.Signature;

public final class ModuleCatalogSignature {
    private ModuleCatalogSignature() {}
    /** The public key must be pinned by the application, not supplied by the downloaded catalog. */
    public static boolean verify(byte[] catalog, byte[] signature, PublicKey trustedKey) throws java.security.GeneralSecurityException {
        Signature verifier = Signature.getInstance("SHA256withRSA");
        verifier.initVerify(trustedKey);
        verifier.update(catalog);
        return verifier.verify(signature);
    }
}
