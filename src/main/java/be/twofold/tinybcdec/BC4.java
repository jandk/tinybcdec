package be.twofold.tinybcdec;

final class BC4 extends BlockDecoder {
    private static final int BPP = 4;

    private final byte[] palette = new byte[8];
    private final float[] floatPalette = new float[8];
    private final int[] vendorPalette = new int[8];
    private final boolean signed;
    private final Vendor vendor;

    BC4(boolean signed, Vendor vendor) {
        super(BPP, 8);
        this.signed = signed;
        this.vendor = vendor;
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);
        byte[] palette = this.palette;

        if (vendor == Vendor.REFERENCE) {
            if (signed) {
                VendorReference.bc4PaletteSigned(block, palette);
            } else {
                VendorReference.bc4PaletteUnsigned(block, palette);
            }
        } else {
            int[] vendorPalette = this.vendorPalette;
            buildPaletteVendor(block, signed, vendor, vendorPalette);
            vendor.range(signed).toBytes(vendorPalette, palette);
        }

        long indices = block >>> 16;
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int alpha = Byte.toUnsignedInt(palette[(int) indices & (palette.length - 1)]);
                ByteIO.setInt(dst, dstPos + x * BPP, alpha * 0x01_0101 | 0xFF00_0000);
                indices >>>= 3;
            }
            dstPos += stride;
        }
    }

    static void buildPaletteVendor(long block, boolean signed, Vendor vendor, int[] vendorPalette) {
        int a0 = signed ? Math.max(-127, (byte) (block/*  */)) : (int) (block/*  */) & 0xFF;
        int a1 = signed ? Math.max(-127, (byte) (block >>> 8)) : (int) (block >>> 8) & 0xFF;
        if (vendor == Vendor.INTEL) {
            VendorIntel.bc4Palette(a0, a1, signed, vendorPalette);
        } else if (vendor == Vendor.AMD) {
            VendorAmd.bc4Palette(a0, a1, signed, vendorPalette);
        } else {
            VendorNvidia.bc4Palette(a0, a1, signed, vendorPalette);
        }
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);

        float[] palette = this.floatPalette;
        if (vendor == Vendor.REFERENCE) {
            if (signed) {
                VendorReference.bc4PaletteSigned(block, palette);
            } else {
                VendorReference.bc4PaletteUnsigned(block, palette);
            }
        } else {
            int[] vendorPalette = this.vendorPalette;
            buildPaletteVendor(block, signed, vendor, vendorPalette);
            vendor.range(signed).toFloats(vendorPalette, palette);
        }

        long indices = block >>> 16;
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int pos = dstPos + x * FLOATS_PER_PIXEL;
                float alpha = palette[(int) indices & (palette.length - 1)];
                dst[pos/**/] = alpha;
                dst[pos + 1] = alpha;
                dst[pos + 2] = alpha;
                dst[pos + 3] = +1.0f;
                indices >>>= 3;
            }
            dstPos += stride;
        }
    }
}
