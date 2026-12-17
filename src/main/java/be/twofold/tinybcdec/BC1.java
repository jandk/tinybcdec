package be.twofold.tinybcdec;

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
        this.vendor = vendor;

        floatPalette[+3] = 1.0f;
        floatPalette[+7] = 1.0f;
        floatPalette[11] = 1.0f;
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);

        int c0 = (char) (block/*   */);
        int c1 = (char) (block >>> 16);
        boolean fourColor = c0 > c1 || bc2Or3;

        // If for speed and bytecode size
        if (vendor == Vendor.REFERENCE) {
            buildPaletteReference(c0, c1, fourColor, palette, color3);
        } else if (vendor == Vendor.INTEL) {
            buildPaletteIntel(c0, c1, fourColor, palette, color3);
        } else if (vendor == Vendor.AMD) {
            buildPaletteAmd(c0, c1, fourColor, palette, color3);
        } else if (vendor == Vendor.NVIDIA) {
            buildPaletteNvidia(c0, c1, fourColor, palette, color3);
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

    private static void buildPaletteReference(int c0, int c1, boolean fourColor, int[] palette, int color3) {
        int r0 = c0 >>> 11 & 0x1F, g0 = c0 >>> 5 & 0x3F, b0 = c0 & 0x1F;
        int r1 = c1 >>> 11 & 0x1F, g1 = c1 >>> 5 & 0x3F, b1 = c1 & 0x1F;

        palette[0] = bgr(scale031(r0), scale063(g0), scale031(b0));
        palette[1] = bgr(scale031(r1), scale063(g1), scale031(b1));

        if (fourColor) {
            palette[2] = bgr(scale093(2 * r0 + r1), scale189(2 * g0 + g1), scale093(2 * b0 + b1));
            palette[3] = bgr(scale093(r0 + 2 * r1), scale189(g0 + 2 * g1), scale093(b0 + 2 * b1));
        } else {
            palette[2] = bgr(scale062(r0 + r1), scale126(g0 + g1), scale062(b0 + b1));
            palette[3] = color3;
        }
    }

    private static void buildPaletteIntel(int c0, int c1, boolean fourColor, int[] palette, int color3) {
        int r0 = expand5(c0 >>> 11 & 0x1F), g0 = expand6(c0 >>> 5 & 0x3F), b0 = expand5(c0 & 0x1F);
        int r1 = expand5(c1 >>> 11 & 0x1F), g1 = expand6(c1 >>> 5 & 0x3F), b1 = expand5(c1 & 0x1F);

        palette[0] = bgr(r0, g0, b0);
        palette[1] = bgr(r1, g1, b1);

        if (fourColor) {
            palette[2] = bgr(lerp8(r0, r1, +85), lerp8(g0, g1, +85), lerp8(b0, b1, +85));
            palette[3] = bgr(lerp8(r0, r1, 171), lerp8(g0, g1, 171), lerp8(b0, b1, 171));
        } else {
            // Simplified, bit exact to `128 * a + 128 * b + 128 >> 8`, divide out 128
            palette[2] = bgr(r0 + r1 + 1 >> 1, g0 + g1 + 1 >> 1, b0 + b1 + 1 >> 1);
            palette[3] = color3;
        }
    }

    private static int lerp8(int a, int b, int w) {
        return (((256 - w) * a) + (w * b) + 128) >> 8;
    }

    private static void buildPaletteAmd(int c0, int c1, boolean fourColor, int[] palette, int color3) {
        int r0 = expand5(c0 >>> 11 & 0x1F), g0 = expand6(c0 >>> 5 & 0x3F), b0 = expand5(c0 & 0x1F);
        int r1 = expand5(c1 >>> 11 & 0x1F), g1 = expand6(c1 >>> 5 & 0x3F), b1 = expand5(c1 & 0x1F);

        palette[0] = bgr(r0, g0, b0);
        palette[1] = bgr(r1, g1, b1);

        if (fourColor) {
            palette[2] = bgr(lerp6(r0, r1, 21), lerp6(g0, g1, 21), lerp6(b0, b1, 21));
            palette[3] = bgr(lerp6(r0, r1, 43), lerp6(g0, g1, 43), lerp6(b0, b1, 43));
        } else {
            // Simplified, bit exact to `32 * a + 32 * b + 32 >> 6`, divide out 32
            palette[2] = bgr(r0 + r1 + 1 >> 1, g0 + g1 + 1 >> 1, b0 + b1 + 1 >> 1);
            palette[3] = color3;
        }
    }

    private static int lerp6(int a, int b, int w) {
        return (((64 - w) * a) + (w * b) + 32) >> 6;
    }

    private static void buildPaletteNvidia(int c0, int c1, boolean fourColor, int[] palette, int color3) {
        int r0 = c0 >>> 11 & 0x1F, g0 = expand6(c0 >>> 5 & 0x3F), b0 = c0 & 0x1F;
        int r1 = c1 >>> 11 & 0x1F, g1 = expand6(c1 >>> 5 & 0x3F), b1 = c1 & 0x1F;

        palette[0] = bgr(expand5(r0), g0, expand5(b0));
        palette[1] = bgr(expand5(r1), g1, expand5(b1));

        if (fourColor) {
            palette[2] = bgr(((2 * r0 + r1) * 22) >> 3, nvGreen(g0, g1, 80), ((2 * b0 + b1) * 22) >> 3);
            palette[3] = bgr(((r0 + 2 * r1) * 22) >> 3, nvGreen(g1, g0, 80), ((b0 + 2 * b1) * 22) >> 3);
        } else {
            palette[2] = bgr(((r0 + r1) * 33) >> 3, nvGreen(g0, g1, 128), ((b0 + b1) * 33) >> 3);
            palette[3] = color3;
        }
    }

    private static int nvGreen(int a, int b, int k) {
        int d = b - a;
        return a + (128 + k * d + (d >> 2) >> 8);
    }

    private static int expand5(int i) {
        return i << 3 | i >> 2;
    }

    private static int expand6(int i) {
        return i << 2 | i >> 4;
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);

        int c0 = (char) (block/*   */);
        int c1 = (char) (block >>> 16);

        float[] floatPalette = this.floatPalette;
        boolean fourColor = c0 > c1 || bc2Or3;
        if (vendor == Vendor.REFERENCE) {
            buildPaletteReference(c0, c1, fourColor, floatPalette, alpha3);
        } else {
            int[] palette = this.palette;
            if (vendor == Vendor.INTEL) {
                buildPaletteIntel(c0, c1, fourColor, palette, color3);
            } else if (vendor == Vendor.AMD) {
                buildPaletteAmd(c0, c1, fourColor, palette, color3);
            } else if (vendor == Vendor.NVIDIA) {
                buildPaletteNvidia(c0, c1, fourColor, palette, color3);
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

    private static void buildPaletteReference(int c0, int c1, boolean fourColor, float[] palette, float alpha3) {
        float r0 = ((c0 >>> 11) & 0x1F) * (1.0f / 31.0f);
        float g0 = ((c0 >>> +5) & 0x3F) * (1.0f / 63.0f);
        float b0 = ((c0/*   */) & 0x1F) * (1.0f / 31.0f);

        float r1 = ((c1 >>> 11) & 0x1F) * (1.0f / 31.0f);
        float g1 = ((c1 >>> +5) & 0x3F) * (1.0f / 63.0f);
        float b1 = ((c1/*   */) & 0x1F) * (1.0f / 31.0f);

        palette[0] = r0;
        palette[1] = g0;
        palette[2] = b0;

        palette[4] = r1;
        palette[5] = g1;
        palette[6] = b1;

        if (fourColor) {
            palette[+8] = lerp(r0, r1, 1.0f / 3.0f);
            palette[+9] = lerp(g0, g1, 1.0f / 3.0f);
            palette[10] = lerp(b0, b1, 1.0f / 3.0f);

            palette[12] = lerp(r0, r1, 2.0f / 3.0f);
            palette[13] = lerp(g0, g1, 2.0f / 3.0f);
            palette[14] = lerp(b0, b1, 2.0f / 3.0f);
            palette[15] = 1.0f;
        } else {
            palette[+8] = lerp(r0, r1, 1.0f / 2.0f);
            palette[+9] = lerp(g0, g1, 1.0f / 2.0f);
            palette[10] = lerp(b0, b1, 1.0f / 2.0f);

            palette[12] = 0.0f;
            palette[13] = 0.0f;
            palette[14] = 0.0f;
            palette[15] = alpha3;
        }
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

    private static int bgr(int r, int g, int b) {
        return b | g << 8 | r << 16 | 0xFF000000;
    }

    private static int scale031(int i) {
        return (i * 527 + 23) >>> 6;
    }

    private static int scale063(int i) {
        return (i * 259 + 33) >>> 6;
    }

    private static int scale093(int i) {
        return (i * 351 + 61) >>> 7;
    }

    private static int scale189(int i) {
        return (i * 2763 + 1039) >>> 11;
    }

    private static int scale062(int i) {
        return (i * 1053 + 125) >>> 8;
    }

    private static int scale126(int i) {
        return (i * 4145 + 1019) >>> 11;
    }
}
