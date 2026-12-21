package be.twofold.tinybcdec;

import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

import java.io.*;
import java.nio.*;

import static org.assertj.core.api.Assertions.*;

class BC5VendorTest {
    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC5Unsigned(Vendor vendor) throws IOException {
        checkBytes(vendor, false, "bc4_unorm.f32");
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC5UnsignedFloat(Vendor vendor) throws IOException {
        checkFloats(vendor, false, "bc4_unorm.f32");
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC5Signed(Vendor vendor) throws IOException {
        checkBytes(vendor, true, "bc4_snorm.f32");
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC5SignedFloat(Vendor vendor) throws IOException {
        checkFloats(vendor, true, "bc4_snorm.f32");
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC5Block(Vendor vendor) throws IOException {
        float[] capture = VendorCaptures.get(vendor, "bc5.f32");
        ByteBuffer actual = BlockDecoder.bc5(false, vendor).decode(block(), 4, 4);

        for (int i = 0; i < 8; i++) {
            int r = VendorCaptures.bc4ExpectedByte(vendor, false, capture[i * 2]);
            int g = VendorCaptures.bc4ExpectedByte(vendor, false, capture[i * 2 + 1]);
            assertThat(Byte.toUnsignedInt(actual.get(i * 4 + 2))).isEqualTo(r);
            assertThat(Byte.toUnsignedInt(actual.get(i * 4 + 1))).isEqualTo(g);
        }
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC5BlockFloat(Vendor vendor) throws IOException {
        float[] capture = VendorCaptures.get(vendor, "bc5.f32");
        FloatBuffer actual = FloatBuffer.allocate(4 * 4 * 4);
        BlockDecoder.bc5(false, vendor).decode(block(), 4, 4, actual, 4, 4);

        for (int i = 0; i < 8; i++) {
            float r = VendorCaptures.bc4ExpectedFloat(vendor, false, capture[i * 2]);
            float g = VendorCaptures.bc4ExpectedFloat(vendor, false, capture[i * 2 + 1]);
            VendorCaptures.assertRawBits(actual.get(i * 4), r);
            VendorCaptures.assertRawBits(actual.get(i * 4 + 1), g);
        }
    }

    private static void checkBytes(Vendor vendor, boolean signed, String name) throws IOException {
        float[] capture = VendorCaptures.get(vendor, name);
        ByteBuffer actual = BlockDecoder.bc5(signed, vendor).decode(VendorCaptures.bc5Grid(), 1024, 1024);

        for (int i = 0; i < capture.length; i++) {
            int pos = VendorCaptures.bc4Pixel(i) * 4;
            int r = VendorCaptures.bc4ExpectedByte(vendor, signed, capture[i]);
            int g = VendorCaptures.bc4ExpectedByte(vendor, signed, capture[VendorCaptures.bc4Swapped(i)]);
            assertThat(Byte.toUnsignedInt(actual.get(pos + 2))).isEqualTo(r);
            assertThat(Byte.toUnsignedInt(actual.get(pos + 1))).isEqualTo(g);
        }
    }

    private static void checkFloats(Vendor vendor, boolean signed, String name) throws IOException {
        float[] capture = VendorCaptures.get(vendor, name);
        FloatBuffer actual = FloatBuffer.allocate(1024 * 1024 * 4);
        BlockDecoder.bc5(signed, vendor).decode(VendorCaptures.bc5Grid(), 1024, 1024, actual, 1024, 1024);

        for (int i = 0; i < capture.length; i++) {
            int pos = VendorCaptures.bc4Pixel(i) * 4;
            float r = VendorCaptures.bc4ExpectedFloat(vendor, signed, capture[i]);
            float g = VendorCaptures.bc4ExpectedFloat(vendor, signed, capture[VendorCaptures.bc4Swapped(i)]);
            VendorCaptures.assertRawBits(actual.get(pos), r);
            VendorCaptures.assertRawBits(actual.get(pos + 1), g);
        }
    }

    private static ByteBuffer block() {
        long indices = 0;
        for (int n = 15; n >= 0; n--) {
            indices = indices << 3 | n % 8;
        }
        return ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
            .putLong(200 | 40 << 8 | indices << 16)
            .putLong(100 | 20 << 8 | indices << 16)
            .flip();
    }
}
