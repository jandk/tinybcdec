package be.twofold.tinybcdec;

import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

import java.io.*;
import java.nio.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class BC4VendorTest {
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

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC4Unsigned(Vendor vendor) throws IOException {
        float[] capture = VendorCaptures.get(vendor, "bc4_unorm.f32");
        ByteBuffer actual = BlockDecoder.bc4(false, vendor).decode(VendorCaptures.bc4Grid(false), 1024, 1024);

        long max = max(vendor, false);
        for (int i = 0; i < capture.length; i++) {
            long v = Math.round(capture[i] * max);
            int expected = (int) ((v * 510 + max) / (2 * max));
            assertThat(Byte.toUnsignedInt(actual.get(VendorCaptures.bc4Pixel(i) * 4))).isEqualTo(expected);
        }
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC4UnsignedFloat(Vendor vendor) throws IOException {
        float[] capture = VendorCaptures.get(vendor, "bc4_unorm.f32");
        FloatBuffer actual = FloatBuffer.allocate(1024 * 1024 * 4);
        BlockDecoder.bc4(false, vendor).decode(VendorCaptures.bc4Grid(false), 1024, 1024, actual, 1024, 1024);

        for (int i = 0; i < capture.length; i++) {
            float expected = vendor == Vendor.AMD
                ? AMD_UNORM_FIXES.getOrDefault(capture[i], capture[i])
                : capture[i];
            VendorCaptures.assertRawBits(actual.get(VendorCaptures.bc4Pixel(i) * 4), expected);
        }
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC4Signed(Vendor vendor) throws IOException {
        float[] capture = VendorCaptures.get(vendor, "bc4_snorm.f32");
        ByteBuffer actual = BlockDecoder.bc4(true, vendor).decode(VendorCaptures.bc4Grid(false), 1024, 1024);

        long max = max(vendor, true);
        for (int i = 0; i < capture.length; i++) {
            long v = Math.round(capture[i] * max);
            int expected = (int) (((v + max) * 510 + 2 * max) / (4 * max));
            assertThat(Byte.toUnsignedInt(actual.get(VendorCaptures.bc4Pixel(i) * 4))).isEqualTo(expected);
        }
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC4SignedFloat(Vendor vendor) throws IOException {
        float[] capture = VendorCaptures.get(vendor, "bc4_snorm.f32");
        FloatBuffer actual = FloatBuffer.allocate(1024 * 1024 * 4);
        BlockDecoder.bc4(true, vendor).decode(VendorCaptures.bc4Grid(false), 1024, 1024, actual, 1024, 1024);

        // Signed values are decoded to [0, 1], so map the vendor's integer the same way
        int max = max(vendor, true);
        for (int i = 0; i < capture.length; i++) {
            int v = Math.round(capture[i] * max);
            VendorCaptures.assertRawBits(v / (float) max, capture[i]);

            float expected = (v + max) / (float) (2 * max);
            VendorCaptures.assertRawBits(actual.get(VendorCaptures.bc4Pixel(i) * 4), expected);
        }
    }

    private static int max(Vendor vendor, boolean signed) {
        if (vendor == Vendor.AMD) {
            return signed ? 8128 : 16320;
        }
        return signed ? 32767 : 65535;
    }
}
