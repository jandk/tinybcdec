package be.twofold.tinybcdec;

final class BC1 extends BlockDecoder {
    private static final int BPP = 4;

    private final boolean bc2Or3;
    private final int color3;
    private final float alpha3;
    private final int[] palette = new int[4];
    private final float[] floatPalette = new float[16];

    BC1(BC1Mode mode) {
        super(BPP, 8);
        this.bc2Or3 = mode == BC1Mode.BC2OR3;
        this.color3 = mode == BC1Mode.OPAQUE ? 0xFF000000 : 0;
        this.alpha3 = mode == BC1Mode.OPAQUE ? 1.0f : 0.0f;

        floatPalette[+3] = 1.0f;
        floatPalette[+7] = 1.0f;
        floatPalette[11] = 1.0f;
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);

        int c0 = (int) (block/*   */) & 0xFFFF;
        int c1 = (int) (block >>> 16) & 0xFFFF;

        int r0 = (c0 >>> 11) & 0x1F;
        int g0 = (c0 >>> +5) & 0x3F;
        int b0 = (c0/*   */) & 0x1F;

        int r1 = (c1 >>> 11) & 0x1F;
        int g1 = (c1 >>> +5) & 0x3F;
        int b1 = (c1/*   */) & 0x1F;

        int[] palette = this.palette;
        palette[0] = bgr(scale031(r0), scale063(g0), scale031(b0));
        palette[1] = bgr(scale031(r1), scale063(g1), scale031(b1));

        if (c0 > c1 || bc2Or3) {
            int r2 = scale093(2 * r0 + r1);
            int g2 = scale189(2 * g0 + g1);
            int b2 = scale093(2 * b0 + b1);
            palette[2] = bgr(r2, g2, b2);

            int r3 = scale093(r0 + 2 * r1);
            int g3 = scale189(g0 + 2 * g1);
            int b3 = scale093(b0 + 2 * b1);
            palette[3] = bgr(r3, g3, b3);
        } else {
            int r2 = scale062(r0 + r1);
            int g2 = scale126(g0 + g1);
            int b2 = scale062(b0 + b1);
            palette[2] = bgr(r2, g2, b2);
            palette[3] = color3;
        }

        int indices = (int) (block >>> 32);
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int color = palette[indices & 0x03];
                ByteIO.setInt(dst, dstPos + x * BPP, color);
                indices >>>= 2;
            }
            dstPos += stride;
        }
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);

        int c0 = (int) (block/*   */) & 0xFFFF;
        int c1 = (int) (block >>> 16) & 0xFFFF;

        float r0 = ((c0 >>> 11) & 0x1F) * (1.0f / 31.0f);
        float g0 = ((c0 >>> +5) & 0x3F) * (1.0f / 63.0f);
        float b0 = ((c0/*   */) & 0x1F) * (1.0f / 31.0f);

        float r1 = ((c1 >>> 11) & 0x1F) * (1.0f / 31.0f);
        float g1 = ((c1 >>> +5) & 0x3F) * (1.0f / 63.0f);
        float b1 = ((c1/*   */) & 0x1F) * (1.0f / 31.0f);

        float[] palette = this.floatPalette;
        palette[0] = r0;
        palette[1] = g0;
        palette[2] = b0;

        palette[4] = r1;
        palette[5] = g1;
        palette[6] = b1;

        if (c0 > c1 || bc2Or3) {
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

        int indices = (int) (block >>> 32);
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                System.arraycopy(
                    palette, (indices & 0x03) * FLOATS_PER_PIXEL,
                    dst, dstPos + x * FLOATS_PER_PIXEL,
                    FLOATS_PER_PIXEL
                );
                indices >>>= 2;
            }
            dstPos += stride;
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
