package be.twofold.tinybcdec;

final class BC4U extends BlockDecoder {
    private static final int BPP = 4;

    private final byte[] palette = new byte[8];
    private final float[] floatPalette = new float[8];

    BC4U() {
        super(BPP, 8);
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        byte[] palette = this.palette;
        long indices = buildPalette(ByteIO.getLong(src, srcPos), palette);

        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int alpha = Byte.toUnsignedInt(palette[(int) indices & (palette.length - 1)]);
                ByteIO.setInt(dst, dstPos + x * BPP, alpha * 0x01_0101 | 0xFF00_0000);
                indices >>>= 3;
            }
            dstPos += stride;
        }
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        float[] palette = this.floatPalette;
        long indices = buildPalette(ByteIO.getLong(src, srcPos), palette);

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

    static long buildPalette(long block, byte[] palette) {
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

        return block >>> 16;
    }

    static long buildPalette(long block, float[] palette) {
        float a0 = ((block/*  */) & 0xFF) * (1.0f / 255.0f);
        float a1 = ((block >>> 8) & 0xFF) * (1.0f / 255.0f);

        palette[0] = a0;
        palette[1] = a1;
        if (a0 > a1) {
            palette[2] = lerp(a0, a1, 1.0f / 7.0f);
            palette[3] = lerp(a0, a1, 2.0f / 7.0f);
            palette[4] = lerp(a0, a1, 3.0f / 7.0f);
            palette[5] = lerp(a0, a1, 4.0f / 7.0f);
            palette[6] = lerp(a0, a1, 5.0f / 7.0f);
            palette[7] = lerp(a0, a1, 6.0f / 7.0f);
        } else {
            palette[2] = lerp(a0, a1, 1.0f / 5.0f);
            palette[3] = lerp(a0, a1, 2.0f / 5.0f);
            palette[4] = lerp(a0, a1, 3.0f / 5.0f);
            palette[5] = lerp(a0, a1, 4.0f / 5.0f);
            palette[6] = 0.0f;
            palette[7] = 1.0f;
        }

        return block >>> 16;
    }

    static int scale1785(int i) {
        return (i * 585 + 2010) >>> 12;
    }

    static int scale1275(int i) {
        return (i * 819 + 1893) >>> 12;
    }
}
