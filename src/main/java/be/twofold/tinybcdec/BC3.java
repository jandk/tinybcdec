package be.twofold.tinybcdec;

final class BC3 extends BlockDecoder {
    private static final int BPP = 4;

    private final byte[] palette = new byte[8];
    private final float[] floatPalette = new float[8];
    private final BC1 colorDecoder;
    private final Vendor vendor;

    BC3(Vendor vendor) {
        super(BPP, 16);
        this.vendor = vendor;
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
        if (vendor == Vendor.REFERENCE) {
            BC4.buildPaletteUnsigned(block, palette);
        } else {
            int a0 = (int) (block/*  */) & 0xFF;
            int a1 = (int) (block >>> 8) & 0xFF;
            palette[0] = (byte) a0;
            palette[1] = (byte) a1;

            if (vendor == Vendor.INTEL) {
                buildPaletteIntel(a0, a1, palette);
            } else if (vendor == Vendor.AMD) {
                buildPaletteAmd(a0, a1, palette);
            } else {
                buildPaletteNvidia(a0, a1, palette);
            }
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

    private static void buildPaletteIntel(int a0, int a1, byte[] palette) {
        if (a0 > a1) {
            palette[2] = (byte) BC.lerp8(a0, a1, +37);
            palette[3] = (byte) BC.lerp8(a0, a1, +73);
            palette[4] = (byte) BC.lerp8(a0, a1, 110);
            palette[5] = (byte) BC.lerp8(a0, a1, 146);
            palette[6] = (byte) BC.lerp8(a0, a1, 183);
            palette[7] = (byte) BC.lerp8(a0, a1, 219);
        } else {
            palette[2] = (byte) BC.lerp8(a0, a1, +51);
            palette[3] = (byte) BC.lerp8(a0, a1, 102);
            palette[4] = (byte) BC.lerp8(a0, a1, 154);
            palette[5] = (byte) BC.lerp8(a0, a1, 205);
            palette[6] = (byte) 0x00;
            palette[7] = (byte) 0xFF;
        }
    }

    private static void buildPaletteAmd(int a0, int a1, byte[] palette) {
        if (a0 > a1) {
            palette[2] = (byte) BC.lerp6(a0, a1, +9);
            palette[3] = (byte) BC.lerp6(a0, a1, 18);
            palette[4] = (byte) BC.lerp6(a0, a1, 27);
            palette[5] = (byte) BC.lerp6(a0, a1, 37);
            palette[6] = (byte) BC.lerp6(a0, a1, 46);
            palette[7] = (byte) BC.lerp6(a0, a1, 55);
        } else {
            palette[2] = (byte) BC.lerp6(a0, a1, 13);
            palette[3] = (byte) BC.lerp6(a0, a1, 26);
            palette[4] = (byte) BC.lerp6(a0, a1, 38);
            palette[5] = (byte) BC.lerp6(a0, a1, 51);
            palette[6] = (byte) 0x00;
            palette[7] = (byte) 0xFF;
        }
    }

    private static void buildPaletteNvidia(int a0, int a1, byte[] palette) {
        int diff = a1 - a0;
        if (a0 > a1) {
            palette[2] = (byte) (a0 + nvScaleAndRound(36, +diff));
            palette[3] = (byte) (a0 + nvScaleAndRound(36, +2 * diff));
            palette[4] = (byte) (a1 + nvScaleAndRound(36, -4 * diff));
            palette[5] = (byte) (a0 + nvScaleAndRound(36, +4 * diff));
            palette[6] = (byte) (a1 + nvScaleAndRound(36, -2 * diff));
            palette[7] = (byte) (a1 + nvScaleAndRound(36, -diff));
        } else {
            palette[2] = (byte) (a0 + nvScaleAndRound(48, +diff));
            palette[3] = (byte) (a0 + nvScaleAndRound(48, +2 * diff));
            palette[4] = (byte) (a1 + nvScaleAndRound(48, -2 * diff));
            palette[5] = (byte) (a1 + nvScaleAndRound(48, -diff));
            palette[6] = (byte) 0x00;
            palette[7] = (byte) 0xFF;
        }
    }

    private static int nvScaleAndRound(int k, int d) {
        return ((k * d) + (d >> 3) + 128) >> 8;
    }

    private void decodeAlpha(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);
        int a0 = (int) (block/*  */) & 0xFF;
        int a1 = (int) (block >>> 8) & 0xFF;

        float[] floatPalette = this.floatPalette;
        floatPalette[0] = a0 / 255.0f;
        floatPalette[1] = a1 / 255.0f;

        if (vendor == Vendor.REFERENCE) {
            BC4.lerpPalette(floatPalette, floatPalette[0], floatPalette[1]);
        } else {
            byte[] palette = this.palette;
            if (vendor == Vendor.INTEL) {
                buildPaletteIntel(a0, a1, palette);
            } else if (vendor == Vendor.AMD) {
                buildPaletteAmd(a0, a1, palette);
            } else {
                buildPaletteNvidia(a0, a1, palette);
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
        for (int i = 2; i < palette.length; i++) {
            floatPalette[i] = Byte.toUnsignedInt(palette[i]) / 255.0f;
        }
    }
}
