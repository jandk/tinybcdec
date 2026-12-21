package be.twofold.tinybcdec;

import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

import java.io.*;
import java.nio.*;

import static org.assertj.core.api.Assertions.*;

class BC4VendorTest {
    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC4Unsigned(Vendor vendor) throws IOException {
        checkBytes(vendor, false, "bc4_unorm.f32");
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC4UnsignedFloat(Vendor vendor) throws IOException {
        checkFloats(vendor, false, "bc4_unorm.f32");
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC4Signed(Vendor vendor) throws IOException {
        checkBytes(vendor, true, "bc4_snorm.f32");
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC4SignedFloat(Vendor vendor) throws IOException {
        checkFloats(vendor, true, "bc4_snorm.f32");
    }

    private static void checkBytes(Vendor vendor, boolean signed, String name) throws IOException {
        float[] capture = VendorCaptures.get(vendor, name);
        ByteBuffer actual = BlockDecoder.bc4(signed, vendor).decode(VendorCaptures.bc4Grid(false), 1024, 1024);

        for (int i = 0; i < capture.length; i++) {
            int expected = VendorCaptures.bc4ExpectedByte(vendor, signed, capture[i]);
            assertThat(Byte.toUnsignedInt(actual.get(VendorCaptures.bc4Pixel(i) * 4))).isEqualTo(expected);
        }
    }

    private static void checkFloats(Vendor vendor, boolean signed, String name) throws IOException {
        float[] capture = VendorCaptures.get(vendor, name);
        FloatBuffer actual = FloatBuffer.allocate(1024 * 1024 * 4);
        BlockDecoder.bc4(signed, vendor).decode(VendorCaptures.bc4Grid(false), 1024, 1024, actual, 1024, 1024);

        for (int i = 0; i < capture.length; i++) {
            float expected = VendorCaptures.bc4ExpectedFloat(vendor, signed, capture[i]);
            VendorCaptures.assertRawBits(actual.get(VendorCaptures.bc4Pixel(i) * 4), expected);
        }
    }
}
