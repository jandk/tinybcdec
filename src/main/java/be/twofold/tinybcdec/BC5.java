package be.twofold.tinybcdec;

final class BC5 extends BlockDecoder {
    private static final int BPP = 4;

    private final byte[] rPalette = new byte[8];
    private final byte[] gPalette = new byte[8];
    private final float[] floatRPalette = new float[8];
    private final float[] floatGPalette = new float[8];
    private final int[] vendorPalette = new int[8];
    private final boolean signed;
    private final Vendor vendor;

    BC5(boolean signed, Vendor vendor) {
        super(BPP, 16);
        this.signed = signed;
        this.vendor = vendor;
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        long rBlock = ByteIO.getLong(src, srcPos/**/);
        long gBlock = ByteIO.getLong(src, srcPos + 8);
        byte[] rPalette = this.rPalette;
        byte[] gPalette = this.gPalette;

        if (vendor == Vendor.REFERENCE) {
            if (signed) {
                VendorReference.bc4PaletteSigned(rBlock, rPalette);
                VendorReference.bc4PaletteSigned(gBlock, gPalette);
            } else {
                VendorReference.bc4PaletteUnsigned(rBlock, rPalette);
                VendorReference.bc4PaletteUnsigned(gBlock, gPalette);
            }
        } else {
            int[] vendorPalette = this.vendorPalette;
            VendorRange range = vendor.range(signed);
            BC4.buildPaletteVendor(rBlock, signed, vendor, vendorPalette);
            range.toBytes(vendorPalette, rPalette);
            BC4.buildPaletteVendor(gBlock, signed, vendor, vendorPalette);
            range.toBytes(vendorPalette, gPalette);
        }

        long rIndices = rBlock >>> 16;
        long gIndices = gBlock >>> 16;
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int rAlpha = Byte.toUnsignedInt(rPalette[(int) rIndices & (rPalette.length - 1)]);
                int gAlpha = Byte.toUnsignedInt(gPalette[(int) gIndices & (gPalette.length - 1)]);
                ByteIO.setInt(dst, dstPos + (x * BPP), (gAlpha << 8) | (rAlpha << 16) | 0xFF00_0000);
                rIndices >>>= 3;
                gIndices >>>= 3;
            }
            dstPos += stride;
        }
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        long rBlock = ByteIO.getLong(src, srcPos/**/);
        long gBlock = ByteIO.getLong(src, srcPos + 8);
        float[] rPalette = this.floatRPalette;
        float[] gPalette = this.floatGPalette;

        if (vendor == Vendor.REFERENCE) {
            if (signed) {
                VendorReference.bc4PaletteSigned(rBlock, rPalette);
                VendorReference.bc4PaletteSigned(gBlock, gPalette);
            } else {
                VendorReference.bc4PaletteUnsigned(rBlock, rPalette);
                VendorReference.bc4PaletteUnsigned(gBlock, gPalette);
            }
        } else {
            int[] vendorPalette = this.vendorPalette;
            VendorRange range = vendor.range(signed);
            BC4.buildPaletteVendor(rBlock, signed, vendor, vendorPalette);
            range.toFloats(vendorPalette, rPalette);
            BC4.buildPaletteVendor(gBlock, signed, vendor, vendorPalette);
            range.toFloats(vendorPalette, gPalette);
        }

        long rIndices = rBlock >>> 16;
        long gIndices = gBlock >>> 16;
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int pos = dstPos + (x * FLOATS_PER_PIXEL);
                dst[pos/**/] = rPalette[(int) rIndices & (rPalette.length - 1)];
                dst[pos + 1] = gPalette[(int) gIndices & (gPalette.length - 1)];
                dst[pos + 2] = 0.0f;
                dst[pos + 3] = 1.0f;
                rIndices >>>= 3;
                gIndices >>>= 3;
            }
            dstPos += stride;
        }
    }
}
