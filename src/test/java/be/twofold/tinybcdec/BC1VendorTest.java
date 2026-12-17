package be.twofold.tinybcdec;

import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

import java.io.*;

class BC1VendorTest {
    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC1(Vendor vendor) throws IOException {
        BlockDecoder decoder = BlockDecoder.bc1(false, vendor);
        VendorCaptures.checkBC1Bytes(decoder, false, VendorCaptures.get(vendor, "bc1_r.f32"), 32, 11, 2);
        VendorCaptures.checkBC1Bytes(decoder, false, VendorCaptures.get(vendor, "bc1_g.f32"), 64, +5, 1);
        VendorCaptures.checkBC1Bytes(decoder, false, VendorCaptures.get(vendor, "bc1_b.f32"), 32, +0, 0);
    }

    @ParameterizedTest
    @EnumSource(value = Vendor.class, names = {"INTEL", "AMD", "NVIDIA"})
    void testBC1Float(Vendor vendor) throws IOException {
        BlockDecoder decoder = BlockDecoder.bc1(false, vendor);
        VendorCaptures.checkBC1Floats(decoder, false, VendorCaptures.get(vendor, "bc1_r.f32"), 32, 11, 0);
        VendorCaptures.checkBC1Floats(decoder, false, VendorCaptures.get(vendor, "bc1_g.f32"), 64, +5, 1);
        VendorCaptures.checkBC1Floats(decoder, false, VendorCaptures.get(vendor, "bc1_b.f32"), 32, +0, 2);
    }
}
