package be.twofold.tinybcdec;

import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

import java.io.*;
import java.nio.*;

import static org.assertj.core.api.Assertions.*;

class BC1VendorTest {
    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC1(Vendor vendor) throws IOException {
        checkBytes(vendor, VendorCaptures.get(vendor, "bc1_r.f32"), 32, 11, 2);
        checkBytes(vendor, VendorCaptures.get(vendor, "bc1_g.f32"), 64, +5, 1);
        checkBytes(vendor, VendorCaptures.get(vendor, "bc1_b.f32"), 32, +0, 0);
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC1Float(Vendor vendor) throws IOException {
        checkFloats(vendor, VendorCaptures.get(vendor, "bc1_r.f32"), 32, 11, 0);
        checkFloats(vendor, VendorCaptures.get(vendor, "bc1_g.f32"), 64, +5, 1);
        checkFloats(vendor, VendorCaptures.get(vendor, "bc1_b.f32"), 32, +0, 2);
    }

    private static void checkBytes(Vendor vendor, float[] capture, int levels, int shift, int channel) {
        int size = levels * 4;
        ByteBuffer actual = BlockDecoder.bc1(false, vendor).decode(VendorCaptures.bc1Grid(levels, shift), size, size);

        for (int e0 = 0; e0 < levels; e0++) {
            for (int e1 = 0; e1 < levels; e1++) {
                for (int i = 0; i < 4; i++) {
                    int expected = Math.round(capture[(e0 * levels + e1) * 4 + i] * 255.0f);
                    int pos = (e0 * 4 * size + e1 * 4 + i) * 4 + channel;
                    assertThat(Byte.toUnsignedInt(actual.get(pos))).isEqualTo(expected);
                }
            }
        }
    }

    private static void checkFloats(Vendor vendor, float[] capture, int levels, int shift, int channel) {
        int size = levels * 4;
        FloatBuffer actual = FloatBuffer.allocate(size * size * 4);
        BlockDecoder.bc1(false, vendor).decode(VendorCaptures.bc1Grid(levels, shift), size, size, actual, size, size);

        for (int e0 = 0; e0 < levels; e0++) {
            for (int e1 = 0; e1 < levels; e1++) {
                for (int i = 0; i < 4; i++) {
                    float expected = capture[(e0 * levels + e1) * 4 + i];
                    int pos = (e0 * 4 * size + e1 * 4 + i) * 4 + channel;
                    VendorCaptures.assertRawBits(actual.get(pos), expected);
                }
            }
        }
    }
}
