package be.twofold.tinybcdec;

final class BC4S extends BlockDecoder {
    private static final int BPP = 4;

    private final byte[] palette = new byte[8];
    private final float[] floatPalette = new float[8];

    BC4S() {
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

        return block >>> 16;
    }

    static long buildPalette(long block, float[] palette) {
        float a0 = Math.fma(Math.max(-127, (byte) (block/*  */)), (1.0f / 127.0f) * 0.5f, 0.5f);
        float a1 = Math.fma(Math.max(-127, (byte) (block >>> 8)), (1.0f / 127.0f) * 0.5f, 0.5f);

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

    static int scale127(int i) {
        return (i * 129 + 16384) >>> 7;
    }

    static int scale889(int i) {
        return (i * 75193 + 67108864) >>> 19;
    }

    static int scale635(int i) {
        return (i * 13159 + 8388708) >>> 16;
    }
}
