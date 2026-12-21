package be.twofold.tinybcdec;

import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.zip.*;

import static org.assertj.core.api.Assertions.*;

final class VendorCaptures {
    private static final Map<Vendor, Map<String, float[]>> CACHE = new EnumMap<>(Vendor.class);

    // Small rounding errors for AMD hardware in the unorm to float conversion
    private static final Map<Float, Float> AMD_UNORM_FIXES = Map.ofEntries(
        Map.entry(0x1.21212p-11f, 0x1.212122p-11f), // 9 / 16320
        Map.entry(0x1.a1a1ap-11f, 0x1.a1a1a2p-11f), // 13 / 16320
        Map.entry(0x1.81010p-05f, 0x1.810102p-05f), // 767 / 16320
        Map.entry(0x1.41010p-04f, 0x1.410102p-04f), // 1279 / 16320
        Map.entry(0x1.81010p-04f, 0x1.810102p-04f), // 1534 / 16320
        Map.entry(0x1.c1010p-04f, 0x1.c10102p-04f), // 1789 / 16320
        Map.entry(0x1.21010p-03f, 0x1.210102p-03f), // 2303 / 16320
        Map.entry(0x1.41010p-03f, 0x1.410102p-03f), // 2558 / 16320
        Map.entry(0x1.61010p-03f, 0x1.610102p-03f), // 2813 / 16320
        Map.entry(0x1.81010p-03f, 0x1.810102p-03f), // 3068 / 16320
        Map.entry(0x1.a1010p-03f, 0x1.a10102p-03f), // 3323 / 16320
        Map.entry(0x1.c1010p-03f, 0x1.c10102p-03f), // 3578 / 16320
        Map.entry(0x1.e1010p-03f, 0x1.e10102p-03f)  // 3833 / 16320
    );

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

    static void checkBC1Bytes(BlockDecoder decoder, boolean bc2Or3, float[] capture, int levels, int shift, int channel) {
        int size = levels * 4;
        ByteBuffer actual = decoder.decode(bc1Grid(levels, shift, bc2Or3), size, size);

        for (int e0 = 0; e0 < levels; e0++) {
            for (int e1 = 0; e1 < (bc2Or3 ? e0 : levels); e1++) {
                for (int i = 0; i < 4; i++) {
                    int expected = Math.round(capture[(e0 * levels + e1) * 4 + i] * 255.0f);
                    int pos = (e0 * 4 * size + e1 * 4 + i) * 4 + channel;
                    assertThat(Byte.toUnsignedInt(actual.get(pos))).isEqualTo(expected);
                }
            }
        }
    }

    static void checkBC1Floats(BlockDecoder decoder, boolean bc2Or3, float[] capture, int levels, int shift, int channel) {
        int size = levels * 4;
        FloatBuffer actual = FloatBuffer.allocate(size * size * 4);
        decoder.decode(bc1Grid(levels, shift, bc2Or3), size, size, actual, size, size);

        for (int e0 = 0; e0 < levels; e0++) {
            for (int e1 = 0; e1 < (bc2Or3 ? e0 : levels); e1++) {
                for (int i = 0; i < 4; i++) {
                    float expected = capture[(e0 * levels + e1) * 4 + i];
                    int pos = (e0 * 4 * size + e1 * 4 + i) * 4 + channel;
                    assertRawBits(actual.get(pos), expected);
                }
            }
        }
    }

    private static ByteBuffer bc1Grid(int levels, int shift, boolean bc2Or3) {
        int bytesPerBlock = bc2Or3 ? 16 : 8;
        ByteBuffer src = ByteBuffer.allocate(levels * levels * bytesPerBlock).order(ByteOrder.LITTLE_ENDIAN);
        for (int e0 = 0; e0 < levels; e0++) {
            for (int e1 = 0; e1 < levels; e1++) {
                if (bc2Or3) {
                    src.putLong(-1L);
                }
                src.putShort((short) (e0 << shift)).putShort((short) (e1 << shift)).putInt(0xE4E4E4E4);
            }
        }
        return src.flip();
    }

    static ByteBuffer bc4Grid(boolean bc3) {
        long indices = 0;
        for (int n = 15; n >= 0; n--) {
            indices = indices << 3 | n % 8;
        }

        int bytesPerBlock = bc3 ? 16 : 8;
        ByteBuffer src = ByteBuffer.allocate(256 * 256 * bytesPerBlock).order(ByteOrder.LITTLE_ENDIAN);
        for (int e0 = 0; e0 < 256; e0++) {
            for (int e1 = 0; e1 < 256; e1++) {
                src.putLong(e0 | e1 << 8 | indices << 16);
                if (bc3) {
                    src.putLong(0xFFFFL);
                }
            }
        }
        return src.flip();
    }

    static int bc4Pixel(int i) {
        int e0 = i >> 11;
        int e1 = i >> 3 & 0xFF;
        int index = i & 7;
        int x = e1 * 4 + (index & 3);
        int y = e0 * 4 + (index >> 2);
        return y * 1024 + x;
    }

    static ByteBuffer bc5Grid() {
        ByteBuffer bc4 = bc4Grid(false);
        ByteBuffer src = ByteBuffer.allocate(256 * 256 * 16).order(ByteOrder.LITTLE_ENDIAN);
        for (int e0 = 0; e0 < 256; e0++) {
            for (int e1 = 0; e1 < 256; e1++) {
                src.putLong(bc4.getLong((e0 * 256 + e1) * 8));
                src.putLong(bc4.getLong((e1 * 256 + e0) * 8));
            }
        }
        return src.flip();
    }

    static int bc4Swapped(int i) {
        int e0 = i >> 11;
        int e1 = i >> 3 & 0xFF;
        return (e1 << 11) | (e0 << 3) | (i & 7);
    }

    static int bc4Max(Vendor vendor, boolean signed) {
        if (vendor == Vendor.AMD) {
            return signed ? 8128 : 16320;
        }
        return signed ? 32767 : 65535;
    }

    static int bc4ExpectedByte(Vendor vendor, boolean signed, float captured) {
        long max = bc4Max(vendor, signed);
        long v = Math.round(captured * max);
        return signed
            ? (int) (((v + max) * 510 + 2 * max) / (4 * max))
            : (int) ((v * 510 + max) / (2 * max));
    }

    static float bc4ExpectedFloat(Vendor vendor, boolean signed, float captured) {
        if (!signed) {
            return vendor == Vendor.AMD ? AMD_UNORM_FIXES.getOrDefault(captured, captured) : captured;
        }

        int max = bc4Max(vendor, true);
        int v = Math.round(captured * max);
        assertRawBits(v / (float) max, captured);
        return (v + max) / (float) (2 * max);
    }

    static void assertRawBits(float actual, float expected) {
        assertThat(Float.floatToRawIntBits(actual)).isEqualTo(Float.floatToRawIntBits(expected));
    }
}
