package com.mycompany.rtsstand.verifier.uppaal;

import java.nio.file.Path;

final class UppaalHomeResolver {

    private UppaalHomeResolver() {
    }

    static Path resolveVerifytaPath(String verifytaProp, String uppaalHomeProp, String uppaalHomeEnv) {
        if (verifytaProp != null && !verifytaProp.isBlank()) {
            return Path.of(verifytaProp.trim());
        }

        String home = firstNonBlank(uppaalHomeProp, uppaalHomeEnv);
        if (home == null) return null;

        // UPPAAL_HOME обычно указывает на каталог установки, verifyta находится в bin/verifyta
        return Path.of(home.trim()).resolve("bin").resolve("verifyta");
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) return a;
        if (b != null && !b.isBlank()) return b;
        return null;
    }
}


