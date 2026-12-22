package be.twofold.tinybcdec;

import java.util.*;

final class BC3 extends BlockDecoder {
    private static final int BPP = 4;

    private final byte[] palette = new byte[8];
    private final float[] floatPalette = new float[8];
    private final BC1 colorDecoder;
    private final Vendor vendor;

    BC3(Vendor vendor) {
        super(BPP, 16);
        this.vendor = Objects.requireNonNull(vendor, "vendor");
        colorDecoder = new BC1(BC1Mode.BC2OR3, vendor);
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        colorDecoder.decodeBlock(src, srcPos + 8, dst, dstPos/**/, stride);
        decodeAlpha(src, srcPos/**/, dst, dstPos + 3, stride);
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        colorDecoder.decodeBlock(src, srcPos + 8, dst, dstPos/**/, stride);
        decodeAlpha(src, srcPos/**/, dst, dstPos + 3, stride);
    }

    private void decodeAlpha(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);
        byte[] palette = this.palette;

        int a0 = (int) (block/*  */) & 0xFF;
        int a1 = (int) (block >>> 8) & 0xFF;
        if (vendor == Vendor.REFERENCE) {
            VendorReference.bc4Palette(a0, a1, false, palette);
        } else if (vendor == Vendor.INTEL) {
            VendorIntel.bc3Palette(a0, a1, palette);
        } else if (vendor == Vendor.AMD) {
            VendorAmd.bc3Palette(a0, a1, palette);
        } else {
            VendorNvidia.bc3Palette(a0, a1, palette);
        }

        long indices = block >>> 16;
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                byte alpha = palette[(int) indices & (palette.length - 1)];
                dst[dstPos + x * BPP] = alpha;
                indices >>>= 3;
            }
            dstPos += stride;
        }
    }

    private void decodeAlpha(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);
        float[] floatPalette = this.floatPalette;

        int a0 = (int) (block/*  */) & 0xFF;
        int a1 = (int) (block >>> 8) & 0xFF;
        if (vendor == Vendor.REFERENCE) {
            VendorReference.bc4Palette(a0, a1, false, floatPalette);
        } else {
            byte[] palette = this.palette;
            if (vendor == Vendor.INTEL) {
                VendorIntel.bc3Palette(a0, a1, palette);
            } else if (vendor == Vendor.AMD) {
                VendorAmd.bc3Palette(a0, a1, palette);
            } else {
                VendorNvidia.bc3Palette(a0, a1, palette);
            }
            buildFloatPalette(palette, floatPalette);
        }

        long indices = block >>> 16;
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                float alpha = floatPalette[(int) indices & (floatPalette.length - 1)];
                dst[dstPos + x * FLOATS_PER_PIXEL] = alpha;
                indices >>>= 3;
            }
            dstPos += stride;
        }
    }

    private static void buildFloatPalette(byte[] palette, float[] floatPalette) {
        for (int i = 0; i < palette.length; i++) {
            floatPalette[i] = Byte.toUnsignedInt(palette[i]) / 255.0f;
        }
    }
}
