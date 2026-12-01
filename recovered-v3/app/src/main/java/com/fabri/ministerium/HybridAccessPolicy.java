package com.fabri.ministerium;

import android.content.Context;
import java.io.IOException;

/** Shared policy for explicit remote content operations. Local reads remain unrestricted. */
public final class HybridAccessPolicy {
    private HybridAccessPolicy() {}

    public static boolean allowsNetwork(Context context) {
        return mode(context) != 2;
    }

    public static boolean prefersNetwork(Context context) {
        return mode(context) == 1;
    }

    private static int mode(Context context) {
        return context.getSharedPreferences("hybrid_preferences", Context.MODE_PRIVATE)
                .getInt("mode", 0);
    }

    public static void requireNetwork(Context context) throws IOException {
        if (!allowsNetwork(context)) {
            throw new IOException("Modo sin conexión: las descargas están desactivadas.");
        }
    }
}
