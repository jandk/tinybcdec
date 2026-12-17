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

    static void assertRawBits(float actual, float expected) {
        assertThat(Float.floatToRawIntBits(actual)).isEqualTo(Float.floatToRawIntBits(expected));
    }
}
