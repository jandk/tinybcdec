package be.twofold.tinybcdec;

import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

import java.io.*;
import java.nio.*;

import static org.assertj.core.api.Assertions.*;

class BC3VendorTest {
    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC3(Vendor vendor) throws IOException {
        BlockDecoder decoder = BlockDecoder.bc3(vendor);
        VendorCaptures.checkBC1Bytes(decoder, true, VendorCaptures.get(vendor, "bc1_r.f32"), 32, 11, 2);
        VendorCaptures.checkBC1Bytes(decoder, true, VendorCaptures.get(vendor, "bc1_g.f32"), 64, +5, 1);
        VendorCaptures.checkBC1Bytes(decoder, true, VendorCaptures.get(vendor, "bc1_b.f32"), 32, +0, 0);
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC3Float(Vendor vendor) throws IOException {
        BlockDecoder decoder = BlockDecoder.bc3(vendor);
        VendorCaptures.checkBC1Floats(decoder, true, VendorCaptures.get(vendor, "bc1_r.f32"), 32, 11, 0);
        VendorCaptures.checkBC1Floats(decoder, true, VendorCaptures.get(vendor, "bc1_g.f32"), 64, +5, 1);
        VendorCaptures.checkBC1Floats(decoder, true, VendorCaptures.get(vendor, "bc1_b.f32"), 32, +0, 2);
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC3Alpha(Vendor vendor) throws IOException {
        float[] capture = VendorCaptures.get(vendor, "bc3_alpha.f32");
        ByteBuffer actual = BlockDecoder.bc3(vendor).decode(VendorCaptures.bc4Grid(true), 1024, 1024);

        for (int i = 0; i < capture.length; i++) {
            int expected = Math.round(capture[i] * 255.0f);
            assertThat(Byte.toUnsignedInt(actual.get(VendorCaptures.bc4Pixel(i) * 4 + 3))).isEqualTo(expected);
        }
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC3AlphaFloat(Vendor vendor) throws IOException {
        float[] capture = VendorCaptures.get(vendor, "bc3_alpha.f32");
        FloatBuffer actual = FloatBuffer.allocate(1024 * 1024 * 4);
        BlockDecoder.bc3(vendor).decode(VendorCaptures.bc4Grid(true), 1024, 1024, actual, 1024, 1024);

        for (int i = 0; i < capture.length; i++) {
            VendorCaptures.assertRawBits(actual.get(VendorCaptures.bc4Pixel(i) * 4 + 3), capture[i]);
        }
    }
}
