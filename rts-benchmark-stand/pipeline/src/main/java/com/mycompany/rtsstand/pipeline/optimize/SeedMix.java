package com.mycompany.rtsstand.pipeline.optimize;

import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.optimizer.ParameterVectorHasher;

final class SeedMix {

    private SeedMix() {
    }

    static long first8BytesFromSha256(ParameterVector p) {
        String hex = ParameterVectorHasher.sha256(p);
        if (hex == null || hex.length() < 16) return 0L;
        long v = 0L;
        for (int i = 0; i < 16; i++) {
            int d = Character.digit(hex.charAt(i), 16);
            if (d < 0) break;
            v = (v << 4) | d;
        }
        return v;
    }

    /**
     * SplitMix64-style scrambling.
     */
    static long mix64(long z) {
        z += 0x9e3779b97f4a7c15L;
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }
}


