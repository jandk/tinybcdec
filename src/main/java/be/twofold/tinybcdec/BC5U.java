package be.twofold.tinybcdec;

final class BC5U extends BlockDecoder {
    private static final int BPP = 4;

    private final float[] floatRPalette = new float[8];
    private final float[] floatGPalette = new float[8];

    BC5U() {
        super(BPP, 16);
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        long rBlock = ByteIO.getLong(src, srcPos/**/);
        long gBlock = ByteIO.getLong(src, srcPos + 8);

        long rPalette = buildPalette(rBlock);
        long gPalette = buildPalette(gBlock);
        long rIndices = rBlock >>> 16;
        long gIndices = gBlock >>> 16;

        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int rAlpha = (int) (rPalette >>> (((int) rIndices & 0x07) << 3)) & 0xFF;
                int gAlpha = (int) (gPalette >>> (((int) gIndices & 0x07) << 3)) & 0xFF;
                ByteIO.setInt(dst, dstPos + x * BPP, gAlpha << 8 | rAlpha << 16 | 0xFF00_0000);
                rIndices >>>= 3;
                gIndices >>>= 3;
            }
            dstPos += stride;
        }
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        float[] rPalette = this.floatRPalette;
        float[] gPalette = this.floatGPalette;

        long rIndices = BC4U.buildPalette(ByteIO.getLong(src, srcPos/**/), rPalette);
        long gIndices = BC4U.buildPalette(ByteIO.getLong(src, srcPos + 8), gPalette);
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int pos = dstPos + x * FLOATS_PER_PIXEL;
                dst[pos/**/] = rPalette[(int) (rIndices & 0x07)];
                dst[pos + 1] = gPalette[(int) (gIndices & 0x07)];
                dst[pos + 2] = 0.0f;
                dst[pos + 3] = 1.0f;
                rIndices >>>= 3;
                gIndices >>>= 3;
            }
            dstPos += stride;
        }
    }

    private static long buildPalette(long block) {
        int a0 = (int) (block/*  */) & 0xFF;
        int a1 = (int) (block >>> 8) & 0xFF;

        long palette = a0 | a1 << 8;
        if (a0 > a1) {
            return palette
                | (long) BC4U.scale1785(6 * a0 + /**/a1) << 16
                | (long) BC4U.scale1785(5 * a0 + 2 * a1) << 24
                | (long) BC4U.scale1785(4 * a0 + 3 * a1) << 32
                | (long) BC4U.scale1785(3 * a0 + 4 * a1) << 40
                | (long) BC4U.scale1785(2 * a0 + 5 * a1) << 48
                | (long) BC4U.scale1785(/**/a0 + 6 * a1) << 56;
        } else {
            return palette
                | (long) BC4U.scale1275(4 * a0 + /**/a1) << 16
                | (long) BC4U.scale1275(3 * a0 + 2 * a1) << 24
                | (long) BC4U.scale1275(2 * a0 + 3 * a1) << 32
                | (long) BC4U.scale1275(/**/a0 + 4 * a1) << 40
                | 0xFF00_0000_0000_0000L;
        }
    }
}
