package be.twofold.tinybcdec;

final class VendorReference {
    private VendorReference() {
    }

    static void bc1Palette(int c0, int c1, boolean fourColor, int[] palette, int color3) {
        int r0 = c0 >>> 11 & 0x1F, g0 = c0 >>> 5 & 0x3F, b0 = c0 & 0x1F;
        int r1 = c1 >>> 11 & 0x1F, g1 = c1 >>> 5 & 0x3F, b1 = c1 & 0x1F;

        palette[0] = BC.bgr(scale031(r0), scale063(g0), scale031(b0));
        palette[1] = BC.bgr(scale031(r1), scale063(g1), scale031(b1));

        if (fourColor) {
            palette[2] = BC.bgr(scale093(2 * r0 + r1), scale189(2 * g0 + g1), scale093(2 * b0 + b1));
            palette[3] = BC.bgr(scale093(r0 + 2 * r1), scale189(g0 + 2 * g1), scale093(b0 + 2 * b1));
        } else {
            palette[2] = BC.bgr(scale062(r0 + r1), scale126(g0 + g1), scale062(b0 + b1));
            palette[3] = color3;
        }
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

    static void bc1Palette(int c0, int c1, boolean fourColor, float[] palette, float alpha3) {
        int r0 = (c0 >>> 11) & 0x1F;
        int g0 = (c0 >>> +5) & 0x3F;
        int b0 = (c0/*   */) & 0x1F;

        int r1 = (c1 >>> 11) & 0x1F;
        int g1 = (c1 >>> +5) & 0x3F;
        int b1 = (c1/*   */) & 0x1F;

        palette[0] = r0 / 31.0f;
        palette[1] = g0 / 63.0f;
        palette[2] = b0 / 31.0f;

        palette[4] = r1 / 31.0f;
        palette[5] = g1 / 63.0f;
        palette[6] = b1 / 31.0f;

        if (fourColor) {
            palette[+8] = (2 * r0 + r1) / +93.0f;
            palette[+9] = (2 * g0 + g1) / 189.0f;
            palette[10] = (2 * b0 + b1) / +93.0f;

            palette[12] = (r0 + 2 * r1) / +93.0f;
            palette[13] = (g0 + 2 * g1) / 189.0f;
            palette[14] = (b0 + 2 * b1) / +93.0f;
            palette[15] = 1.0f;
        } else {
            palette[+8] = (r0 + r1) / +62.0f;
            palette[+9] = (g0 + g1) / 126.0f;
            palette[10] = (b0 + b1) / +62.0f;

            palette[12] = 0.0f;
            palette[13] = 0.0f;
            palette[14] = 0.0f;
            palette[15] = alpha3;
        }
    }

    static void bc4PaletteSigned(long block, byte[] palette) {
        int a0 = Math.max(-127, (byte) (block/*  */));
        int a1 = Math.max(-127, (byte) (block >>> 8));

        palette[0] = (byte) scale127(a0);
        palette[1] = (byte) scale127(a1);

        if (a0 > a1) {
            palette[2] = (byte) scale889(6 * a0 + /**/a1);
            palette[3] = (byte) scale889(5 * a0 + 2 * a1);
            palette[4] = (byte) scale889(4 * a0 + 3 * a1);
            palette[5] = (byte) scale889(3 * a0 + 4 * a1);
            palette[6] = (byte) scale889(2 * a0 + 5 * a1);
            palette[7] = (byte) scale889(/**/a0 + 6 * a1);
        } else {
            palette[2] = (byte) scale635(4 * a0 + /**/a1);
            palette[3] = (byte) scale635(3 * a0 + 2 * a1);
            palette[4] = (byte) scale635(2 * a0 + 3 * a1);
            palette[5] = (byte) scale635(/**/a0 + 4 * a1);
            palette[6] = (byte) 0x00;
            palette[7] = (byte) 0xFF;
        }
    }

    private static int scale127(int i) {
        return (i * 129 + 16384) >>> 7;
    }

    private static int scale889(int i) {
        return (i * 75193 + 67108864) >>> 19;
    }

    private static int scale635(int i) {
        return (i * 13159 + 8388708) >>> 16;
    }

    static void bc4PaletteUnsigned(long block, byte[] palette) {
        int a0 = (int) (block/*  */) & 0xFF;
        int a1 = (int) (block >>> 8) & 0xFF;

        palette[0] = (byte) a0;
        palette[1] = (byte) a1;

        if (a0 > a1) {
            palette[2] = (byte) scale1785(6 * a0 + /**/a1);
            palette[3] = (byte) scale1785(5 * a0 + 2 * a1);
            palette[4] = (byte) scale1785(4 * a0 + 3 * a1);
            palette[5] = (byte) scale1785(3 * a0 + 4 * a1);
            palette[6] = (byte) scale1785(2 * a0 + 5 * a1);
            palette[7] = (byte) scale1785(/**/a0 + 6 * a1);
        } else {
            palette[2] = (byte) scale1275(4 * a0 + /**/a1);
            palette[3] = (byte) scale1275(3 * a0 + 2 * a1);
            palette[4] = (byte) scale1275(2 * a0 + 3 * a1);
            palette[5] = (byte) scale1275(/**/a0 + 4 * a1);
            palette[6] = (byte) 0x00;
            palette[7] = (byte) 0xFF;
        }
    }

    private static int scale1785(int i) {
        return (i * 585 + 2010) >>> 12;
    }

    private static int scale1275(int i) {
        return (i * 819 + 1893) >>> 12;
    }

    static void bc4PaletteSigned(long block, float[] palette) {
        int a0 = Math.max(-127, (byte) (block/*  */)) + 127;
        int a1 = Math.max(-127, (byte) (block >>> 8)) + 127;
        bc4PaletteLerp(palette, a0, a1, 254);
    }

    static void bc4PaletteUnsigned(long block, float[] palette) {
        int blockInt = (int) block;
        int a0 = (blockInt/*  */) & 0xFF;
        int a1 = (blockInt >>> 8) & 0xFF;
        bc4PaletteLerp(palette, a0, a1, 255);
    }

    private static void bc4PaletteLerp(float[] palette, int a0, int a1, int max) {
        palette[0] = (float) a0 / (float) max;
        palette[1] = (float) a1 / (float) max;
        if (a0 > a1) {
            float d7 = max * 7;
            palette[2] = (6 * a0 + /**/a1) / d7;
            palette[3] = (5 * a0 + 2 * a1) / d7;
            palette[4] = (4 * a0 + 3 * a1) / d7;
            palette[5] = (3 * a0 + 4 * a1) / d7;
            palette[6] = (2 * a0 + 5 * a1) / d7;
            palette[7] = (/**/a0 + 6 * a1) / d7;
        } else {
            float d5 = max * 5;
            palette[2] = (4 * a0 + /**/a1) / d5;
            palette[3] = (3 * a0 + 2 * a1) / d5;
            palette[4] = (2 * a0 + 3 * a1) / d5;
            palette[5] = (/**/a0 + 4 * a1) / d5;
            palette[6] = 0.0f;
            palette[7] = 1.0f;
        }
    }
}
