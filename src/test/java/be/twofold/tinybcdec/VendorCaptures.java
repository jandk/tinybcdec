package be.twofold.tinybcdec;

import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.zip.*;

import static org.assertj.core.api.Assertions.*;

final class VendorCaptures {
    private static final Map<Vendor, Map<String, float[]>> CACHE = new EnumMap<>(Vendor.class);

    private VendorCaptures() {
    }

    static synchronized float[] get(Vendor vendor, String name) throws IOException {
        Map<String, float[]> captures = CACHE.get(vendor);
        if (captures == null) {
            captures = readCaptures(vendor);
            CACHE.put(vendor, captures);
        }
        return Objects.requireNonNull(captures.get(name), name);
    }

    private static Map<String, float[]> readCaptures(Vendor vendor) throws IOException {
        String filename = "/vendor/" + vendor.name().toLowerCase(Locale.ROOT) + ".zip";
        InputStream in = Objects.requireNonNull(VendorCaptures.class.getResourceAsStream(filename), filename);

        Map<String, float[]> captures = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(in)) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (!entry.getName().endsWith(".f32")) {
                    continue;
                }

                FloatBuffer buffer = ByteBuffer
                    .wrap(zip.readAllBytes())
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .asFloatBuffer();

                float[] floats = new float[buffer.remaining()];
                buffer.get(floats);
                captures.put(entry.getName(), floats);
            }
        }
        return captures;
    }

    static ByteBuffer bc1Grid(int levels, int shift) {
        ByteBuffer src = ByteBuffer.allocate(levels * levels * 8).order(ByteOrder.LITTLE_ENDIAN);
        for (int e0 = 0; e0 < levels; e0++) {
            for (int e1 = 0; e1 < levels; e1++) {
                src.putShort((short) (e0 << shift)).putShort((short) (e1 << shift)).putInt(0xE4E4E4E4);
            }
        }
        return src.flip();
    }

    static void assertRawBits(float actual, float expected) {
        assertThat(Float.floatToRawIntBits(actual)).isEqualTo(Float.floatToRawIntBits(expected));
    }
}
