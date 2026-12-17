package be.twofold.tinybcdec;

import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

import java.io.*;
import java.nio.*;

import static org.assertj.core.api.Assertions.*;

class BC2VendorTest {
    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC2(Vendor vendor) throws IOException {
        BlockDecoder decoder = BlockDecoder.bc2(vendor);
        VendorCaptures.checkBC1Bytes(decoder, true, VendorCaptures.get(vendor, "bc1_r.f32"), 32, 11, 2);
        VendorCaptures.checkBC1Bytes(decoder, true, VendorCaptures.get(vendor, "bc1_g.f32"), 64, +5, 1);
        VendorCaptures.checkBC1Bytes(decoder, true, VendorCaptures.get(vendor, "bc1_b.f32"), 32, +0, 0);
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC2Float(Vendor vendor) throws IOException {
        BlockDecoder decoder = BlockDecoder.bc2(vendor);
        VendorCaptures.checkBC1Floats(decoder, true, VendorCaptures.get(vendor, "bc1_r.f32"), 32, 11, 0);
        VendorCaptures.checkBC1Floats(decoder, true, VendorCaptures.get(vendor, "bc1_g.f32"), 64, +5, 1);
        VendorCaptures.checkBC1Floats(decoder, true, VendorCaptures.get(vendor, "bc1_b.f32"), 32, +0, 2);
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC2Alpha(Vendor vendor) throws IOException {
        float[] capture = VendorCaptures.get(vendor, "bc2_alpha.f32");
        ByteBuffer actual = BlockDecoder.bc2(vendor).decode(alphaBlock(), 4, 4);

        for (int i = 0; i < 16; i++) {
            int expected = Math.round(capture[i] * 255.0f);
            assertThat(Byte.toUnsignedInt(actual.get(i * 4 + 3))).isEqualTo(expected);
        }
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC2AlphaFloat(Vendor vendor) throws IOException {
        float[] capture = VendorCaptures.get(vendor, "bc2_alpha.f32");
        FloatBuffer actual = FloatBuffer.allocate(4 * 4 * 4);
        BlockDecoder.bc2(vendor).decode(alphaBlock(), 4, 4, actual, 4, 4);

        for (int i = 0; i < 16; i++) {
            VendorCaptures.assertRawBits(actual.get(i * 4 + 3), capture[i]);
        }
    }

    private static ByteBuffer alphaBlock() {
        long alphas = 0;
        for (int n = 15; n >= 0; n--) {
            alphas = alphas << 4 | n;
        }
        return ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
            .putLong(alphas)
            .putLong(0xFFFFL)
            .flip();
    }
}
