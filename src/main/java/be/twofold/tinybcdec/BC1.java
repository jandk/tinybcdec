package be.twofold.tinybcdec;

import java.util.*;

final class BC1 extends BlockDecoder {
    private static final int BPP = 4;

    private final int[] palette = new int[4];
    private final float[] floatPalette = new float[16];
    private final boolean bc2Or3;
    private final int color3;
    private final float alpha3;
    private final Vendor vendor;

    BC1(BC1Mode mode, Vendor vendor) {
        super(BPP, 8);
        this.bc2Or3 = mode == BC1Mode.BC2OR3;
        this.color3 = mode == BC1Mode.OPAQUE ? 0xFF000000 : 0;
        this.alpha3 = mode == BC1Mode.OPAQUE ? 1.0f : 0.0f;
        this.vendor = Objects.requireNonNull(vendor, "vendor");

        floatPalette[+3] = 1.0f;
        floatPalette[+7] = 1.0f;
        floatPalette[11] = 1.0f;
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);

        int c0 = (char) (block/*   */);
        int c1 = (char) (block >>> 16);
        boolean fourColor = bc2Or3 || c0 > c1;

        // If for speed and bytecode size
        if (vendor == Vendor.REFERENCE) {
            VendorReference.bc1Palette(c0, c1, fourColor, palette, color3);
        } else if (vendor == Vendor.INTEL) {
            VendorIntel.bc1Palette(c0, c1, fourColor, palette, color3);
        } else if (vendor == Vendor.AMD) {
            VendorAmd.bc1Palette(c0, c1, fourColor, palette, color3);
        } else {
            VendorNvidia.bc1Palette(c0, c1, fourColor, palette, color3);
        }

        int indices = (int) (block >>> 32);
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int color = palette[indices & (palette.length - 1)];
                ByteIO.setInt(dst, dstPos + x * BPP, color);
                indices >>>= 2;
            }
            dstPos += stride;
        }
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);

        int c0 = (char) (block/*   */);
        int c1 = (char) (block >>> 16);

        float[] floatPalette = this.floatPalette;
        boolean fourColor = bc2Or3 || c0 > c1;
        if (vendor == Vendor.REFERENCE) {
            VendorReference.bc1Palette(c0, c1, fourColor, floatPalette, alpha3);
        } else {
            int[] palette = this.palette;
            if (vendor == Vendor.INTEL) {
                VendorIntel.bc1Palette(c0, c1, fourColor, palette, color3);
            } else if (vendor == Vendor.AMD) {
                VendorAmd.bc1Palette(c0, c1, fourColor, palette, color3);
            } else {
                VendorNvidia.bc1Palette(c0, c1, fourColor, palette, color3);
            }
            buildFloatPalette(palette, floatPalette);
        }

        int indices = (int) (block >>> 32);
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                System.arraycopy(
                    floatPalette, (indices & 0x03) * FLOATS_PER_PIXEL,
                    dst, dstPos + x * FLOATS_PER_PIXEL,
                    FLOATS_PER_PIXEL
                );
                indices >>>= 2;
            }
            dstPos += stride;
        }
    }

    static int expand5(int i) {
        return i << 3 | i >> 2;
    }

    static int expand6(int i) {
        return i << 2 | i >> 4;
    }

    static int bgr(int r, int g, int b) {
        return b | g << 8 | r << 16 | 0xFF000000;
    }

    private static void buildFloatPalette(int[] palette, float[] floatPalette) {
        for (int i = 0; i < 4; i++) {
            int color = palette[i];
            floatPalette[i * 4/**/] = (color >>> 16 & 0xFF) / 255.0f; // R
            floatPalette[i * 4 + 1] = (color >>> +8 & 0xFF) / 255.0f; // G
            floatPalette[i * 4 + 2] = (color /*  */ & 0xFF) / 255.0f; // B
            floatPalette[i * 4 + 3] = (color >>> 24 /*  */) / 255.0f; // A
        }
    }
}
