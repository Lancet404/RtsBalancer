package com.mycompany.rtsstand.verifier.uppaal;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

final class BoundedOutputReader {

    private BoundedOutputReader() {
    }

    static String readToString(InputStream in, int maxBytes) throws IOException {
        if (in == null) return "";
        if (maxBytes <= 0) maxBytes = 1024 * 1024;

        byte[] buf = new byte[8192];
        int total = 0;
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(maxBytes, 64 * 1024));

        while (true) {
            int r = in.read(buf);
            if (r == -1) break;
            int remaining = maxBytes - total;
            if (remaining <= 0) break;
            int toWrite = Math.min(r, remaining);
            out.write(buf, 0, toWrite);
            total += toWrite;
            if (toWrite < r) break;
        }

        return out.toString(StandardCharsets.UTF_8);
    }
}


